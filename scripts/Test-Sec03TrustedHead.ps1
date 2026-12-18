# Isolated DPAPI custody self-test only. No production head or database access.
[CmdletBinding()]
param()
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Security
$entropy = [Text.Encoding]::UTF8.GetBytes('InvestSmart/SEC03/trusted-head/v1')
$scope = [Security.Cryptography.DataProtectionScope]::CurrentUser
function Encode-Head([long]$Sequence,[string]$Digest) {
    if ($Sequence -lt 1 -or $Digest -cnotmatch '^[a-f0-9]{64}$') { throw 'Invalid head' }
    [Text.Encoding]::UTF8.GetBytes("SEC03-head-v1`n$Sequence`n$Digest")
}
function Read-Head([string]$Path) {
    $item = Get-Item -LiteralPath $Path -ErrorAction Stop
    if ($item.PSIsContainer -or ($item.Attributes -band [IO.FileAttributes]::ReparsePoint) -or $item.Length -gt 4096) { throw 'Invalid head file' }
    $plain = [Security.Cryptography.ProtectedData]::Unprotect([IO.File]::ReadAllBytes($Path),$entropy,$scope)
    try {
        $s = [Text.Encoding]::UTF8.GetString($plain)
        if ($s -cnotmatch '\ASEC03-head-v1\n([1-9][0-9]{0,18})\n([a-f0-9]{64})\z') { throw 'Invalid head format' }
        [pscustomobject]@{ Sequence = [long]$Matches[1]; Digest = $Matches[2] }
    } finally { [Array]::Clear($plain,0,$plain.Length) }
}
function Write-Head([string]$Path,[long]$Sequence,[string]$Digest,[long]$ExpectedSequence,[string]$ExpectedDigest) {
    # Caller must hold the exclusive custody lock throughout read/verify/publish.
    if ($ExpectedSequence -eq 0) {
        if ($Sequence -ne 1 -or (Test-Path -LiteralPath $Path)) { throw 'Invalid genesis' }
    } else {
        $old = Read-Head $Path
        if ($old.Sequence -ne $ExpectedSequence -or $old.Digest -cne $ExpectedDigest -or $Sequence -ne ($ExpectedSequence + 1)) { throw 'Stale or invalid successor' }
    }
    $plain = [byte[]](Encode-Head $Sequence $Digest)
    $tmp = "$Path.$([guid]::NewGuid().ToString('N')).tmp"
    try {
        $blob = [Security.Cryptography.ProtectedData]::Protect($plain,$entropy,$scope)
        $stream = [IO.File]::Open($tmp,[IO.FileMode]::CreateNew,[IO.FileAccess]::Write,[IO.FileShare]::None)
        try { $stream.Write($blob,0,$blob.Length); $stream.Flush($true) } finally { $stream.Dispose() }
        if ($ExpectedSequence -eq 0) { [IO.File]::Move($tmp,$Path) } else { [IO.File]::Replace($tmp,$Path,($Path + "." + [Guid]::NewGuid().ToString("N") + ".bak")) }
        $actual = Read-Head $Path
        if ($actual.Sequence -ne $Sequence -or $actual.Digest -cne $Digest) { throw 'Publication verification failed' }
    } finally { [Array]::Clear($plain,0,$plain.Length); if (Test-Path -LiteralPath $tmp) { Remove-Item -LiteralPath $tmp -Force } }
}
function Expect-Rejection([scriptblock]$Action) {
    $rejected = $false
    try { & $Action } catch { $rejected = $true }
    if (-not $rejected) { throw 'Expected rejection' }
}
$dir = Join-Path $env:LOCALAPPDATA ('InvestSmart-Sec03-HeadTest-' + [guid]::NewGuid().ToString('N'))
[void][IO.Directory]::CreateDirectory($dir)
$lock = $null
try {
    $lock = [IO.File]::Open((Join-Path $dir 'lock'),[IO.FileMode]::CreateNew,[IO.FileAccess]::ReadWrite,[IO.FileShare]::None)
    $p = Join-Path $dir 'head.dpapi'; $a = 'a'*64; $b = 'b'*64
    Expect-Rejection { Read-Head $p }
    Write-Head $p 1 $a 0 ''
    $oldBlob = [IO.File]::ReadAllBytes($p)
    Expect-Rejection { Write-Head $p 1 $a 0 '' }
    Write-Head $p 2 $b 1 $a
    Expect-Rejection { Write-Head $p 2 $b 1 $a }
    Expect-Rejection { Write-Head $p 4 $a 2 $b }
    Expect-Rejection { Write-Head $p 3 $a 2 $a }
    $good = [IO.File]::ReadAllBytes($p); $bad = [byte[]]$good.Clone(); $bad[0] = $bad[0] -bxor 1
    [IO.File]::WriteAllBytes($p,$bad); Expect-Rejection { Read-Head $p }
    [IO.File]::WriteAllBytes($p,$good)
    [IO.File]::WriteAllText((Join-Path $dir 'orphan.tmp'),'interrupted')
    if ((Read-Head $p).Sequence -ne 2) { throw 'Orphan affected head' }
    # Demonstrate the explicit limitation: DPAPI accepts a previously valid blob.
    [IO.File]::WriteAllBytes($p,$oldBlob)
    if ((Read-Head $p).Sequence -ne 1) { throw 'Unexpected rollback demonstration result' }
    Write-Output 'PASS: DPAPI custody, atomic publication, stale successor, corruption and orphan checks'
    Write-Output 'LIMITATION CONFIRMED: whole-head rollback requires an independent trusted anchor; no startup authorization'
} finally {
    if ($null -ne $lock) { $lock.Dispose() }
    Remove-Item -LiteralPath $dir -Recurse -Force
}
