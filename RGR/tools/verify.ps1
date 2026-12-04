param([string[]]$Tasks=@(':app:assembleDebug',':app:testDebugUnitTest',':app:lintDebug'),[switch]$Offline)
$ErrorActionPreference='Stop'
$project=(Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$env:JAVA_HOME='C:/Program Files/Android/Android Studio/jbr'
$env:ANDROID_HOME='C:/Users/tinav/AppData/Local/Android/Sdk'
$env:GRADLE_USER_HOME='C:/Projects/RPZMP/tmp/pw06-gradle'
$run=Join-Path $project ('docs/evidence/build-'+(Get-Date -Format 'yyyyMMdd-HHmmss'))
New-Item -ItemType Directory -Force $run | Out-Null
Push-Location $project
try {
    $argsList=@($Tasks | ForEach-Object {$_.Split(',')})+@('--console=plain')
    if($Offline) { $argsList+='--offline' }
    [ordered]@{startedUtc=[DateTime]::UtcNow.ToString('o'); tasks=$argsList; source='RGR'; sha=(& git -c safe.directory=C:/Projects/RPZMP-RGR rev-parse HEAD); dirty=@(& git -c safe.directory=C:/Projects/RPZMP-RGR status --short -- RGR)} | ConvertTo-Json -Depth 5 | Set-Content (Join-Path $run 'command.json') -Encoding UTF8
    $ErrorActionPreference='Continue'
    & ./gradlew.bat @argsList 2>&1 | Tee-Object -FilePath (Join-Path $run 'gradle.txt')
    $code=$LASTEXITCODE
    $ErrorActionPreference='Stop'
    [ordered]@{exitCode=$code;finishedUtc=[DateTime]::UtcNow.ToString('o')} | ConvertTo-Json | Set-Content (Join-Path $run 'result.json') -Encoding UTF8
    foreach($part in @('test-results','reports')) {
        $source=Join-Path $project "app/build/$part"
        if(Test-Path $source) { Copy-Item -LiteralPath $source -Destination (Join-Path $run $part) -Recurse }
    }
    exit $code
} finally { Pop-Location }
