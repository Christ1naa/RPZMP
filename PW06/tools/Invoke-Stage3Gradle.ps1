[CmdletBinding()]
param(
    [Parameter(Mandatory)][ValidatePattern('^[a-zA-Z0-9_-]+$')][string]$RunName,
    [Parameter(Mandatory)][string[]]$Tasks,
    [string[]]$ExtraArguments = @(),
    [string]$EvidenceRoot = 'C:\Projects\PW06-stage3-evidence-20261201',
    [string]$JavaHome = "$env:ProgramFiles\Android\Android Studio\jbr",
    [string]$AndroidSdk = "$env:LOCALAPPDATA\Android\Sdk",
    [string]$GradleUserHome = 'C:\Projects\RPZMP\tmp\pw06-gradle',
    [string]$TrustStore,
    [string]$Serial,
    [string]$ScenarioSelectionFile,
    [switch]$Coverage,
    [switch]$Offline,
    [switch]$Rerun
)
$ErrorActionPreference = 'Stop'
$project = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$run = Join-Path $EvidenceRoot "runs\$RunName"
if (Test-Path -LiteralPath $run) { throw 'Refusing to overwrite an existing evidence run.' }
New-Item -ItemType Directory -Path $run | Out-Null
$env:JAVA_HOME = $JavaHome
$env:ANDROID_HOME = $AndroidSdk
$env:GRADLE_USER_HOME = $GradleUserHome
if ($Serial) { $env:ANDROID_SERIAL = $Serial }
if ($TrustStore) {
    if (!(Test-Path -LiteralPath $TrustStore)) { throw 'Trust store not found.' }
    # Public-CA trust store only. Do not copy a signing keystore here or disable TLS validation.
    $env:GRADLE_OPTS = '-Djavax.net.ssl.trustStore="' + $TrustStore + '" -Djavax.net.ssl.trustStorePassword=changeit'
}
$taskList = @($Tasks | ForEach-Object { $_.Split(',') })
$arguments = $taskList + @('--console=plain', '--stacktrace')
if ($Coverage) { $arguments += '-Ppw06Coverage=true' }
if ($Offline) { $arguments += '--offline' }
if ($Rerun) { $arguments += '--rerun-tasks' }
$arguments += $ExtraArguments
if($ScenarioSelectionFile) {
    $selection=Get-Content -LiteralPath $ScenarioSelectionFile -Raw -Encoding UTF8 | ConvertFrom-Json
    $arguments += '-Pandroid.testInstrumentationRunnerArguments.notAnnotation=ua.kpi.energyforecast.pw06.RequiresScenarioArguments'
}
Push-Location -LiteralPath $project
try {
    $record = [ordered]@{
        startedUtc = [DateTime]::UtcNow.ToString('o'); sourceCommit = (git rev-parse HEAD)
        workingTree = @(git --no-optional-locks status --porcelain)
        command = @('.\gradlew.bat') + $arguments; javaHome = $JavaHome
        androidSdk = $AndroidSdk; gradleUserHome = $GradleUserHome
        trustStore = $TrustStore; serial = $Serial
    }
    $record | ConvertTo-Json -Depth 8 | Set-Content (Join-Path $run 'command.json') -Encoding UTF8
    New-Item -ItemType Directory -Path (Join-Path $run 'source') | Out-Null
    Copy-Item -LiteralPath 'app\src' -Destination (Join-Path $run 'source\app-src') -Recurse -Force
    foreach($config in @('app\build.gradle.kts','gradle\libs.versions.toml','gradle\wrapper\gradle-wrapper.properties')) {
        Copy-Item -LiteralPath $config -Destination (Join-Path $run ('source\'+$config.Replace('\','_')))
    }
    $ErrorActionPreference = 'Continue' # Preserve native stderr without PowerShell terminating Java.
    & (Join-Path $project 'gradlew.bat') @arguments 2>&1 | Out-File (Join-Path $run 'gradle.txt') -Encoding UTF8
    $code = $LASTEXITCODE
    $ErrorActionPreference = 'Stop'
    if($ScenarioSelectionFile) {
        $expected=@($selection.scenarios | Where-Object {!$_.special}).Count
        $actual=0
        Get-ChildItem 'app\build\outputs\androidTest-results\connected' -Force -Recurse -Filter 'TEST-*.xml' -ErrorAction SilentlyContinue | ForEach-Object {
            [xml]$result=Get-Content -LiteralPath $_.FullName
            $actual+=$result.SelectNodes('//testcase').Count
        }
        $record['expectedAndroidTests']=$expected
        $record['actualAndroidTests']=$actual
        if($actual -ne $expected -and $code -eq 0) { $code=2 }
    }
    $record['exitCode'] = $code
    $record['finishedUtc'] = [DateTime]::UtcNow.ToString('o')
    $record | ConvertTo-Json -Depth 8 | Set-Content (Join-Path $run 'command.json') -Encoding UTF8
    foreach ($pair in @(@('app\build\test-results','jvm-xml'), @('app\build\reports','reports'),
        @('app\build\outputs\androidTest-results','android-results'), @('app\build\outputs\code_coverage','coverage-data'))) {
        $source = Join-Path $project $pair[0]
        if (Test-Path -LiteralPath $source) { Copy-Item -LiteralPath $source -Destination (Join-Path $run $pair[1]) -Recurse -Force }
    }
    Write-Output "Run=$RunName Exit=$code Evidence=$run"
    Get-Content (Join-Path $run 'gradle.txt') -Tail 30
    exit $code
} finally { Pop-Location }
