[CmdletBinding()]
param()
$ErrorActionPreference='Stop'
$root=Split-Path -Parent $PSScriptRoot
Set-Location -LiteralPath $root
if((git branch --show-current) -cne 'work/sec03-isolated-acceptance'){throw 'Wrong checkout'}
if((docker port investsmart-original-stage-db '3306/tcp') -cne '127.0.0.1:13313'){throw 'Wrong binding'}
$folder=Join-Path $env:LOCALAPPDATA 'InvestSmart-Security'
$runtime=Import-Clixml -LiteralPath (Join-Path $folder 'Acceptance-Evidence\runtime-account.xml')
$keys=@(Import-Clixml -LiteralPath (Join-Path $folder 'ActualStage-20261218-102039-421cc4aabb3f405986b0406b06b61203.xml'))
$uuid='6be63911-fa2c-11f1-a212-62cd83934af5'
try{
    if($runtime.User -cne 'sec03_acceptance' -or $runtime.StageUuid -cne $uuid -or $runtime.Secret -isnot [Security.SecureString]){throw 'Runtime custody mismatch'}
    if($keys.Count -ne 11 -or $keys[0].Name -cne 'ACTUAL_STAGE_KEY' -or $keys[0].StageUuid -cne $uuid -or $keys[0].BackupSha256 -cne 'd8cf749bd298b46941683296ae7bfa4946be9527398b182caec5f2763918c90d' -or $keys[0].Secret -isnot [Security.SecureString]){throw 'Committed custody mismatch'}
    $classes=Join-Path $root 'target\acceptance-tools'
    java -m jdk.compiler/com.sun.tools.javac.Main -d $classes scripts\SecurityAcceptanceBaseline.java scripts\SecurityAcceptanceAccount.java
    if($LASTEXITCODE -ne 0){throw 'Compilation failed'}
    $jdbc=Join-Path $env:USERPROFILE '.m2\repository\com\mysql\mysql-connector-j\9.7.0\mysql-connector-j-9.7.0.jar'
    $info=New-Object Diagnostics.ProcessStartInfo
    $info.FileName='java.exe';$info.Arguments='-cp "'+$classes+';'+$jdbc+'" SecurityAcceptanceAccount --verify'
    $info.WorkingDirectory=$root;$info.UseShellExecute=$false;$info.CreateNoWindow=$true
    $info.RedirectStandardInput=$true;$info.RedirectStandardOutput=$true;$info.RedirectStandardError=$true
    foreach($name in @($info.EnvironmentVariables.Keys)){if($name -match '^(JAVA_TOOL_OPTIONS|JDK_JAVA_OPTIONS|_JAVA_OPTIONS|CLASSPATH)$'){$info.EnvironmentVariables.Remove($name)}}
    $child=[Diagnostics.Process]::Start($info)
    foreach($secret in @($runtime.Secret,$keys[0].Secret)){
        $ptr=[IntPtr]::Zero;$bytes=$null
        try{
            $ptr=[Runtime.InteropServices.Marshal]::SecureStringToGlobalAllocUnicode($secret)
            $text=[Runtime.InteropServices.Marshal]::PtrToStringUni($ptr)
            $bytes=[Text.Encoding]::UTF8.GetBytes($text);$text=$null
            $length=[BitConverter]::GetBytes([int]$bytes.Length);if([BitConverter]::IsLittleEndian){[Array]::Reverse($length)}
            $child.StandardInput.BaseStream.Write($length,0,4);$child.StandardInput.BaseStream.Write($bytes,0,$bytes.Length)
        }finally{if($bytes){[Array]::Clear($bytes,0,$bytes.Length)};if($ptr -ne [IntPtr]::Zero){[Runtime.InteropServices.Marshal]::ZeroFreeGlobalAllocUnicode($ptr)}}
    }
    $child.StandardInput.Close()
    if(!$child.WaitForExit(30000)){$child.Kill();throw 'Verification timeout'}
    $result=$child.StandardOutput.ReadToEnd()
    if($child.ExitCode -ne 0 -or !$result.StartsWith('PASS: restricted account identity,')){throw 'Runtime identity/key/privilege verification blocked'}
    Write-Host $result.Trim()
}finally{
    if($runtime.Secret -is [Security.SecureString]){$runtime.Secret.Dispose()}
    foreach($record in $keys){if($record.Secret -is [Security.SecureString]){$record.Secret.Dispose()}}
}
