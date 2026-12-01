[CmdletBinding()]
param(
    [Parameter(Mandatory)][ValidatePattern('^[a-zA-Z0-9_-]+$')][string]$RunName,
    [string]$Serial='emulator-5556',
    [string]$Classes,
    [string]$ScenarioSelectionFile,
    [ValidateSet('normal','guarded')][string]$ScenarioGroup='normal',
    [string]$ArgumentsJson='{}',
    [string]$ArgumentsFile,
    [string]$EvidenceRoot='C:\Projects\PW06-stage3-evidence-20261201',
    [switch]$Coverage
)
$ErrorActionPreference='Stop'
$run=Join-Path $EvidenceRoot "runs\$RunName"
if(Test-Path -LiteralPath $run) { throw 'Refusing to overwrite an existing evidence run.' }
New-Item -ItemType Directory -Path $run | Out-Null
$adb=Join-Path $env:LOCALAPPDATA 'Android\Sdk\platform-tools\adb.exe'
if($ScenarioSelectionFile) {
    $selection=Get-Content -LiteralPath $ScenarioSelectionFile -Raw -Encoding UTF8 | ConvertFrom-Json
    $Classes=if($ScenarioGroup -eq 'guarded') {$selection.guardedSelectors} else {$selection.normalSelectors}
}
$arguments=@('-s',$Serial,'shell','am','instrument','-w','-r')
if($Classes) { $arguments+=@('-e','class',$Classes) }
if($ArgumentsFile) { $ArgumentsJson=Get-Content -LiteralPath $ArgumentsFile -Raw -Encoding UTF8 }
$extras=ConvertFrom-Json $ArgumentsJson
foreach($p in $extras.PSObject.Properties) { $arguments+=@('-e',$p.Name,[string]$p.Value) }
$relative='files/stage3-'+$RunName+'.ec'
$remote='/data/user/0/ua.kpi.energyforecast.pw06/'+$relative
if($Coverage) { $arguments+=@('-e','coverage','true','-e','coverageFile',$remote) }
$arguments+='ua.kpi.energyforecast.pw06.test/androidx.test.runner.AndroidJUnitRunner'
$record=[ordered]@{startedUtc=[DateTime]::UtcNow.ToString('o');sourceCommit=(git rev-parse HEAD);workingTree=@(git --no-optional-locks status --porcelain);command=@($adb)+$arguments;serial=$Serial}
$record | ConvertTo-Json -Depth 6 | Set-Content (Join-Path $run 'command.json') -Encoding UTF8
New-Item -ItemType Directory -Path (Join-Path $run 'source') | Out-Null
Copy-Item -LiteralPath (Join-Path $PSScriptRoot '..\app\src') -Destination (Join-Path $run 'source\app-src') -Recurse -Force
$ErrorActionPreference='Continue'
& $adb @arguments 2>&1 | Out-File (Join-Path $run 'instrumentation.txt') -Encoding UTF8
$record['adbExitCode']=$LASTEXITCODE
$record['finishedUtc']=[DateTime]::UtcNow.ToString('o')
$record | ConvertTo-Json -Depth 6 | Set-Content (Join-Path $run 'command.json') -Encoding UTF8
if($Coverage) {
    # Private app storage exists before reporting; copy exec bytes without PowerShell text conversion.
    $start=New-Object Diagnostics.ProcessStartInfo
    $start.FileName=$adb
    $start.Arguments="-s $Serial exec-out run-as ua.kpi.energyforecast.pw06 cat $relative"
    $start.UseShellExecute=$false; $start.RedirectStandardOutput=$true; $start.RedirectStandardError=$true
    $process=[Diagnostics.Process]::Start($start)
    $destination=[IO.File]::Create((Join-Path $run 'coverage.ec'))
    try { $process.StandardOutput.BaseStream.CopyTo($destination) } finally { $destination.Dispose() }
    $process.StandardError.ReadToEnd() | Set-Content (Join-Path $run 'coverage-pull.txt')
    $process.WaitForExit()
    $record['coveragePullExit']=$process.ExitCode
}
& $adb -s $Serial logcat -d -t 3000 > (Join-Path $run 'logcat.txt') 2>&1
Write-Output "Run=$RunName Evidence=$run"
Get-Content (Join-Path $run 'instrumentation.txt') -Tail 25
$results=@(); $bundle=@{}
foreach($line in Get-Content (Join-Path $run 'instrumentation.txt') -Encoding UTF8) {
    if($line -match '^INSTRUMENTATION_STATUS: ([^=]+)=(.*)$') { $bundle[$matches[1]]=$matches[2] }
    elseif($line -match '^INSTRUMENTATION_STATUS_CODE: (-?\d+)$') {
        $status=[int]$matches[1]
        if($status -le 0 -and $bundle.ContainsKey('class') -and $bundle.ContainsKey('test')) {
            $results+=@{class=$bundle['class'];test=$bundle['test'];status=$status;detail=$bundle['stack']}
        }
        $bundle=@{}
    }
}
$record['tests']=$results
$record['passed']=@($results | Where-Object status -eq 0).Count
$record['failed']=@($results | Where-Object {$_.status -in @(-1,-2)}).Count
$record['skipped']=@($results | Where-Object {$_.status -in @(-3,-4)}).Count
$raw=Get-Content (Join-Path $run 'instrumentation.txt') -Raw -Encoding UTF8
$record['runnerCompleted']=($raw -match '(?m)^INSTRUMENTATION_CODE: -1\s*$')
$declared=([regex]::Matches($raw,'INSTRUMENTATION_STATUS: numtests=(\d+)') |
    ForEach-Object {[int]$_.Groups[1].Value} | Measure-Object -Maximum).Maximum
$record['declaredTests']=[int]$declared
$record['unaccountedTests']=[Math]::Max(0,[int]$declared-$results.Count)
$record | ConvertTo-Json -Depth 8 | Set-Content (Join-Path $run 'command.json') -Encoding UTF8
$xml=New-Object Xml.XmlDocument
$suite=$xml.CreateElement('testsuite'); $xml.AppendChild($suite) | Out-Null
$suite.SetAttribute('name',$RunName); $suite.SetAttribute('tests',[string]$results.Count)
$suite.SetAttribute('failures',[string]$record.failed); $suite.SetAttribute('skipped',[string]$record.skipped)
foreach($item in $results) {
    $case=$xml.CreateElement('testcase'); $case.SetAttribute('classname',$item.class); $case.SetAttribute('name',$item.test)
    if($item.status -lt 0) {
        $tag=if($item.status -in @(-3,-4)) {'skipped'} else {'failure'}
        $node=$xml.CreateElement($tag); $node.InnerText=[string]$item.detail; $case.AppendChild($node) | Out-Null
    }
    $suite.AppendChild($case) | Out-Null
}
$xml.Save((Join-Path $run 'protocol-results.xml'))
Write-Output "Passed=$($record.passed) Failed=$($record.failed) Skipped=$($record.skipped)"
if($record.failed -gt 0 -or $results.Count -eq 0) { exit 1 }
if(!$record.runnerCompleted -or $record.unaccountedTests -gt 0) { exit 3 }
if($Coverage -and $record.coveragePullExit -ne 0) { exit 2 }
