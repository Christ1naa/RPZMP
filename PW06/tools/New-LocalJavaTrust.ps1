[CmdletBinding()]
param(
    [Parameter(Mandatory)][string]$Destination,
    [Parameter(Mandatory)][ValidatePattern('^[0-9A-Fa-f]{40}$')][string]$ExpectedWindowsRootThumbprint,
    [string]$JavaHome="$env:ProgramFiles\Android\Android Studio\jbr"
)
$ErrorActionPreference='Stop'
if(Test-Path -LiteralPath $Destination) { throw 'Refusing to overwrite an existing trust configuration.' }
# Windows performs the ordinary HTTPS hostname/chain validation before any certificate is used.
$url='https://repo.maven.apache.org/maven2/org/jacoco/org.jacoco.agent/0.8.14/org.jacoco.agent-0.8.14.pom'
$request=[Net.HttpWebRequest]::Create($url)
$response=$request.GetResponse()
$leaf=New-Object Security.Cryptography.X509Certificates.X509Certificate2($request.ServicePoint.Certificate)
$response.Dispose()
$chain=New-Object Security.Cryptography.X509Certificates.X509Chain
if(!$chain.Build($leaf)) { throw 'Windows certificate chain did not validate.' }
$root=$chain.ChainElements[$chain.ChainElements.Count-1].Certificate
if($root.Thumbprint -ne $ExpectedWindowsRootThumbprint) { throw 'Unexpected root fingerprint; investigate instead of importing.' }
$matches=@(Get-ChildItem Cert:\LocalMachine\Root,Cert:\CurrentUser\Root | Where-Object Thumbprint -eq $root.Thumbprint)
if(!$matches.Count) { throw 'Certificate is not already in a Windows trusted-root store.' }
New-Item -ItemType Directory -Path $Destination | Out-Null
$certificate=Join-Path $Destination 'os-verified-root.cer'
[IO.File]::WriteAllBytes($certificate,$root.Export([Security.Cryptography.X509Certificates.X509ContentType]::Cert))
$store=Join-Path $Destination 'pw06-cacerts'
Copy-Item -LiteralPath (Join-Path $JavaHome 'lib\security\cacerts') -Destination $store
$ErrorActionPreference='Continue'
& (Join-Path $JavaHome 'bin\keytool.exe') -importcert -noprompt -trustcacerts -alias pw06-os-verified-root -file $certificate -keystore $store -storepass changeit 2>&1 | Out-File (Join-Path $Destination 'keytool.txt') -Encoding UTF8
$exit=$LASTEXITCODE
$ErrorActionPreference='Stop'
if($exit -ne 0) { throw 'Task-local certificate import failed.' }
[ordered]@{validatedUrl=$url;windowsChainValidated=$true;subject=$root.Subject;thumbprint=$root.Thumbprint;
    certificateSha256=(Get-FileHash -LiteralPath $certificate).Hash;trustStore=$store;systemTrustChanged=$false} |
    ConvertTo-Json | Set-Content (Join-Path $Destination 'provenance.json') -Encoding UTF8
Write-Output "Verified task-local trust store: $store"
