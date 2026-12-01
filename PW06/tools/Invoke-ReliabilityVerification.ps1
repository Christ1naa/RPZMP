[CmdletBinding()]
param(
    [Parameter(Mandatory)][string]$Serial,
    [Parameter(Mandatory)][ValidatePattern('^[a-zA-Z0-9_-]+$')][string]$RunPrefix,
    [ValidateSet('All','Reboot','Snooze')][string]$Mode='All',
    [string]$ResumeFrom,
    [string]$EvidenceRoot='C:\Projects\PW06-stage3-evidence-20261201\closure-4ef4bfa'
)
$ErrorActionPreference='Stop'
$project=(Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$adb=Join-Path $env:LOCALAPPDATA 'Android\Sdk\platform-tools\adb.exe'
$package='ua.kpi.energyforecast.pw06'
$directory=Join-Path $EvidenceRoot $RunPrefix
if(Test-Path $directory){throw 'Refusing to overwrite an existing sequence.'}
New-Item -ItemType Directory -Path $directory | Out-Null
$sequence=[ordered]@{sourceCommit=(git -C $project rev-parse HEAD);serial=$Serial;mode=$Mode;startedUtc=[DateTime]::UtcNow.ToString('o');status='running'}
function Adb([string[]]$Arguments,[string]$SaveAs) {
    $start=New-Object Diagnostics.ProcessStartInfo
    $start.FileName=$adb
    $start.Arguments=(@('-s',$Serial)+$Arguments | ForEach-Object {'"'+$_.Replace('"','\"')+'"'}) -join ' '
    $start.UseShellExecute=$false; $start.RedirectStandardOutput=$true; $start.RedirectStandardError=$true
    $process=[Diagnostics.Process]::Start($start)
    $stdout=$process.StandardOutput.ReadToEndAsync(); $stderr=$process.StandardError.ReadToEndAsync()
    if(!$process.WaitForExit(30000)){ $process.Kill(); throw 'ADB command exceeded 30 seconds.' }
    $result=[pscustomobject]@{exit=$process.ExitCode;output=$stdout.Result;error=$stderr.Result}
    $record=[ordered]@{utc=[DateTime]::UtcNow.ToString('o');arguments=@('-s',$Serial)+$Arguments;exit=$result.exit;stderr=$result.error;outputFile=$SaveAs}
    $record | ConvertTo-Json -Compress -Depth 5 | Add-Content "$directory\commands.jsonl" -Encoding UTF8
    if($SaveAs){$result.output | Set-Content (Join-Path $directory $SaveAs) -Encoding UTF8}
    return $result
}
function RequiredAdb([string[]]$Arguments,[string]$SaveAs) {
    $result=Adb $Arguments $SaveAs
    if($result.exit -ne 0){throw "ADB failed: $($Arguments -join ' '): $($result.error)"}
    return $result.output
}
function Marker([string]$Name) {
    [xml]$document=RequiredAdb @('shell','run-as',$package,'cat',"shared_prefs/$Name.xml")
    $values=@{}
    # XmlElement's name attribute shadows .Name in PowerShell's XML adapter.
    foreach($node in $document.map.ChildNodes){$values[$node.GetAttribute('name')]=if($node.LocalName -eq 'string'){$node.InnerText}else{$node.GetAttribute('value')}}
    return $values
}
function Alert([int]$Id) {
    $values=Marker 'alerts'
    # Windows PowerShell 5 emits the JSON array as one pipeline object. Materialize
    # it before filtering so Where-Object sees individual alert records.
    $items=$values['journal'] | ConvertFrom-Json
    $found=@($items | Where-Object { $_.id -eq $Id })
    if($found.Count -ne 1){throw "Expected exactly one paired journal id=$Id; found $($found.Count)."}
    return $found[0]
}
function TestPhase([string]$Suffix,[string]$Class,[hashtable]$Extra) {
    $file=Join-Path $directory "$Suffix-arguments.json"
    $Extra | ConvertTo-Json | Set-Content $file -Encoding UTF8
    & (Join-Path $PSScriptRoot 'Invoke-Stage3Android.ps1') -RunName "$RunPrefix-$Suffix" -Serial $Serial -Classes "ua.kpi.energyforecast.pw06.$Class" -ArgumentsFile $file -EvidenceRoot $EvidenceRoot -Coverage
    if($LASTEXITCODE -ne 0){throw "Instrumentation phase failed: $Suffix"}
}
Push-Location $project
try {
    $sequence | ConvertTo-Json | Set-Content "$directory\sequence.json" -Encoding UTF8
    RequiredAdb @('shell','getprop') 'getprop.txt' | Out-Null
    RequiredAdb @('shell','dumpsys','deviceidle') 'initial-deviceidle.txt' | Out-Null
    RequiredAdb @('shell','dumpsys','battery') 'initial-battery.txt' | Out-Null
    if($Mode -in @('All','Reboot')) {
        if($ResumeFrom) {
            $previous=Get-Content (Join-Path $ResumeFrom 'sequence.json') -Raw | ConvertFrom-Json
            if($previous.serial -ne $Serial -or $previous.error -ne 'Unexpected reboot alert status: '){throw 'Only a post-boot observer parsing failure can be resumed.'}
            $token=$previous.rebootToken; $sequence['rebootToken']=$token; $sequence['resumedFrom']=$ResumeFrom
            $marker=Marker "reboot_scenario_$token"; $id=[int]$marker['id']; $due=[long]$marker['due']
            $newCount=[int](RequiredAdb @('shell','settings','get','global','boot_count')).Trim()
            if($newCount -le [int]$marker['bootCount']){throw 'No actual reboot since the paired prepare phase.'}
            $oldBoot="boot-count:$($marker['bootCount'])"; $newBoot="boot-count:$newCount"
        } else {
        $token=[guid]::NewGuid().ToString(); $sequence['rebootToken']=$token
        TestPhase 'reboot-prepare' 'ReliabilityDeviceTest' @{phase='prepare';scenarioToken=$token}
        $marker=Marker "reboot_scenario_$token"; $id=[int]$marker['id']; $due=[long]$marker['due']
        RequiredAdb @('shell','dumpsys','package',$package) 'after-prepare-package.txt' | Out-Null
        RequiredAdb @('shell','dumpsys','alarm') 'after-prepare-alarms.txt' | Out-Null
        # Target instrumentation has a different restart/force-stop lifecycle from a
        # normal app. Establish ordinary launch/restoration BEFORE the real reboot.
        RequiredAdb @('shell','am','start','-W','-n',"$package/.MainActivity") 'normal-launch.txt' | Out-Null
        RequiredAdb @('shell','input','keyevent','KEYCODE_HOME') | Out-Null
        $packageState=RequiredAdb @('shell','dumpsys','package',$package) 'before-reboot-package.txt'
        if($packageState -notmatch 'stopped=false'){throw 'Target is stopped before reboot.'}
        RequiredAdb @('shell','dumpsys','alarm') 'before-reboot-alarms.txt' | Out-Null
        RequiredAdb @('shell','dumpsys','activity','intents') 'before-reboot-intents.txt' | Out-Null
        $oldBoot=(RequiredAdb @('shell','cat','/proc/sys/kernel/random/boot_id') 'before-reboot-boot-id.txt').Trim()
        RequiredAdb @('reboot') | Out-Null
        $bootDeadline=[DateTime]::UtcNow.AddMinutes(10)
        do {
            Start-Sleep -Seconds 5
            $boot=Adb @('shell','getprop','sys.boot_completed')
            $animation=Adb @('shell','getprop','init.svc.bootanim')
            $users=Adb @('shell','dumpsys','user')
            if($boot.output.Trim() -eq '1' -and $animation.output.Trim() -eq 'stopped' -and $users.output -match 'RUNNING_UNLOCKED'){break}
            if([DateTime]::UtcNow -gt $bootDeadline){throw 'Boot did not complete/unlock.'}
        } while($true)
        $users.output | Set-Content "$directory\boot-users.txt" -Encoding UTF8
        $newBoot=(RequiredAdb @('shell','cat','/proc/sys/kernel/random/boot_id') 'after-reboot-boot-id.txt').Trim()
        if($newBoot -eq $oldBoot){throw 'Kernel boot ID did not change.'}
        }
        $postBootPackage=RequiredAdb @('shell','dumpsys','package',$package) 'after-boot-package.txt'
        if($postBootPackage -notmatch 'stopped=false'){throw 'Target unexpectedly stopped after reboot.'}
        RequiredAdb @('shell','dumpsys','alarm') 'after-boot-alarms.txt' | Out-Null
        RequiredAdb @('shell','dumpsys','activity','intents') 'after-boot-intents.txt' | Out-Null
        # No Activity launch, target instrumentation, synthetic receiver invocation or
        # journal mutation is allowed between reboot and observed natural delivery.
        $deliveryDeadline=[DateTime]::UtcNow.AddHours(1)
        do {
            $item=Alert $id
            [ordered]@{utc=[DateTime]::UtcNow.ToString('o');id=$id;due=$due;status=$item.status;revision=$item.revision} | ConvertTo-Json -Compress | Add-Content "$directory\delivery-observations.jsonl" -Encoding UTF8
            if($item.status -eq 'SHOWN') {
                $notifications=RequiredAdb @('shell','dumpsys','notification','--noredact') 'delivered-notifications.txt'
                $active=($notifications -split "`n" | Where-Object {$_ -match "NotificationRecord\(.*pkg=$([regex]::Escape($package)) .* id=$id "} | Select-Object -First 1)
                if($active){break}
            } elseif($item.status -ne 'SCHEDULED'){throw "Unexpected reboot alert status: $($item.status)"}
            if([DateTime]::UtcNow -gt $deliveryDeadline){throw 'No natural delivery within the documented unrestricted inexact window; inspect power restrictions.'}
            Start-Sleep -Seconds 5
        } while($true)
        $observedAt=[long](RequiredAdb @('shell','date','+%s%3N')).Trim()
        if($observedAt -lt $due){throw 'Delivery occurred before its due time.'}
        [ordered]@{token=$token;id=$id;due=$due;status=$item.status;revision=$item.revision;oldBoot=$oldBoot;newBoot=$newBoot;observedAt=$observedAt;activeNotification=$active;noTargetLaunchAfterBoot=$true} | ConvertTo-Json -Depth 5 | Set-Content "$directory\reboot-delivery-proof.json" -Encoding UTF8
        RequiredAdb @('shell','logcat','-d','-t','6000') 'before-verifier-logcat.txt' | Out-Null
        TestPhase 'reboot-verify' 'ReliabilityDeviceTest' @{phase='verify';scenarioToken=$token;hostObservedDelivery='true';hostObservedAt="$observedAt"}
    }
    if($Mode -in @('All','Snooze')) {
        $token=[guid]::NewGuid().ToString(); $sequence['snoozeToken']=$token
        TestPhase 'snooze-cycle' 'SnoozeDeliveryDeviceTest' @{scenarioToken=$token}
        RequiredAdb @('shell','run-as',$package,'cat',"shared_prefs/snooze_scenario_$token.xml") 'snooze-completed-marker.xml' | Out-Null
        RequiredAdb @('shell','run-as',$package,'cat','shared_prefs/alerts.xml') 'snooze-completed-journal.xml' | Out-Null
        # Run immediately and identify by token/id, never by title/revision heuristics.
        TestPhase 'snooze-persisted' 'SnoozeDeliveryDeviceTest' @{scenarioToken=$token;verifyPersistedResult='true'}
    }
    $sequence['status']='passed'
} catch {
    $sequence['status']='failed';$sequence['error']=$_.Exception.Message
    Adb @('shell','dumpsys','alarm') 'failure-alarms.txt' | Out-Null
    Adb @('shell','logcat','-d','-t','6000') 'failure-logcat.txt' | Out-Null
    throw
} finally {
    $sequence['finishedUtc']=[DateTime]::UtcNow.ToString('o')
    $sequence | ConvertTo-Json -Depth 6 | Set-Content "$directory\sequence.json" -Encoding UTF8
    Pop-Location
}
