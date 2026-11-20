[CmdletBinding()]
param(
    [switch] $WithDevice,
    [switch] $Offline
)

$ErrorActionPreference = 'Stop'
$project = $PSScriptRoot
$tasks = @(':app:createDebugUnitTestCoverageReport')
if ($WithDevice) { $tasks += ':app:createDebugAndroidTestCoverageReport' }
$options = @('--console=plain', '-Ppw06Coverage=true')
if ($Offline) { $options += '--offline' }

Push-Location -LiteralPath $project
try {
    & .\gradlew.bat @tasks @options
    $code = $LASTEXITCODE
    if ($code -eq 0) {
        Write-Output 'Unit tests: app/build/reports/tests/testDebugUnitTest/index.html'
        Write-Output 'JVM coverage: app/build/reports/coverage/test/debug/index.html'
        if ($WithDevice) {
            Write-Output 'Device results: app/build/reports/androidTests/connected/debug/index.html'
            Write-Output 'Device coverage: app/build/reports/coverage/androidTest/debug/connected/index.html'
        }
    }
} finally {
    Pop-Location
}
exit $code
