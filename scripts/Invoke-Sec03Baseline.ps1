[CmdletBinding()]
param([switch]$PreflightOnly)
$ErrorActionPreference='Stop'
$root=Split-Path -Parent $PSScriptRoot
Set-Location -LiteralPath $root
if ($root -cne 'C:\Users\ckris\.codex\worktrees\sec03-acceptance\InvestSmart' -or (git branch --show-current) -cne 'work/sec03-isolated-acceptance') { throw 'Wrong acceptance checkout' }
if ((docker port investsmart-original-stage-db '3306/tcp') -cne '127.0.0.1:13313') { throw 'Wrong stage binding' }
$mounts=docker inspect --format '{{json .Mounts}}' investsmart-original-stage-db | ConvertFrom-Json
$data=@($mounts | Where-Object Destination -eq '/var/lib/mysql')
if($data.Count -ne 1 -or $data[0].Name -cne 'investsmart-original-stage-data' -or $data[0].Type -cne 'volume'){throw 'Wrong stage volume'}
$evidence=Join-Path $env:LOCALAPPDATA 'InvestSmart-Security\Acceptance-Evidence'
New-Item -ItemType Directory -Path $evidence -Force | Out-Null
if((Get-Item -LiteralPath $evidence).Attributes -band [IO.FileAttributes]::ReparsePoint){throw 'Linked evidence directory'}
$acl=New-Object Security.AccessControl.DirectorySecurity
$acl.SetAccessRuleProtection($true,$false)
$sid=[Security.Principal.WindowsIdentity]::GetCurrent().User
$acl.SetOwner($sid)
$rule=New-Object Security.AccessControl.FileSystemAccessRule($sid,'FullControl','ContainerInherit,ObjectInherit','None','Allow')
$acl.AddAccessRule($rule)
# Use .NET Framework directly: this Windows PowerShell 5.1 host cannot
# autoload Microsoft.PowerShell.Security (Set-Acl/Get-Acl).
$directory=New-Object IO.DirectoryInfo($evidence)
$directory.SetAccessControl($acl)
$actual=$directory.GetAccessControl()
$rules=@($actual.GetAccessRules($true,$true,[Security.Principal.SecurityIdentifier]))
if(!$actual.AreAccessRulesProtected -or $actual.GetOwner([Security.Principal.SecurityIdentifier]).Value -cne $sid.Value -or
   $rules.Count -ne 1 -or $rules[0].IdentityReference.Value -cne $sid.Value -or
   $rules[0].AccessControlType -ne [Security.AccessControl.AccessControlType]::Allow -or
   $rules[0].FileSystemRights -ne [Security.AccessControl.FileSystemRights]::FullControl){throw 'Evidence ACL verification failed'}
Write-Host 'PASS: evidence directory owner-only ACL independently verified.'
$baseline=Join-Path $evidence ('baseline-'+[guid]::NewGuid().ToString('N')+'.properties')
$classes=Join-Path $root 'target\acceptance-tools'
New-Item -ItemType Directory -Path $classes -Force | Out-Null
java -m jdk.compiler/com.sun.tools.javac.Main -d $classes scripts\SecurityAcceptanceBaseline.java
if($LASTEXITCODE -ne 0){throw 'Baseline compilation failed'}
java -cp $classes SecurityAcceptanceBaseline --self-test
if($LASTEXITCODE -ne 0){throw 'Baseline self-test failed'}
$jdbc=Join-Path $env:USERPROFILE '.m2\repository\com\mysql\mysql-connector-j\9.7.0\mysql-connector-j-9.7.0.jar'
if(!(Test-Path -LiteralPath $jdbc -PathType Leaf)){throw 'Verified JDBC dependency missing'}
if($PreflightOnly){Write-Host 'PASS: baseline preflight complete; no credentials requested or database connection made.';return}
Write-Host 'Read-only staging baseline only. No application startup or database writes.'
java -cp "$classes;$jdbc" SecurityAcceptanceBaseline capture $baseline
if($LASTEXITCODE -ne 0){throw 'Baseline capture blocked'}
Write-Host 'PASS: baseline captured in restricted local evidence directory. Application remains stopped.'
