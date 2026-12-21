# Owner-local runtime only. Run in a new Windows PowerShell process.
[CmdletBinding()]
param([switch]$UpdateTokenOnly, [switch]$DiagnoseAccess, [switch]$SameCheckout, [switch]$EnableFuturesCatalog, [switch]$FreshLab)
$ErrorActionPreference = 'Stop'
if ($PSVersionTable.PSVersion.Major -eq 5) { $env:PSModulePath = $PSHOME + '\Modules' }
Set-Location (Split-Path $PSScriptRoot -Parent)
if (git status --porcelain) { throw 'Unexpected worktree changes.' }
# Same-checkout is explicit: preserve ordinary local settings, never activate them.
# Spring config location and Vite mode below are fixed for both launch modes.
$localConfigs = @(Get-ChildItem src -Recurse -File -Filter 'application-local.*')
$frontendConfigs = @(Get-ChildItem frontend -Force -File -Filter '.env*' | Where-Object { $_.Name -notlike '*.example' })
if (!$SameCheckout -and ($localConfigs.Count -gt 0 -or $frontendConfigs.Count -gt 0)) { throw 'Unexpected local configuration; use the explicit same-checkout option only in your trusted IDE checkout.' }
if ($SameCheckout) {
    $resourceDir = (Resolve-Path -LiteralPath '.\src\main\resources').Path
    foreach ($file in $localConfigs) {
        if ($file.DirectoryName -ne $resourceDir -or $file.Name -notin @('application-local.properties','application-local.yml','application-local.yaml') -or ($file.Attributes -band [IO.FileAttributes]::ReparsePoint)) {
            throw 'Unexpected local Spring configuration path.'
        }
    }
    foreach ($file in $frontendConfigs) {
        if ($file.Attributes -band [IO.FileAttributes]::ReparsePoint) { throw 'Linked frontend configuration is unsupported.' }
    }
    Write-Host 'Same-checkout mode: ordinary local settings preserved but not loaded by private runtime.'
}
Get-ChildItem Env: | Where-Object {
    $_.Name -match '^(SPRING_|INVESTSMART_|UPSTOX_|JWT_|DB_|PRIVATE_MARKET_|AI_|SMTP_|VITE_|MYSQL_|SERVER_|MANAGEMENT_|LOGGING_|MAIL_FROM$|PUBLIC_URL$|CORS_ORIGINS$|SECURITY_ENCRYPTION_KEY$|JAVA_TOOL_OPTIONS$|JDK_JAVA_OPTIONS$|_JAVA_OPTIONS$|MAVEN_OPTS$|MAVEN_ARGS$)'
} | ForEach-Object { Remove-Item ("Env:" + $_.Name) }
# The token is a separate DPAPI-protected file, outside the checkout and Docker.
$tokenDir = Join-Path $env:LOCALAPPDATA 'InvestSmart-PrivateMarket'
$tokenFile = Join-Path $tokenDir 'upstox-analytics-token.dpapi'
function Save-UpstoxToken {
    $value = Read-Host 'Enter read-only Upstox Analytics Token (hidden)' -AsSecureString
    $ptr = [IntPtr]::Zero
    $temp = $null
    try {
        $ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($value)
        if ([string]::IsNullOrWhiteSpace([Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr))) {
            throw 'Token missing; saved token unchanged.'
        }
        New-Item -ItemType Directory -Path $tokenDir -Force | Out-Null
        $temp = Join-Path $tokenDir ('token-' + [guid]::NewGuid().ToString('N') + '.tmp')
        $value | ConvertFrom-SecureString | Set-Content -LiteralPath $temp -Encoding ASCII
        if (Test-Path -LiteralPath $tokenFile) {
            # Windows PowerShell 5.1 coerces a plain $null string argument to ''.
            # NullString.Value supplies an actual CLR null (no backup file).
            [IO.File]::Replace($temp, $tokenFile, [System.Management.Automation.Language.NullString]::Value)
        } else {
            [IO.File]::Move($temp, $tokenFile)
        }
        Write-Host 'Read-only token saved locally with Windows DPAPI.'
    } finally {
        if ($temp -and (Test-Path -LiteralPath $temp)) { Remove-Item -LiteralPath $temp -ErrorAction SilentlyContinue }
        if ($ptr -ne [IntPtr]::Zero) { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr) }
        $value.Dispose()
    }
}
if ($UpdateTokenOnly) {
    Save-UpstoxToken
    Write-Host 'Restart the private application to use the replacement token.'
    return
}
if ($env:DOCKER_HOST -or $env:DOCKER_CONTEXT) { throw 'Use the local Docker Desktop context without endpoint overrides.' }
$context = docker context show
if ($LASTEXITCODE -ne 0) { throw 'Docker context unavailable.' }
$endpoint = docker context inspect $context --format '{{.Endpoints.docker.Host}}'
if ($LASTEXITCODE -ne 0 -or $endpoint -notmatch '^npipe:') { throw 'Docker endpoint is not local Windows named pipe.' }
docker info --format '{{.ServerVersion}}'
if ($LASTEXITCODE -ne 0) { throw 'Start Docker Desktop first.' }
function Assert-PortFree([int]$port) {
    if (Get-NetTCPConnection -State Listen -LocalPort $port -ErrorAction SilentlyContinue) {
        throw "Port $port is occupied. Identify and close only the conflicting service yourself."
    }
}
Assert-PortFree 8080
Assert-PortFree 5173
if (!(Test-Path -LiteralPath $tokenFile)) { Save-UpstoxToken }
# Verify the stored DPAPI value is readable before creating runtime resources.
try {
    $probe = ConvertTo-SecureString (Get-Content -LiteralPath $tokenFile -Raw).Trim()
    try { if ($probe.Length -eq 0) { throw 'Empty token.' } }
    finally { $probe.Dispose() }
} catch { throw 'Saved token cannot be read. Run this script with -UpdateTokenOnly.' }

# Verify only affected tests without any Upstox token.
$testSelection = if ($EnableFuturesCatalog) { 'PrivateMarketAccessTests,PrivateFuturesCatalogTests,PrivateFuturesCatalogHttpTests' } else { 'PrivateMarketAccessTests' }
& .\mvnw.cmd "-Dtest=$testSelection" test
if ($LASTEXITCODE -ne 0) { throw 'Private access regression failed; no runtime started.' }

$stateDir = Join-Path $env:LOCALAPPDATA 'InvestSmart-PrivateMarket'
$stateFile = Join-Path $stateDir 'local-runtime.dpapi.json'
$dbName = 'investsmart-private-market-db'
$mailName = 'investsmart-private-market-mail'
$volume = 'investsmart-private-market-data'
$label = 'investsmart.private-market=owner-local-20261215'
$network = 'investsmart-private-market-net'
if ($FreshLab) {
    # Fixed, separate resources: never reset, replace or mount the locked account's volume.
    $stateFile = Join-Path $stateDir 'fresh-lab-20261221.dpapi.json'
    $dbName = 'investsmart-private-market-fresh-20261221-db'
    $mailName = 'investsmart-private-market-fresh-20261221-mail'
    $volume = 'investsmart-private-market-fresh-20261221-data'
    $network = 'investsmart-private-market-fresh-20261221-net'
    Write-Host 'Fresh lab selected: separate persistent database, mail, keys and state; existing account data preserved.'
}
$existing = @(docker ps -a --format '{{.Names}}')
if ($LASTEXITCODE -ne 0) { throw 'Cannot list containers.' }
function New-Key { return ([guid]::NewGuid().ToString('N') + [guid]::NewGuid().ToString('N')) }
function Protect-Key([string]$value) { ConvertTo-SecureString $value -AsPlainText -Force | ConvertFrom-SecureString }
function Read-Key([string]$value) {
    $s = ConvertTo-SecureString $value
    $p = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($s)
    try { return [Runtime.InteropServices.Marshal]::PtrToStringBSTR($p) }
    finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($p); $s.Dispose() }
}
if (!(Test-Path $stateFile)) {
    $volumes = @(docker volume ls --format '{{.Name}}')
    if ($LASTEXITCODE -ne 0) { throw 'Cannot list volumes.' }
    if ($existing -contains $dbName -or $existing -contains $mailName -or $volumes -contains $volume) {
        throw 'Existing private resources without matching local state. Do not overwrite them.'
    }
    New-Item -ItemType Directory -Path $stateDir -Force | Out-Null
    @{
        root = (Protect-Key (New-Key)); database = (Protect-Key (New-Key))
        jwt = (Protect-Key (New-Key)); encryption = (Protect-Key (New-Key))
    } | ConvertTo-Json | Set-Content -Path $stateFile -Encoding UTF8
}
$state = Get-Content $stateFile -Raw | ConvertFrom-Json
$networks = @(docker network ls --format '{{.Name}}')
if ($LASTEXITCODE -ne 0) { throw 'Cannot list Docker networks.' }
if ($networks -notcontains $network) {
    docker network create --driver bridge --label $label $network | Out-Null
    if ($LASTEXITCODE -ne 0) { throw 'Cannot create isolated private network.' }
}
$netLabels = docker network inspect --format '{{json .Labels}}' $network | ConvertFrom-Json
if ($LASTEXITCODE -ne 0 -or $netLabels.'investsmart.private-market' -ne 'owner-local-20261215') { throw 'Unexpected private network.' }
$attached = docker network inspect --format '{{json .Containers}}' $network | ConvertFrom-Json
if ($LASTEXITCODE -ne 0) { throw 'Cannot inspect private network members.' }
foreach ($member in $attached.PSObject.Properties) {
    if ($member.Value.Name -notin @($dbName,$mailName)) { throw 'Unexpected container on private network.' }
}
function Confirm-Container([string]$name, [hashtable]$bindings) {
    $labels = docker inspect --format '{{json .Config.Labels}}' $name | ConvertFrom-Json
    if ($LASTEXITCODE -ne 0 -or $labels.'investsmart.private-market' -ne 'owner-local-20261215') { throw "Unrecognized container $name." }
    $memberships = docker inspect --format '{{json .NetworkSettings.Networks}}' $name | ConvertFrom-Json
    if ($LASTEXITCODE -ne 0 -or @($memberships.PSObject.Properties).Count -ne 1 -or $memberships.PSObject.Properties.Name -notcontains $network) { throw "Unexpected network membership: $name." }
    $ports = docker inspect --format '{{json .HostConfig.PortBindings}}' $name | ConvertFrom-Json
    if (@($ports.PSObject.Properties).Count -ne $bindings.Count) { throw "Unexpected bindings: $name." }
    foreach ($key in $bindings.Keys) {
        $entry = @($ports.$key)
        if ($entry.Count -ne 1 -or $entry[0].HostIp -ne '127.0.0.1' -or $entry[0].HostPort -ne [string]$bindings[$key]) {
            throw "Unsafe binding: $name $key."
        }
    }
}
function Start-KnownContainer([string]$name, [int[]]$ports) {
    $running = docker inspect --format '{{.State.Running}}' $name
    if ($LASTEXITCODE -ne 0) { throw "Cannot inspect $name." }
    if ($running -ne 'true') {
        foreach ($port in $ports) { Assert-PortFree $port }
        docker start $name | Out-Null
        if ($LASTEXITCODE -ne 0) { throw "Cannot start $name." }
    }
}
$env:PRIVATE_MARKET_DB_USERNAME = 'investsmart_private'
$env:PRIVATE_MARKET_DB_PASSWORD = Read-Key $state.database
$env:PRIVATE_MARKET_OWNER_EMAIL = 'owner@investsmart.invalid'
$env:JWT_SECRET = Read-Key $state.jwt
$env:INVESTSMART_SECURITY_ENCRYPTION_KEY = Read-Key $state.encryption
try {
    if ($existing -contains $dbName) {
        Confirm-Container $dbName @{ '3306/tcp' = '13309' }
        $mounts = @(docker inspect --format '{{json .Mounts}}' $dbName | ConvertFrom-Json)
        $mount = @($mounts | Where-Object { $_.Destination -eq '/var/lib/mysql' })
        if ($LASTEXITCODE -ne 0 -or $mount.Count -ne 1 -or $mount[0].Name -ne $volume) { throw 'Unexpected database volume.' }
        Start-KnownContainer $dbName @(13309)
    } else {
        Assert-PortFree 13309
        $env:MYSQL_DATABASE = 'investsmart_private_market'
        $env:MYSQL_USER = $env:PRIVATE_MARKET_DB_USERNAME
        $env:MYSQL_PASSWORD = $env:PRIVATE_MARKET_DB_PASSWORD
        $env:MYSQL_ROOT_PASSWORD = Read-Key $state.root
        try {
            docker run -d --name $dbName --label $label --network $network -p '127.0.0.1:13309:3306' --mount "type=volume,source=$volume,target=/var/lib/mysql" -e MYSQL_DATABASE -e MYSQL_USER -e MYSQL_PASSWORD -e MYSQL_ROOT_PASSWORD --health-cmd 'mysqladmin ping -h 127.0.0.1 --silent' --health-interval 5s --health-timeout 3s --health-retries 40 mysql:8.4 | Out-Null
            if ($LASTEXITCODE -ne 0) { throw 'Database creation failed.' }
        } finally {
            foreach ($name in @('MYSQL_DATABASE','MYSQL_USER','MYSQL_PASSWORD','MYSQL_ROOT_PASSWORD')) { Remove-Item "Env:$name" -ErrorAction SilentlyContinue }
        }
        Confirm-Container $dbName @{ '3306/tcp' = '13309' }
    }
    $ready = $false
    for ($i=0; $i -lt 60; $i++) {
        $health = docker inspect --format '{{.State.Health.Status}}' $dbName
        if ($LASTEXITCODE -ne 0) { throw 'Health inspection failed.' }
        if ($health -eq 'healthy') { $ready = $true; break }
        if ($health -eq 'unhealthy') { throw 'Private database unhealthy.' }
        Start-Sleep -Seconds 2
    }
    if (!$ready) { throw 'Database not ready.' }
    $env:MYSQL_PWD = $env:PRIVATE_MARKET_DB_PASSWORD
    try {
        docker exec --env MYSQL_PWD $dbName mysql --user=investsmart_private --database=investsmart_private_market --execute 'SELECT 1 AS private_database_ready'
        if ($LASTEXITCODE -ne 0) { throw 'Dedicated database account could not connect.' }
    } finally { Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue }

    if ($existing -contains $mailName) {
        Confirm-Container $mailName @{ '1025/tcp' = '1026'; '8025/tcp' = '8026' }
        Start-KnownContainer $mailName @(1026,8026)
    } else {
        Assert-PortFree 1026
        Assert-PortFree 8026
        docker run -d --name $mailName --label $label --network $network -p '127.0.0.1:1026:1025' -p '127.0.0.1:8026:8025' axllent/mailpit:latest | Out-Null
        if ($LASTEXITCODE -ne 0) { throw 'Mail capture startup failed.' }
        Confirm-Container $mailName @{ '1025/tcp' = '1026'; '8025/tcp' = '8026' }
    }
    $saved = @{}
    foreach ($name in @('PRIVATE_MARKET_DB_USERNAME','PRIVATE_MARKET_DB_PASSWORD','PRIVATE_MARKET_OWNER_EMAIL','JWT_SECRET','INVESTSMART_SECURITY_ENCRYPTION_KEY')) {
        $saved[$name] = [Environment]::GetEnvironmentVariable($name,'Process')
        Remove-Item "Env:$name" -ErrorAction SilentlyContinue
    }
    try {
        $cmd = '$ErrorActionPreference = "Stop"; $env:VITE_API_URL = "http://localhost:8080"; $env:VITE_EQUITY_DEPTH_ENABLED = "false"; $env:VITE_PRIVATE_FUTURES_CATALOG_ENABLED = "false"; npm.cmd ci --no-audit --no-fund; if ($LASTEXITCODE -ne 0) { throw "npm ci failed" }; npm.cmd run dev -- --mode private-market --host 127.0.0.1 --port 5173 --strictPort'
        if ($EnableFuturesCatalog) { $cmd = $cmd.Replace('VITE_PRIVATE_FUTURES_CATALOG_ENABLED = "false"', 'VITE_PRIVATE_FUTURES_CATALOG_ENABLED = "true"') }
        $encoded = [Convert]::ToBase64String([Text.Encoding]::Unicode.GetBytes($cmd))
        Start-Process powershell.exe -WindowStyle Hidden -WorkingDirectory (Join-Path (Get-Location) 'frontend') -ArgumentList '-NoProfile','-NoExit','-EncodedCommand',$encoded
    } finally {
        foreach ($name in $saved.Keys) { [Environment]::SetEnvironmentVariable($name,$saved[$name],'Process') }
        $saved.Clear()
    }
    Write-Host 'Private site: http://localhost:5173'
    Write-Host 'Private mailbox: http://localhost:8026'
    Write-Host 'Register owner@investsmart.invalid and verify using local mailbox and normal desktop passkey.'
    Write-Host 'No public access, tunnel, real orders or existing account database.'
    try {
        $secret = ConvertTo-SecureString (Get-Content -LiteralPath $tokenFile -Raw).Trim()
    } catch { throw 'Saved token cannot be read. Run this script with -UpdateTokenOnly.' }
    Write-Host 'Using the saved owner-local read-only token.'
    $ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secret)
    try {
        $env:UPSTOX_API_TOKEN = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr)
        if ([string]::IsNullOrWhiteSpace($env:UPSTOX_API_TOKEN)) { throw 'Token missing.' }
        # Only the checked-in classpath application properties and the exclusive profile.
        # Spring Boot resolves the private-market variant of this explicit location.
        $arguments = '--spring.config.location=classpath:/application.properties --investsmart.private-market.futures-catalog-enabled=false'
        if ($EnableFuturesCatalog) {
            $arguments = $arguments.Replace('futures-catalog-enabled=false','futures-catalog-enabled=true')
        }
        if ($DiagnoseAccess) {
            $arguments += ' --logging.level.com.example.investsmart.security.PrivateMarketAccess=DEBUG'
        }
        & .\mvnw.cmd '-Dspring-boot.run.profiles=private-market' "-Dspring-boot.run.arguments=$arguments" spring-boot:run
        if ($LASTEXITCODE -ne 0) { throw 'Private backend failed. Inspect sanitized error.' }
    } finally {
        Remove-Item Env:UPSTOX_API_TOKEN -ErrorAction SilentlyContinue
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr)
        $secret.Dispose()
    }
} finally {
    foreach ($name in @('PRIVATE_MARKET_DB_USERNAME','PRIVATE_MARKET_DB_PASSWORD','PRIVATE_MARKET_OWNER_EMAIL','JWT_SECRET','INVESTSMART_SECURITY_ENCRYPTION_KEY','MYSQL_PWD')) {
        Remove-Item "Env:$name" -ErrorAction SilentlyContinue
    }
}
