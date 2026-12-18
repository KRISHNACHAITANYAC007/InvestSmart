$ErrorActionPreference='Stop'
$root=(Get-Location).Path
if((git rev-parse HEAD) -cne 'b7036cefa004c852bccfe85347357251aa5b978f' -or @(git status --short).Count){throw 'Unexpected checkout'}
if(@(Get-NetTCPConnection -State Listen -LocalPort 18447,18448 -ErrorAction SilentlyContinue).Count){throw 'Acceptance listeners active'}
$folder=Join-Path $env:LOCALAPPDATA 'InvestSmart-Security'
$work=Join-Path $env:TEMP ('sec03-review-'+[guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $work | Out-Null
$runtime=$null;$keys=$null;$proc=$null
try {
  & javac -d $work scripts\SecurityAcceptanceBaseline.java scripts\SecurityAcceptanceAccount.java scripts\SecurityAcceptanceDelta.java scripts\SecurityAcceptanceRuntime.java (Join-Path $PSScriptRoot 'SecurityAcceptanceMigrationReview.java') (Join-Path $PSScriptRoot 'SecurityAcceptanceLiveReview.java')
  if($LASTEXITCODE){throw 'Compilation failed'}
  & java -cp $work SecurityAcceptanceLiveReview --self-test
  if($LASTEXITCODE){throw 'Self-test failed'}
  $jar=Join-Path $root 'target\InvestSmart-0.0.1-SNAPSHOT.jar'
  if((Get-FileHash $jar).Hash -cne '03767EC4FD4FEA00ADDF385EEC1EF3C8F26AD296CA8D97A788472978D6DF9966'){throw 'JAR integrity mismatch'}
  Push-Location $work
  try { & jar xf $jar; if($LASTEXITCODE){throw 'Extraction failed'} } finally {Pop-Location}
  $runtime=Import-Clixml -LiteralPath (Join-Path $folder 'Acceptance-Evidence\runtime-account.xml')
  $keys=@(Import-Clixml -LiteralPath (Join-Path $folder 'ActualStage-20261218-102039-421cc4aabb3f405986b0406b06b61203.xml'))
  $info=New-Object Diagnostics.ProcessStartInfo
  $info.FileName='java.exe';$info.Arguments='-cp "'+$work+';'+$work+'\BOOT-INF\lib\*" SecurityAcceptanceLiveReview';$info.WorkingDirectory=$root;$info.UseShellExecute=$false;$info.RedirectStandardInput=$true
  foreach($name in @($info.EnvironmentVariables.Keys)){if($name -match '^(JAVA_TOOL_OPTIONS|JDK_JAVA_OPTIONS|_JAVA_OPTIONS|CLASSPATH)$'){$info.EnvironmentVariables.Remove($name)}}
  $proc=[Diagnostics.Process]::Start($info)
  foreach($secret in @($runtime.Secret,$keys[0].Secret)){
    $ptr=[Runtime.InteropServices.Marshal]::SecureStringToGlobalAllocUnicode($secret);$bytes=$null
    try {$bytes=[Text.Encoding]::UTF8.GetBytes([Runtime.InteropServices.Marshal]::PtrToStringUni($ptr));$len=[BitConverter]::GetBytes([int]$bytes.Length);if([BitConverter]::IsLittleEndian){[Array]::Reverse($len)};$proc.StandardInput.BaseStream.Write($len,0,4);$proc.StandardInput.BaseStream.Write($bytes,0,$bytes.Length)} finally {if($bytes){[Array]::Clear($bytes,0,$bytes.Length)};[Runtime.InteropServices.Marshal]::ZeroFreeGlobalAllocUnicode($ptr)}
  }
  $proc.StandardInput.Close();if(!$proc.WaitForExit(120000)){throw 'Review timeout'};if($proc.ExitCode){throw 'Live review blocked'}
} finally {
  if($proc -and !$proc.HasExited){$proc.Kill();$proc.WaitForExit()}
  if($runtime.Secret){$runtime.Secret.Dispose()};foreach($k in $keys){if($k.Secret -is [Security.SecureString]){$k.Secret.Dispose()}}
  Remove-Item -LiteralPath $work -Recurse -Force
}
