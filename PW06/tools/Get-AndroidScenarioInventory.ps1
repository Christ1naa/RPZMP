[CmdletBinding()]
param([string]$Output='C:\Projects\PW06-stage3-evidence-20261201\scenario-inventory.json')
$source=Join-Path $PSScriptRoot '..\app\src\androidTest\java\ua\kpi\energyforecast\pw06'
$special=@{
    'physicalSensorsAndQueryScreenshots'='screenshotPrefix; virtual surrogate only on emulator'
    'physicalReportSupplement'='screenshotPrefix; virtual surrogate only on emulator'
    'physicalThresholdEvidence'='screenshotPrefix; virtual surrogate only on emulator'
    'physicalPermissionDeniedEvidence'='screenshotPrefix and revoked POST_NOTIFICATIONS'
    'physicalSnoozeAndConfirmEvidence'='screenshotPrefix, granted notifications, full inexact snooze cycle'
    'deniedPermissionIsRecordedWithoutFalseDelivery'='permissionDenied=true and revoked POST_NOTIFICATIONS'
    'persistedSettingsAndRebootDelivery'='phase=prepare, actual reboot/unlock, phase=verify'
    'blockedChannelIsReportedWithoutFalseDelivery'='channelPolicy=true; run last because channel importance is lowered'
}
$records=@(Get-ChildItem -LiteralPath $source -Filter '*.kt' | ForEach-Object {
    $text=Get-Content -LiteralPath $_.FullName -Raw -Encoding UTF8
    $class=[regex]::Match($text,'class\s+(\w+)').Groups[1].Value
    foreach($match in [regex]::Matches($text,'@Test\s+fun\s+(\w+)')) {
        $method=$match.Groups[1].Value
        [ordered]@{selector="ua.kpi.energyforecast.pw06.$class#$method";special=$special.ContainsKey($method);requirements=$special[$method]}
    }
})
[ordered]@{scenarios=$records;normalSelectors=($records | Where-Object {!$_.special} | ForEach-Object {$_.selector}) -join ',';
    guardedSelectors=($records | Where-Object special | ForEach-Object {$_.selector}) -join ','} |
    ConvertTo-Json -Depth 6 | Set-Content -LiteralPath $Output -Encoding UTF8
"Scenarios=$($records.Count) Normal=$(@($records|Where-Object {!$_.special}).Count) Special=$($special.Count)"
