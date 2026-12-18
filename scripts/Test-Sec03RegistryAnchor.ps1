# Isolated Windows PowerShell 5.1 test. Never touches real custody or database.
[CmdletBinding()] param()
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Security
$id = [Guid]::NewGuid().ToString('N')
$sub = "Software\InvestSmart-Sec03-AnchorTest-$id"
$dir = Join-Path $env:LOCALAPPDATA "InvestSmart-Sec03-AnchorTest-$id"
$entropy = [Text.Encoding]::UTF8.GetBytes("InvestSmart/SEC03/registry-anchor-test/v1/$id")
$scope = [Security.Cryptography.DataProtectionScope]::CurrentUser
function Protect-Head([long]$n,[string]$digest) {
    if ($n -lt 1 -or $digest -cnotmatch '^[a-f0-9]{64}$') { throw 'Invalid head' }
    $plain = [Text.Encoding]::UTF8.GetBytes("SEC03-anchor-v1`n$n`n$digest")
    try { ,([Security.Cryptography.ProtectedData]::Protect($plain,$entropy,$scope)) }
    finally { [Array]::Clear($plain,0,$plain.Length) }
}
function Decode-Head([byte[]]$blob) {
    if ($null -eq $blob -or $blob.Length -lt 1 -or $blob.Length -gt 4096) { throw 'Missing or invalid blob' }
    $plain = [Security.Cryptography.ProtectedData]::Unprotect($blob,$entropy,$scope)
    try {
        $s = [Text.Encoding]::UTF8.GetString($plain)
        if ($s -cnotmatch '\ASEC03-anchor-v1\n([1-9][0-9]{0,18})\n([a-f0-9]{64})\z') { throw 'Invalid anchor format' }
        [pscustomobject]@{ Sequence = [long]$Matches[1]; Digest = $Matches[2] }
    } finally { [Array]::Clear($plain,0,$plain.Length) }
}
function Read-Anchor {
    $k = [Microsoft.Win32.Registry]::CurrentUser.OpenSubKey($sub,$false)
    if ($null -eq $k) { throw 'Missing registry anchor' }
    try {
        if ($k.GetValueKind('Head') -ne [Microsoft.Win32.RegistryValueKind]::Binary) { throw 'Wrong registry type' }
        Decode-Head ($k.GetValue('Head'))
    } finally { $k.Dispose() }
}
function Assert-Match($a,$b) {
    if ($a.Sequence -ne $b.Sequence -or $a.Digest -cne $b.Digest) { throw 'Anchor mismatch' }
}
function Publish-Anchor([long]$n,[string]$digest,[long]$expected,[string]$previous) {
    # Exclusive test lock held by caller. Genesis is explicit, never automatic recovery.
    if ($expected -eq 0) {
        if ($n -ne 1 -or (Test-Path "HKCU:\$sub")) { throw 'Invalid genesis' }
    } else {
        Assert-Match (Read-Anchor) ([pscustomobject]@{Sequence=$expected;Digest=$previous})
        if ($n -ne ($expected + 1)) { throw 'Invalid successor' }
    }
    $blob = Protect-Head $n $digest
    $k = [Microsoft.Win32.Registry]::CurrentUser.CreateSubKey($sub)
    try { $k.SetValue('Head',$blob,[Microsoft.Win32.RegistryValueKind]::Binary); $k.Flush() }
    finally { $k.Dispose() }
    Assert-Match (Read-Anchor) ([pscustomobject]@{Sequence=$n;Digest=$digest})
}
function Assert-Local { Assert-Match (Read-Anchor) (Decode-Head ([IO.File]::ReadAllBytes($path))) }
function Reject([scriptblock]$action) {
    $failed = $false
    try { & $action } catch { $failed = $true }
    if (-not $failed) { throw 'Expected rejection' }
}
[void][IO.Directory]::CreateDirectory($dir)
$path = Join-Path $dir 'head.dpapi'
$lock = $null
try {
    $lock = [IO.File]::Open((Join-Path $dir 'lock'),[IO.FileMode]::CreateNew,[IO.FileAccess]::ReadWrite,[IO.FileShare]::None)
    $a = 'a'*64; $b = 'b'*64
    Reject { Read-Anchor }
    Publish-Anchor 1 $a 0 ''
    $old = Protect-Head 1 $a; $new = Protect-Head 2 $b
    [IO.File]::WriteAllBytes($path,$old); Assert-Local
    Reject { Publish-Anchor 1 $a 0 '' }
    Reject { Publish-Anchor 3 $b 1 $a }
    Reject { Publish-Anchor 2 $b 1 $b }
    [IO.File]::WriteAllBytes($path,$new); Reject { Assert-Local } # interrupted publication
    Publish-Anchor 2 $b 1 $a; Assert-Local
    Reject { Publish-Anchor 2 $b 1 $a }
    [IO.File]::WriteAllBytes($path,$old); Reject { Assert-Local } # local rollback
    $bad = [byte[]]$new.Clone(); $bad[0] = $bad[0] -bxor 1
    [IO.File]::WriteAllBytes($path,$bad); Reject { Assert-Local }
    Remove-Item -LiteralPath $path; Reject { Assert-Local }
    [IO.File]::WriteAllBytes($path,$new); Assert-Local
    [Microsoft.Win32.Registry]::CurrentUser.DeleteSubKeyTree($sub); Reject { Assert-Local }
    Write-Output 'PASS: isolated registry anchor, successor checks, local rollback, corruption, missing state and interrupted publication'
    Write-Output 'LIMITATION: coordinated registry and file rollback is not detectable; no startup authorization'
} finally {
    if ($null -ne $lock) { $lock.Dispose() }
    if (Test-Path "HKCU:\$sub") { [Microsoft.Win32.Registry]::CurrentUser.DeleteSubKeyTree($sub) }
    Remove-Item -LiteralPath $dir -Recurse -Force
}
