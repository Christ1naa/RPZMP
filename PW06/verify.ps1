[CmdletBinding()]
param(
    [switch] $WithDevice,
    [switch] $Offline
)

$ErrorActionPreference = 'Stop'
$project = $PSScriptRoot
$tasks = @(':app:createStandardDebugUnitTestCoverageReport')
if ($WithDevice) { $tasks += ':app:createStandardDebugAndroidTestCoverageReport' }
$options = @('--console=plain', '-Ppw06Coverage=true')
if ($Offline) { $options += '--offline' }

Push-Location -LiteralPath $project
try {
    & .\gradlew.bat @tasks @options
    $code = $LASTEXITCODE
    if ($code -eq 0) {
        Write-Output 'Unit tests: app/build/reports/tests/testStandardDebugUnitTest/index.html'
        Write-Output 'JVM coverage: app/build/reports/coverage/test/standardDebug/index.html'
        if ($WithDevice) {
            Write-Output 'Device results: app/build/reports/androidTests/connected/standardDebug/index.html'
            Write-Output 'Device coverage: app/build/reports/coverage/androidTest/standardDebug/connected/index.html'
        }
    }
} finally {
    Pop-Location
}
exit $code
