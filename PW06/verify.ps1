[CmdletBinding()]
param(
    [switch] $WithDevice,
    [switch] $Offline,
    [switch] $Coverage,
    [switch] $Compile,
    [switch] $Lint,
    [string] $JavaHome,
    [string] $AndroidSdk,
    [string] $GradleHome,
    [string] $GradleUserHome
)

$ErrorActionPreference = 'Stop'
$project = $PSScriptRoot
$tasks = @(':app:testStandardDebugUnitTest')
if ($Coverage) { $tasks = @(':app:createStandardDebugUnitTestCoverageReport') }
if ($WithDevice) {
    if ($Coverage) { $tasks += ':app:createStandardDebugAndroidTestCoverageReport' }
    else { $tasks += ':app:connectedStandardDebugAndroidTest' }
}
if ($Compile) {
    $tasks += @(':app:testDemoDebugUnitTest', ':app:assembleStandardDebug', ':app:assembleDemoDebug',
        ':app:assembleStandardDebugAndroidTest', ':app:assembleStandardRelease',
        ':app:bundleStandardRelease', ':app:assembleDemoRelease')
}
if ($Lint) { $tasks += @(':app:lintStandardDebug', ':app:lintDemoDebug') }
$options = @('--console=plain')
if ($Coverage) { $options += '-Ppw06Coverage=true' }
if ($Offline) { $options += '--offline' }

# Only this process is configured. No credentials, SDK paths or caches enter source control.
if (!$JavaHome) { $JavaHome = $env:JAVA_HOME }
if (!$JavaHome) { $JavaHome = Join-Path $env:ProgramFiles 'Android\Android Studio\jbr' }
if (!(Test-Path -LiteralPath (Join-Path $JavaHome 'bin\java.exe'))) { throw 'Specify -JavaHome with JDK 25.' }
$env:JAVA_HOME = $JavaHome
if (!$AndroidSdk) { $AndroidSdk = $env:ANDROID_HOME }
if (!$AndroidSdk) { $AndroidSdk = Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
if (!(Test-Path -LiteralPath $AndroidSdk)) { throw 'Specify -AndroidSdk with the installed Android SDK.' }
$env:ANDROID_HOME = $AndroidSdk
if ($GradleUserHome) { $env:GRADLE_USER_HOME = $GradleUserHome }
$gradle = Join-Path $project 'gradlew.bat'
if ($GradleHome) { $gradle = Join-Path $GradleHome 'bin\gradle.bat' }
if (!(Test-Path -LiteralPath $gradle)) { throw 'Gradle executable not found.' }

Push-Location -LiteralPath $project
try {
    & $gradle @tasks @options
    $code = $LASTEXITCODE
    if ($code -eq 0) {
        Write-Output 'Unit tests: app/build/reports/tests/testStandardDebugUnitTest/index.html'
        if ($Coverage) { Write-Output 'JVM coverage: app/build/reports/coverage/test/standard/debug/index.html' }
        if ($WithDevice) {
            Write-Output 'Device results: app/build/reports/androidTests/connected/standardDebug/index.html'
            if ($Coverage) { Write-Output 'Device coverage: app/build/reports/coverage/androidTest/standardDebug/connected/index.html' }
        }
    }
} finally {
    Pop-Location
}
exit $code
