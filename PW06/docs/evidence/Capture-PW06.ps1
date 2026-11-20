[CmdletBinding()]
param(
    [Parameter(Mandatory)][string] $Serial,
    [ValidateSet('standard','demo')][string] $Edition = 'standard',
    [Parameter(Mandatory)][ValidatePattern('^(0[1-9]|1[01])-[a-z-]+$')][string] $Frame,
    [string] $Adb = 'adb'
)

$ErrorActionPreference = 'Stop'
$appId = if ($Edition -eq 'demo') { 'ua.kpi.energyforecast.pw06.demo' } else { 'ua.kpi.energyforecast.pw06' }
$adbPath = (Get-Command -Name $Adb -CommandType Application -ErrorAction Stop).Source
$device = & $adbPath -s $Serial get-state
if ($LASTEXITCODE -ne 0 -or "$device".Trim() -ne 'device') { throw 'Android device is unavailable.' }

# Verify the foreground activity and restrict device input to this app before saving.
$activity = & $adbPath -s $Serial shell dumpsys activity activities |
    Where-Object { $_ -match 'topResumedActivity|mResumedActivity' }
$appPattern = '(?:\s|\{)' + [regex]::Escape($appId) + '/'
if ($LASTEXITCODE -ne 0 -or -not ($activity -match $appPattern)) {
    throw 'Open EnergyForecast before capturing an application screenshot.'
}

$folder = Join-Path $PSScriptRoot 'device'
$path = Join-Path $folder "$Frame.png"
New-Item -Force -ItemType Directory -Path $folder | Out-Null
if (Test-Path -LiteralPath $path) { throw "The frame already exists: $path" }
$start = [System.Diagnostics.ProcessStartInfo]::new($adbPath)
$start.UseShellExecute = $false
$start.CreateNoWindow = $true
$start.RedirectStandardOutput = $true
$start.RedirectStandardError = $true
foreach ($argument in @('-s',$Serial,'exec-out','screencap','-p')) { $start.ArgumentList.Add($argument) }
$process = [System.Diagnostics.Process]::Start($start)
$bytes = [System.IO.MemoryStream]::new()
try {
    $errors = $process.StandardError.ReadToEndAsync()
    $process.StandardOutput.BaseStream.CopyTo($bytes)
    $process.WaitForExit()
    $image = $bytes.ToArray()
    $png = [byte[]]@(137,80,78,71,13,10,26,10)
    if ($process.ExitCode -ne 0 -or $image.Length -lt 24 -or
        [Convert]::ToHexString($image[0..7]) -ne [Convert]::ToHexString($png)) {
        throw "ADB did not return a PNG. $($errors.GetAwaiter().GetResult())"
    }
    [System.IO.File]::WriteAllBytes($path, $image)
    Write-Output $path
} finally {
    $process.Dispose()
    $bytes.Dispose()
}
