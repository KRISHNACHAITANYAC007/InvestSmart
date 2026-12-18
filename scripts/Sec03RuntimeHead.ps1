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

$headPath=Join-Path $folder 'Acceptance-Evidence\runtime-head.dpapi'
$anchorSub='Software\InvestSmart\Sec03AcceptanceRuntime'
function Read-RegistryHead {
    $k=[Microsoft.Win32.Registry]::CurrentUser.OpenSubKey($anchorSub,$false)
    if($null -eq $k){throw 'Missing independent head anchor'}
    try {
        if($k.GetValueKind('Head') -ne [Microsoft.Win32.RegistryValueKind]::Binary){throw 'Wrong head anchor type'}
        $plain=[Security.Cryptography.ProtectedData]::Unprotect($k.GetValue('Head'),$entropy,$scope)
        try {[Text.Encoding]::UTF8.GetString($plain)}finally{[Array]::Clear($plain,0,$plain.Length)}
    }finally{$k.Dispose()}
}
function Read-RuntimeHead {
    $file=Test-Path -LiteralPath $headPath
    $k=[Microsoft.Win32.Registry]::CurrentUser.OpenSubKey($anchorSub,$false)
    $registry=$null -ne $k;if($k){$k.Dispose()}
    if(!$file -and !$registry){return 'GENESIS'}
    if(!$file -or !$registry){throw 'Incomplete head custody; manual review required'}
    $h=Read-Head $headPath
    $expected="SEC03-head-v1`n$($h.Sequence)`n$($h.Digest)"
    if((Read-RegistryHead) -cne $expected){throw 'Independent head anchor mismatch'}
    return "$($h.Sequence) $($h.Digest)"
}
function Publish-RuntimeHead([string]$output,[string]$previous){
    if($output.Contains('BLOCKED:') -or !$output.Contains('PASS: post-shutdown protected parity')){throw 'No successful session; head unchanged'}
    $matches=[regex]::Matches($output,'(?m)^CHECKPOINT: ([1-9][0-9]*) ([a-f0-9]{64})\r?$')
    if($matches.Count -ne 1){throw 'Missing unambiguous prepared checkpoint'}
    $n=[long]$matches[0].Groups[1].Value;$digest=$matches[0].Groups[2].Value
    if((Read-RuntimeHead) -cne $previous){throw 'Stale head publication'}
    if($previous -ceq 'GENESIS'){$old=0;$oldDigest=''}else{$parts=$previous.Split(' ');$old=[long]$parts[0];$oldDigest=$parts[1]}
    Write-Head $headPath $n $digest $old $oldDigest
    $plain=[byte[]](Encode-Head $n $digest)
    try {
        $blob=[Security.Cryptography.ProtectedData]::Protect($plain,$entropy,$scope)
        $k=[Microsoft.Win32.Registry]::CurrentUser.CreateSubKey($anchorSub)
        try {$k.SetValue('Head',$blob,[Microsoft.Win32.RegistryValueKind]::Binary);$k.Flush()}finally{$k.Dispose()}
    }finally{[Array]::Clear($plain,0,$plain.Length)}
    if((Read-RuntimeHead) -cne "$n $digest"){throw 'Head publication verification failed'}
    Write-Host 'PASS: authenticated checkpoint and independent DPAPI/Registry head published.'
}
