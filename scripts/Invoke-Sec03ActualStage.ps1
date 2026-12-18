# Actual-stage preparation / explicit rotation / read-only post-commit verification.
# Windows PowerShell 5.1. No automatic cutover or original database connection.
[CmdletBinding()]
param(
    [Parameter(Mandatory=$true)][ValidateSet('Prepare','Rotate','Verify')][string]$Mode,
    [Parameter(Mandatory=$true)][string]$StageUuid,
    [Parameter(Mandatory=$true)][string]$JdbcClasspath,
    [string]$CredentialFile
)
$ErrorActionPreference = 'Stop'
$expectedUrl = 'jdbc:mysql://127.0.0.1:13313/investsmart_original_rekey_stage'
$rehearsalUuid = '6ecae0ac-fa33-11f1-9a9f-36e8474723ca'
$expectedHash = 'd8cf749bd298b46941683296ae7bfa4946be9527398b182caec5f2763918c90d'
$stage = 'investsmart-original-stage-db'
$rehearsal = 'investsmart-original-rehearsal-db'
$dir = $null
$credential = $null
$ownedPassword = $false
$ownedPath = $false
$ownedUuid = $false
$oldUuid = $env:SEC03_STAGE_SERVER_UUID

function New-ActualCustody {
    param([string]$Uuid,[string]$Hash)
    $folder = Get-Item -LiteralPath (Join-Path $env:LOCALAPPDATA 'InvestSmart-Security')
    if (-not $folder.PSIsContainer -or ($folder.Attributes -band [IO.FileAttributes]::ReparsePoint)) {
        throw 'Invalid custody directory'
    }
    $name = 'ActualStage-' + (Get-Date -Format 'yyyyMMdd-HHmmss') + '-' + [guid]::NewGuid().ToString('N') + '.xml'
    $path = Join-Path $folder.FullName $name
    $records = @()
    $loaded = @()
    $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
    $sha = [Security.Cryptography.SHA256]::Create()
    $random = New-Object byte[] 32
    $seen = New-Object 'System.Collections.Generic.HashSet[string]'
    try {
        for ($i=0; $i -lt 11; $i++) {
            $rng.GetBytes($random)
            if (-not $seen.Add([Convert]::ToBase64String($sha.ComputeHash($random)))) {
                throw 'Duplicate generated material'
            }
            $token = [Convert]::ToBase64String($random).TrimEnd('=').Replace('+','-').Replace('/','_')
            if ($token -cnotmatch '^[A-Za-z0-9_-]{42}[AEIMQUYcgkosw048]$') { throw 'Invalid generated token' }
            $secure = ConvertTo-SecureString $token -AsPlainText -Force
            $token = $null
            $secure.MakeReadOnly()
            $label = if ($i -eq 0) { 'ACTUAL_STAGE_KEY' } else { "ACTUAL_RECOVERY_TOKEN_$i" }
            $records += [PSCustomObject]@{Name=$label;StageUuid=$Uuid;BackupSha256=$Hash;Secret=$secure}
        }
        # Only Windows user-bound DPAPI ciphertext is written to disk.
        $records | Export-Clixml -LiteralPath $path -NoClobber
        $loaded = @(Import-Clixml -LiteralPath $path)
        if ($loaded.Count -ne 11) { throw 'Incomplete custody export' }
        for ($i=0; $i -lt 11; $i++) {
            if ($loaded[$i].Name -cne $records[$i].Name -or $loaded[$i].StageUuid -cne $Uuid -or
                $loaded[$i].BackupSha256 -cne $Hash -or
                $loaded[$i].Secret -isnot [Security.SecureString] -or $loaded[$i].Secret.Length -ne 43) {
                throw 'Custody roundtrip metadata failed'
            }
            $a = [IntPtr]::Zero
            $b = [IntPtr]::Zero
            try {
                $a = [Runtime.InteropServices.Marshal]::SecureStringToGlobalAllocUnicode($records[$i].Secret)
                $b = [Runtime.InteropServices.Marshal]::SecureStringToGlobalAllocUnicode($loaded[$i].Secret)
                $diff = 0
                for ($j=0; $j -lt 43; $j++) {
                    $diff = $diff -bor ([Runtime.InteropServices.Marshal]::ReadInt16($a,2*$j) -bxor
                        [Runtime.InteropServices.Marshal]::ReadInt16($b,2*$j))
                }
                if ($diff -ne 0) { throw 'Custody roundtrip mismatch' }
            } finally {
                if ($a -ne [IntPtr]::Zero) { [Runtime.InteropServices.Marshal]::ZeroFreeGlobalAllocUnicode($a) }
                if ($b -ne [IntPtr]::Zero) { [Runtime.InteropServices.Marshal]::ZeroFreeGlobalAllocUnicode($b) }
            }
        }
        Write-Host 'PASS: 11 newly generated actual-stage DPAPI entries stored and roundtrip verified'
        Write-Host "Actual-stage custody filename: $name"
    } finally {
        $token = $null
        [Array]::Clear($random,0,$random.Length)
        $rng.Dispose()
        $sha.Dispose()
        foreach ($r in (@($records)+@($loaded))) {
            if ($r.Secret -is [Security.SecureString]) { $r.Secret.Dispose() }
        }
    }
}

try {
    if ([guid]::Parse($StageUuid).ToString() -cne $StageUuid -or
        $StageUuid -ceq $rehearsalUuid -or $StageUuid -ceq '00000000-0000-0000-0000-000000000000' -or
        $env:DB_URL -cne $expectedUrl -or $env:DB_USERNAME -cne 'root' -or
        $env:SEC03_STAGE_SERVER_VERSION -cne '9.7.2' -or
        $env:SEC03_STAGE_BACKUP_SHA256 -cne $expectedHash -or
        -not (Test-Path -LiteralPath $env:SEC03_STAGE_BACKUP_PATH -PathType Leaf)) {
        throw 'Invalid approved actual-stage configuration'
    }
    if ($env:DB_PASSWORD -or $env:SEC03_ACTUAL_XML) { throw 'Unexpected private environment' }
    $stageRunning = docker inspect --format '{{.State.Running}}' $stage
    if ($LASTEXITCODE -ne 0 -or $stageRunning -cne 'true') { throw 'Actual stage must be running' }
    $rehearsalRunning = docker inspect --format '{{.State.Running}}' $rehearsal
    if ($LASTEXITCODE -ne 0 -or $rehearsalRunning -cne 'false') { throw 'Rehearsal must be stopped' }
    $mountText = docker inspect --format '{{json .Mounts}}' $stage
    if ($LASTEXITCODE -ne 0) { throw 'Cannot verify actual mount' }
    $mounts = @($mountText | ConvertFrom-Json)
    $dataMount = @($mounts | Where-Object { $_.Destination -eq '/var/lib/mysql' })
    if ($dataMount.Count -ne 1 -or $dataMount[0].Type -ne 'volume' -or
        $dataMount[0].Name -cne 'investsmart-original-stage-data') { throw 'Wrong actual data volume' }
    $bound = @(docker port $stage '3306/tcp')
    if ($LASTEXITCODE -ne 0 -or $bound.Count -ne 1 -or $bound[0] -cne '127.0.0.1:13313') { throw 'Wrong actual binding' }
    if ((Get-FileHash -LiteralPath $env:SEC03_STAGE_BACKUP_PATH -Algorithm SHA256).Hash.ToLowerInvariant() -cne $expectedHash) { throw 'Backup integrity failure' }
    if ($Mode -ne 'Prepare') {
        if (-not $CredentialFile) { throw 'Actual-stage custody file required' }
        $file = Get-Item -LiteralPath $CredentialFile
        if ($file.PSIsContainer -or ($file.Attributes -band [IO.FileAttributes]::ReparsePoint) -or
            $file.Name -cnotmatch '^ActualStage-[0-9]{8}-[0-9]{6}-[a-f0-9]{32}[.]xml$' -or
            $file.DirectoryName -ine (Join-Path $env:LOCALAPPDATA 'InvestSmart-Security')) { throw 'Wrong custody path' }
        $ownedPath = $true
        $env:SEC03_ACTUAL_XML = $file.FullName
    } elseif ($CredentialFile) { throw 'Preparation never imports replacement credentials' }
    Write-Host 'PASS: distinct actual-stage volume, loopback binding, rehearsal stopped and backup digest'
    $source = Join-Path $PSScriptRoot 'SecurityKeyRekeyOriginalStage.java'
    $dir = Join-Path ([IO.Path]::GetTempPath()) ('InvestSmart-SEC03-ACTUAL-' + [guid]::NewGuid().ToString('N'))
    New-Item -ItemType Directory -Path $dir | Out-Null
    java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -d $dir $source
    if ($LASTEXITCODE -ne 0) { throw 'Runner compilation failed' }
    java -cp $dir SecurityKeyRekeyOriginalStage --self-test
    if ($LASTEXITCODE -ne 0) { throw 'Runner self-test failed' }
    $credential = Read-Host 'Actual staging MySQL root password' -AsSecureString
    $ownedPassword = $true
    $env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', $credential).Password
    $ownedUuid = $true
    $env:SEC03_STAGE_SERVER_UUID = $StageUuid
    # Never pipeline or redirect the Java operator console.
    switch ($Mode) {
        'Prepare' { java -cp "$dir;$JdbcClasspath" SecurityKeyRekeyOriginalStage --dry-run-original-stage }
        'Rotate' { java -cp "$dir;$JdbcClasspath" SecurityKeyRekeyOriginalStage --execute-original-stage --dpapi-actual-stage }
        'Verify' { java -cp "$dir;$JdbcClasspath" SecurityKeyRekeyOriginalStage --verify-actual-stage-dpapi }
    }
    $rc = $LASTEXITCODE
    Write-Host "Java exit code: $rc"
    if ($rc -ne 0) { throw 'Runner rejected execution' }
    if ($Mode -eq 'Prepare') {
        New-ActualCustody -Uuid $StageUuid -Hash $expectedHash
        Write-Host 'STOP: preparation only; explicit separate owner rotation approval required.'
    }
} catch {
    Write-Host 'BLOCKED: launcher or actual-stage runner failed. Review fixed status lines only.' -ForegroundColor Red
    exit 1
} finally {
    if ($ownedPassword) { Remove-Item Env:DB_PASSWORD -ErrorAction SilentlyContinue }
    if ($ownedPath) { Remove-Item Env:SEC03_ACTUAL_XML -ErrorAction SilentlyContinue }
    if ($ownedUuid) {
        if ($null -eq $oldUuid) { Remove-Item Env:SEC03_STAGE_SERVER_UUID -ErrorAction SilentlyContinue }
        else { $env:SEC03_STAGE_SERVER_UUID = $oldUuid }
    }
    if ($credential) { $credential.Dispose() }
    if ($dir -and (Test-Path -LiteralPath $dir)) { Remove-Item -LiteralPath $dir -Recurse -Force -ErrorAction SilentlyContinue }
}
