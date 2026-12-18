# Windows PowerShell 5.1; operator-only isolated rehearsal launcher.
[CmdletBinding()]
param(
    [Parameter(Mandatory=$true)][string]$CredentialFile,
    [Parameter(Mandatory=$true)][string]$JdbcClasspath
)
$ErrorActionPreference = 'Stop'
$expectedUrl = 'jdbc:mysql://127.0.0.1:13313/investsmart_original_rekey_stage'
$expectedUuid = '6ecae0ac-fa33-11f1-9a9f-36e8474723ca'
$expectedHash = 'd8cf749bd298b46941683296ae7bfa4946be9527398b182caec5f2763918c90d'
$container = 'investsmart-original-rehearsal-db'
$dir = $null
$credential = $null
$ownedPassword = $false
$ownedPath = $false
try {
    if ($env:DB_URL -cne $expectedUrl -or $env:DB_USERNAME -cne 'root' -or
        $env:SEC03_STAGE_SERVER_UUID -cne $expectedUuid -or $env:SEC03_STAGE_SERVER_VERSION -cne '9.7.2' -or
        $env:SEC03_STAGE_BACKUP_SHA256 -cne $expectedHash -or
        -not (Test-Path -LiteralPath $env:SEC03_STAGE_BACKUP_PATH -PathType Leaf)) {
        throw 'Invalid approved rehearsal configuration'
    }
    if ($env:DB_PASSWORD -or $env:SEC03_REHEARSAL_XML) { throw 'Unexpected pre-existing credential environment' }
    $file = Get-Item -LiteralPath $CredentialFile
    if ($file.PSIsContainer -or ($file.Attributes -band [IO.FileAttributes]::ReparsePoint) -or
        $file.Name -cnotmatch '^Rehearsal-[0-9]{8}-[0-9]{6}[.]xml$' -or
        $file.DirectoryName -ine (Join-Path $env:LOCALAPPDATA 'InvestSmart-Security')) {
        throw 'Invalid rehearsal custody file'
    }
    $running = docker inspect --format '{{.State.Running}}' $container
    if ($LASTEXITCODE -ne 0 -or $running -cne 'true') { throw 'Rehearsal not running' }
    $stageRunning = docker inspect --format '{{.State.Running}}' investsmart-original-stage-db
    if ($LASTEXITCODE -ne 0 -or $stageRunning -cne 'false') { throw 'Actual stage must remain stopped' }
    $mountText = docker inspect --format '{{json .Mounts}}' $container
    if ($LASTEXITCODE -ne 0) { throw 'Cannot verify rehearsal mount' }
    $mounts = @($mountText | ConvertFrom-Json)
    $dataMount = @($mounts | Where-Object { $_.Destination -eq '/var/lib/mysql' })
    if ($dataMount.Count -ne 1 -or $dataMount[0].Type -ne 'volume' -or
        $dataMount[0].Name -cne 'investsmart-original-rehearsal-data') { throw 'Wrong rehearsal data volume' }
    $bound = @(docker port $container '3306/tcp')
    if ($LASTEXITCODE -ne 0 -or $bound.Count -ne 1 -or $bound[0] -cne '127.0.0.1:13313') {
        throw 'Wrong rehearsal binding'
    }
    if ((Get-FileHash -LiteralPath $env:SEC03_STAGE_BACKUP_PATH -Algorithm SHA256).Hash.ToLowerInvariant() -cne $expectedHash) {
        throw 'Backup integrity failure'
    }
    Write-Host 'PASS: isolated rehearsal container, data volume, binding and backup digest'
    $source = Join-Path $PSScriptRoot 'SecurityKeyRekeyOriginalStage.java'
    $dir = Join-Path ([IO.Path]::GetTempPath()) ('InvestSmart-SEC03-DPAPI-' + [guid]::NewGuid().ToString('N'))
    New-Item -ItemType Directory -Path $dir | Out-Null
    java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -d $dir $source
    if ($LASTEXITCODE -ne 0) { throw 'Runner compilation failed' }
    java -cp $dir SecurityKeyRekeyOriginalStage --self-test
    if ($LASTEXITCODE -ne 0) { throw 'Runner self-test failed' }
    $credential = Read-Host 'Rehearsal MySQL root password' -AsSecureString
    $ownedPassword = $true
    $env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', $credential).Password
    $ownedPath = $true
    $env:SEC03_REHEARSAL_XML = $file.FullName
    # Keep the physical console: do not pipeline or redirect Java.
    java -cp "$dir;$JdbcClasspath" SecurityKeyRekeyOriginalStage --execute-original-stage --inject-rollback --dpapi-rehearsal
    $rc = $LASTEXITCODE
    Write-Host "Java exit code: $rc"
    if ($rc -ne 0) { throw 'Rehearsal runner rejected execution' }
} catch {
    # Never dump exception text, values or a PowerShell error record.
    Write-Host 'BLOCKED: launcher or rehearsal failed. Review fixed status lines only.' -ForegroundColor Red
    exit 1
} finally {
    if ($ownedPassword) { Remove-Item Env:DB_PASSWORD -ErrorAction SilentlyContinue }
    if ($ownedPath) { Remove-Item Env:SEC03_REHEARSAL_XML -ErrorAction SilentlyContinue }
    if ($credential) { $credential.Dispose() }
    if ($dir -and (Test-Path -LiteralPath $dir)) { Remove-Item -LiteralPath $dir -Recurse -Force -ErrorAction SilentlyContinue }
}
