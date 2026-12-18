[CmdletBinding()]
param([switch]$Run,[switch]$ManagedSession)
$ErrorActionPreference='Stop'
$root=Split-Path -Parent $PSScriptRoot
Set-Location -LiteralPath $root
# Repeat pinned artifact/source checks even when this internal wrapper is invoked directly.
$parseErrors=$null
$ast=[Management.Automation.Language.Parser]::ParseFile((Join-Path $root 'scripts\Start-Sec03Acceptance.ps1'),[ref]$null,[ref]$parseErrors)
if($parseErrors.Count){throw 'Launcher integrity specification parse failed'}
$specs=@()
foreach($node in $ast.FindAll({param($a) $a -is [Management.Automation.Language.HashtableAst]},$true)){
    try{$value=$node.SafeGetValue();if($value.ContainsKey('target\InvestSmart-0.0.1-SNAPSHOT.jar')){$specs+=,$value}}catch{}
}
if($specs.Count -ne 1){throw 'Missing unambiguous pinned launch specification'}
foreach($relative in $specs[0].Keys){
    $absolute=[IO.Path]::GetFullPath((Join-Path $root $relative))
    if(!$absolute.StartsWith($root+'\',[StringComparison]::OrdinalIgnoreCase) -or (Get-FileHash -LiteralPath $absolute -Algorithm SHA256).Hash -cne $specs[0][$relative]){throw 'Pinned runtime artifact/source integrity failure'}
}
& (Join-Path $PSScriptRoot 'Test-Sec03RuntimeCustody.ps1') -V2
$folder=Join-Path $env:LOCALAPPDATA 'InvestSmart-Security'
. (Join-Path $PSScriptRoot 'Sec03RuntimeHead.ps1')
$custodyLock=[IO.File]::Open((Join-Path $folder 'Acceptance-Evidence\runtime-head.lock'),[IO.FileMode]::OpenOrCreate,[IO.FileAccess]::ReadWrite,[IO.FileShare]::None)
$trustedHead=Read-RuntimeHead
$runtime=Import-Clixml -LiteralPath (Join-Path $folder 'Acceptance-Evidence\runtime-account.xml')
$keys=@(Import-Clixml -LiteralPath (Join-Path $folder 'ActualStage-20261218-102039-421cc4aabb3f405986b0406b06b61203.xml'))
$java=$null;$proxy=$null;$pfxPassword=$null;$channel=$null;$jwt=$null;$sessionPfx=$null
$statusFile=Join-Path $folder ('Acceptance-Evidence\launch-'+[guid]::NewGuid().ToString('N')+'.status')
function Random-Secret{
    $bytes=New-Object byte[] 32;$rng=[Security.Cryptography.RandomNumberGenerator]::Create()
    try{$rng.GetBytes($bytes);$value=[Convert]::ToBase64String($bytes).TrimEnd('=').Replace('+','-').Replace('/','_');$secret=New-Object Security.SecureString;foreach($c in $value.ToCharArray()){$secret.AppendChar($c)};$secret.MakeReadOnly();return ,$secret}
    finally{[Array]::Clear($bytes,0,$bytes.Length);$rng.Dispose();$value=$null}
}
function Private-Bytes([Security.SecureString]$secret){
    $ptr=[IntPtr]::Zero
    try{$ptr=[Runtime.InteropServices.Marshal]::SecureStringToGlobalAllocUnicode($secret);$text=[Runtime.InteropServices.Marshal]::PtrToStringUni($ptr);return ,[Text.Encoding]::UTF8.GetBytes($text)}
    finally{$text=$null;if($ptr -ne [IntPtr]::Zero){[Runtime.InteropServices.Marshal]::ZeroFreeGlobalAllocUnicode($ptr)}}
}
function Send-Frame($process,[Security.SecureString]$secret){
    $bytes=Private-Bytes $secret
    try{$length=[BitConverter]::GetBytes([int]$bytes.Length);if([BitConverter]::IsLittleEndian){[Array]::Reverse($length)};$process.StandardInput.BaseStream.Write($length,0,4);$process.StandardInput.BaseStream.Write($bytes,0,$bytes.Length);$process.StandardInput.BaseStream.Flush()}
    finally{[Array]::Clear($bytes,0,$bytes.Length)}
}
function Process-Info([string]$exe,[string]$arguments){
    $info=New-Object Diagnostics.ProcessStartInfo
    $info.FileName=$exe;$info.Arguments=$arguments;$info.WorkingDirectory=$root;$info.UseShellExecute=$false;$info.CreateNoWindow=$true
    $info.RedirectStandardInput=$true;$info.RedirectStandardOutput=$true;$info.RedirectStandardError=$true
    foreach($name in @($info.EnvironmentVariables.Keys)){if($name -match '^(SPRING_|SEC03_|INVESTSMART_|UPSTOX_|JWT_|DB_|VITE_|AI_|SMTP_|MYSQL_|SERVER_|MANAGEMENT_|LOGGING_|JAVA_TOOL_OPTIONS$|JDK_JAVA_OPTIONS$|_JAVA_OPTIONS$|CLASSPATH$|PUBLIC_URL$|CORS_ORIGINS$|SECURITY_ENCRYPTION_KEY$)'){$info.EnvironmentVariables.Remove($name)}}
    return $info
}
function Wait-Listener($process,[int]$port){
    for($i=0;$i -lt 120;$i++){
        if($process.HasExited){throw 'Owned application process exited before health check'}
        $listeners=@(Get-NetTCPConnection -State Listen -LocalPort $port -ErrorAction SilentlyContinue)
        if($listeners.Count){if($listeners.Count -ne 1 -or $listeners[0].LocalAddress -cne '127.0.0.1' -or $listeners[0].OwningProcess -ne $process.Id){throw 'Listener ownership or binding mismatch'};return}
        Start-Sleep -Milliseconds 1000
    };throw 'Owned listener startup timeout'
}
function Start-Proxy{
    $nodeInfo=Process-Info 'node.exe' ('"'+(Join-Path $PSScriptRoot 'sec03-https-proxy.cjs')+'"')
    $bytes=Private-Bytes $channel
    try{$nodeInfo.EnvironmentVariables['SEC03_PROXY_TOKEN']=[Text.Encoding]::UTF8.GetString($bytes)}finally{[Array]::Clear($bytes,0,$bytes.Length)}
    $nodeInfo.EnvironmentVariables['SEC03_PFX_PATH']=$sessionPfx
    $owned=[Diagnostics.Process]::Start($nodeInfo);$nodeInfo.EnvironmentVariables.Remove('SEC03_PROXY_TOKEN')
    $bytes=Private-Bytes $pfxPassword
    try{$owned.StandardInput.BaseStream.Write($bytes,0,$bytes.Length);$owned.StandardInput.Close()}finally{[Array]::Clear($bytes,0,$bytes.Length)}
    return $owned
}
try{
    $classes=Join-Path $root 'target\acceptance-tools'
    java -m jdk.compiler/com.sun.tools.javac.Main -d $classes scripts\SecurityAcceptanceBaseline.java scripts\SecurityAcceptanceAccount.java scripts\SecurityAcceptanceDelta.java scripts\SecurityAcceptanceDeltaTest.java scripts\SecurityAcceptanceRuntime.java scripts\SecurityAcceptanceCheckpoint.java scripts\SecurityAcceptanceCheckpointStore.java scripts\SecurityAcceptanceMigrationReview.java scripts\SecurityAcceptanceLiveReview.java
    if($LASTEXITCODE -ne 0){throw 'Runtime supervisor compilation failed'}
    java -cp $classes SecurityAcceptanceDeltaTest
    if($LASTEXITCODE -ne 0){throw 'Delta self-tests failed'}
    $extract=Join-Path $folder ('Acceptance-Evidence\artifact-'+[guid]::NewGuid().ToString('N'))
    New-Item -ItemType Directory -Path $extract | Out-Null
    Push-Location $extract
    try{jar xf (Join-Path $root 'target\InvestSmart-0.0.1-SNAPSHOT.jar');if($LASTEXITCODE -ne 0){throw 'Artifact extraction failed'}}finally{Pop-Location}
    $classpath=$classes+';'+(Join-Path $extract 'BOOT-INF\classes')+';'+(Join-Path $extract 'BOOT-INF\lib\*')
    $channel=Random-Secret;$jwt=Random-Secret
    $mode=if($Run){'--run'}else{'--preflight'}
    $info=Process-Info 'java.exe' ('-cp "'+$classpath+'" SecurityAcceptanceRuntime '+$mode)
    # Reuse the existing trusted certificate/private key in the current-user store.
    # Export only an encrypted session copy, never create a new key or change existing PFX custody.
    $pfxPassword=Random-Secret
    $store=New-Object Security.Cryptography.X509Certificates.X509Store('My','CurrentUser')
    try{
        $store.Open([Security.Cryptography.X509Certificates.OpenFlags]::ReadOnly)
        $matches=$store.Certificates.Find([Security.Cryptography.X509Certificates.X509FindType]::FindByThumbprint,'654D4FE46CC879B3165D833037201CFD16795191',$true)
        if($matches.Count -ne 1){throw 'Existing trusted localhost certificate unavailable'}
        $cert=$matches[0]
        $bytes=Private-Bytes $pfxPassword
        try{
            $passwordText=[Text.Encoding]::UTF8.GetString($bytes)
            if($cert.Thumbprint -cne '654D4FE46CC879B3165D833037201CFD16795191' -or !$cert.HasPrivateKey -or !$cert.Verify() -or $cert.NotAfter -le (Get-Date) -or $cert.NotBefore -gt (Get-Date)){throw 'Trusted localhost certificate verification failed'}
            $encrypted=$cert.Export([Security.Cryptography.X509Certificates.X509ContentType]::Pfx,$passwordText)
            $sessionPfx=Join-Path $folder ('Acceptance-Evidence\https-'+[guid]::NewGuid().ToString('N')+'.pfx')
            $stream=[IO.File]::Open($sessionPfx,[IO.FileMode]::CreateNew,[IO.FileAccess]::Write)
            try{$stream.Write($encrypted,0,$encrypted.Length)}finally{$stream.Dispose();[Array]::Clear($encrypted,0,$encrypted.Length)}
        }finally{[Array]::Clear($bytes,0,$bytes.Length);$passwordText=$null;if($cert){$cert.Dispose()}}
    }finally{$store.Close()}
    $java=[Diagnostics.Process]::Start($info)
    foreach($secret in @($runtime.Secret,$keys[0].Secret,$channel,$jwt)){Send-Frame $java $secret}
    $headSecret=New-Object Security.SecureString;foreach($c in $trustedHead.ToCharArray()){$headSecret.AppendChar($c)}
    try{Send-Frame $java $headSecret}finally{$headSecret.Dispose()}
    if(!$Run){
        $java.StandardInput.Close()
        if(!$java.WaitForExit(60000)){throw 'Runtime preflight timeout'}
        $result=$java.StandardOutput.ReadToEnd()
        if($java.ExitCode -ne 0 -or $result.Contains('BLOCKED:') -or !$result.Contains('PASS: post-shutdown protected parity')){throw 'Runtime preflight or parity blocked'}
        Publish-RuntimeHead $result $trustedHead
        foreach($line in $result.Split("`n")){if($line.StartsWith('PASS:')){Write-Host $line.Trim()}}
        $proxy=Start-Proxy
        Wait-Listener $proxy 18447
        $page=Invoke-WebRequest -UseBasicParsing -Uri 'https://localhost:18447/' -TimeoutSec 15
        if($page.StatusCode -ne 200){throw 'Trusted TLS/static frontend preflight failed'}
        Write-Host 'PASS: actual trusted localhost HTTPS and built frontend; original certificate/private key reused.'
        Write-Host 'PASS: guarded-runtime preflight complete; acceptance application was not started.'
        return
    }
    Wait-Listener $java 18448
    # Direct backend requests must fail without the private proxy header.
    $request=[Net.HttpWebRequest]::Create('http://127.0.0.1:18448/health');$request.Timeout=10000
    $status=0
    try{$response=$request.GetResponse();$status=[int]$response.StatusCode;$response.Close()}catch [Net.WebException]{if($_.Exception.Response){$status=[int]$_.Exception.Response.StatusCode;$_.Exception.Response.Close()}}
    if($status -ne 403){throw 'Direct backend protection check failed'}
    $proxy=Start-Proxy
    Wait-Listener $proxy 18447
    $response=Invoke-WebRequest -UseBasicParsing -Uri 'https://localhost:18447/api/health' -TimeoutSec 15
    if($response.StatusCode -ne 200){throw 'Trusted HTTPS health check failed'}
    $csrf=Invoke-WebRequest -UseBasicParsing -Uri 'https://localhost:18447/api/auth/csrf' -SessionVariable csrfSession -TimeoutSec 15
    if($csrf.StatusCode -ne 200 -or $csrf.Headers['Set-Cookie'] -notmatch '(?i)secure'){throw 'Secure CSRF cookie check failed'}
    $status=0
    try{$r=Invoke-WebRequest -UseBasicParsing -Method Post -Uri 'https://localhost:18447/api/auth/login' -ContentType 'application/json' -Body '{}' -TimeoutSec 10;$status=$r.StatusCode}catch{if($_.Exception.Response){$status=[int]$_.Exception.Response.StatusCode}}
    if($status -ne 403){throw 'Missing-CSRF rejection failed'}
    foreach($path in @('/api/users/me','/api/orders','/api/admin/financial')){
        $status=0;try{$r=Invoke-WebRequest -UseBasicParsing -Uri ('https://localhost:18447'+$path) -TimeoutSec 10;$status=$r.StatusCode}catch{if($_.Exception.Response){$status=[int]$_.Exception.Response.StatusCode}}
        if($path -eq '/api/users/me'){if($status -ne 401){throw 'Signed-out boundary failed'}}elseif($status -ne 403){throw 'Financial boundary failed'}
    }
    $java.StandardInput.BaseStream.WriteByte(1);$java.StandardInput.BaseStream.Flush()
    Write-Host 'PASS: owned loopback listeners, direct-backend rejection, trusted HTTPS health, signed-out and financial boundaries.'
    [IO.File]::WriteAllText($statusFile,('READY supervisor='+$PID+' backend='+$java.Id+' proxy='+$proxy.Id+'; TLS/health/direct-backend/signed-out/financial/CSRF checks PASS'))
    Write-Host 'Acceptance application is ready at https://localhost:18447. Keep this supervisor open.'
    if($ManagedSession){
        Write-Host 'Managed acceptance session: owner-only stop signal requests graceful shutdown and parity verification.'
        while(!$java.HasExited -and !$proxy.HasExited -and !(Test-Path -LiteralPath ($statusFile+'.stop'))){Start-Sleep -Milliseconds 1000}
        if($java.HasExited -or $proxy.HasExited){throw 'Owned runtime process exited unexpectedly; inspect parity evidence'}
    }else{Read-Host 'Press Enter only when the authentication session is finished, to stop and verify parity' | Out-Null}
}finally{
    if($Run){[IO.File]::WriteAllText($statusFile,'STOPPED; inspect session result for final parity status')}
    if($proxy -and !$proxy.HasExited){$proxy.Kill();$proxy.WaitForExit()}
    if($java -and !$java.HasExited){
        try{$java.StandardInput.BaseStream.WriteByte(0);$java.StandardInput.Close()}catch{}
        if(!$java.WaitForExit(45000)){$java.Kill();Write-Host 'BLOCKED: forced shutdown; final parity evidence incomplete.'}
    }
    $publicationFailure=$null
    if($java -and $Run){$output=$java.StandardOutput.ReadToEnd();if($java.ExitCode -eq 0){try{Publish-RuntimeHead $output $trustedHead}catch{$publicationFailure=$_}}else{$publicationFailure='BLOCKED: owned backend exited unsuccessfully; no head published'};foreach($line in $output.Split("`n")){if($line.StartsWith('PASS:') -or $line.StartsWith('BLOCKED:')){Write-Host $line.Trim()}}}
    if($runtime.Secret){$runtime.Secret.Dispose()};foreach($record in $keys){if($record.Secret -is [Security.SecureString]){$record.Secret.Dispose()}}
    foreach($secret in @($channel,$jwt,$pfxPassword)){if($secret){$secret.Dispose()}}
    if($custodyLock){$custodyLock.Dispose()}
    if($sessionPfx -and (Test-Path -LiteralPath $sessionPfx)){[IO.File]::Delete($sessionPfx)}
    if($publicationFailure){throw $publicationFailure}
}
