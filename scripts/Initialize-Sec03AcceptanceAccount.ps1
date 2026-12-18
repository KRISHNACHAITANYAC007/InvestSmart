[CmdletBinding()]
param([switch]$PreflightOnly)
$ErrorActionPreference='Stop'
$root=Split-Path -Parent $PSScriptRoot
Set-Location -LiteralPath $root
if($root -cne 'C:\Users\ckris\.codex\worktrees\sec03-acceptance\InvestSmart' -or (git branch --show-current) -cne 'work/sec03-isolated-acceptance'){throw 'Wrong checkout'}
& (Join-Path $PSScriptRoot 'Invoke-Sec03Baseline.ps1') -PreflightOnly
if((docker port investsmart-original-stage-db '3306/tcp') -cne '127.0.0.1:13313'){throw 'Wrong stage binding'}
$classes=Join-Path $root 'target\acceptance-tools'
java -m jdk.compiler/com.sun.tools.javac.Main -d $classes scripts\SecurityAcceptanceBaseline.java scripts\SecurityAcceptanceAccount.java
if($LASTEXITCODE -ne 0){throw 'Compilation failed'}
java -cp $classes SecurityAcceptanceAccount --self-test
if($LASTEXITCODE -ne 0){throw 'Privilege-plan self-test failed'}
$file=Join-Path $env:LOCALAPPDATA 'InvestSmart-Security\Acceptance-Evidence\runtime-account.xml'
if(Test-Path -LiteralPath $file){throw 'Runtime custody already exists; inspect previous outcome, never overwrite'}
if($PreflightOnly){Write-Host 'PASS: account provisioning preflight; no account created or password requested';return}
$rootSecret=Read-Host 'Stage MySQL root password for restricted acceptance account (hidden)' -AsSecureString
$random=New-Object byte[] 32
$rng=[Security.Cryptography.RandomNumberGenerator]::Create()
$runtimeSecret=$null
try{
    $rng.GetBytes($random)
    $runtimeValue=[Convert]::ToBase64String($random).TrimEnd('=').Replace('+','-').Replace('/','_')
    $runtimeSecret=ConvertTo-SecureString $runtimeValue -AsPlainText -Force
    $runtimeValue=$null
    # Keep custody even on partial provisioning failure. No overwrite or automatic retry.
    [pscustomobject]@{User='sec03_acceptance';StageUuid='6be63911-fa2c-11f1-a212-62cd83934af5';Secret=$runtimeSecret} | Export-Clixml -LiteralPath $file -NoClobber
    $jdbc=Join-Path $env:USERPROFILE '.m2\repository\com\mysql\mysql-connector-j\9.7.0\mysql-connector-j-9.7.0.jar'
    $info=New-Object Diagnostics.ProcessStartInfo
    $info.FileName='java.exe'
    $info.Arguments='-cp "'+$classes+';'+$jdbc+'" SecurityAcceptanceAccount'
    $info.WorkingDirectory=$root
    $info.UseShellExecute=$false
    $info.CreateNoWindow=$true
    $info.RedirectStandardInput=$true
    $info.RedirectStandardOutput=$true
    $info.RedirectStandardError=$true
    foreach($key in @($info.EnvironmentVariables.Keys)){if($key -match '^(JAVA_TOOL_OPTIONS|JDK_JAVA_OPTIONS|_JAVA_OPTIONS|CLASSPATH)$'){$info.EnvironmentVariables.Remove($key)}}
    $child=[Diagnostics.Process]::Start($info)
    foreach($secret in @($rootSecret,$runtimeSecret)){
        $ptr=[IntPtr]::Zero;$bytes=$null
        try{
            $ptr=[Runtime.InteropServices.Marshal]::SecureStringToGlobalAllocUnicode($secret)
            $text=[Runtime.InteropServices.Marshal]::PtrToStringUni($ptr)
            $bytes=[Text.Encoding]::UTF8.GetBytes($text);$text=$null
            $length=[BitConverter]::GetBytes([int]$bytes.Length)
            if([BitConverter]::IsLittleEndian){[Array]::Reverse($length)}
            $child.StandardInput.BaseStream.Write($length,0,4)
            $child.StandardInput.BaseStream.Write($bytes,0,$bytes.Length)
        }finally{
            if($bytes){[Array]::Clear($bytes,0,$bytes.Length)}
            if($ptr -ne [IntPtr]::Zero){[Runtime.InteropServices.Marshal]::ZeroFreeGlobalAllocUnicode($ptr)}
        }
    }
    $child.StandardInput.Close()
    $stdout=$child.StandardOutput.ReadToEnd();$stderr=$child.StandardError.ReadToEnd()
    $child.WaitForExit()
    if($child.ExitCode -ne 0){throw 'Account provisioning blocked; custody retained; do not retry automatically'}
    if(!$stdout.StartsWith('PASS: stage account provisioned;')){throw 'Unexpected provisioning result'}
    Write-Host $stdout.Trim()
    Write-Host 'PASS: stage-only runtime credential stored with current-user DPAPI. Application remains stopped.'
}finally{
    $rootSecret.Dispose();if($runtimeSecret){$runtimeSecret.Dispose()}
    [Array]::Clear($random,0,$random.Length);$rng.Dispose();$runtimeValue=$null
}
