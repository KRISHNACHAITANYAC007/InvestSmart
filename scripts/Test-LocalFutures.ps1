# Windows PowerShell 5.1; run from a reviewed checkout. No application startup or owner database.
param([Parameter(Mandatory=$true)][string]$ExpectedHead)
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$previousFlag = [Environment]::GetEnvironmentVariable('V3_FUTURES_MYSQL','Process')
Push-Location $root
try {
    $head = (git rev-parse HEAD).Trim()
    if ($LASTEXITCODE -ne 0 -or $head -ne $ExpectedHead) { throw 'Unexpected Git HEAD; do not run on another candidate.' }
    if ((git branch --show-current).Trim() -ne 'work/v3-progress-20261127') { throw 'Unexpected Git branch.' }
    $dirty = @(git status --porcelain --untracked-files=normal | Where-Object { $_ -ne '?? node_modules/' })
    if ($LASTEXITCODE -ne 0 -or $dirty.Count -gt 0) { throw 'Local changes detected. Preserve them; do not reset or clean.' }
    $evidence = Join-Path $root ("target/futures-verification-" + (Get-Date -Format 'yyyyMMdd-HHmmss-fff'))
    New-Item -ItemType Directory -Path $evidence | Out-Null
    Set-Content -Path (Join-Path $evidence 'HEAD.txt') -Value $head
    function Invoke-JavaBatch([string]$Name,[hashtable]$Classes) {
        $started = [DateTime]::UtcNow
        $selector = (($Classes.Keys | ForEach-Object { ($_ -split '\.')[-1] }) -join ',')
        & "$root\mvnw.cmd" "-Dtest=$selector" test
        if ($LASTEXITCODE -ne 0) { throw "$Name failed; stop and send the first causal error." }
        $destination = Join-Path $evidence $Name
        New-Item -ItemType Directory -Path $destination | Out-Null
        foreach ($class in $Classes.Keys) {
            $report = Get-Item (Join-Path $root "target/surefire-reports/TEST-$class.xml")
            if ($report.LastWriteTimeUtc -lt $started.AddSeconds(-2)) { throw "Stale test report: $class" }
            [xml]$xml = Get-Content -LiteralPath $report.FullName -Raw
            $suite = $xml.testsuite
            if ($suite.name -ne $class -or [int]$suite.tests -ne $Classes[$class] -or
                [int]$suite.failures -ne 0 -or [int]$suite.errors -ne 0 -or [int]$suite.skipped -ne 0) {
                throw "Unexpected count or result: $class"
            }
            Copy-Item -LiteralPath $report.FullName -Destination $destination
            Write-Host "$Name : $class PASS ($($suite.tests))"
        }
    }
    [Environment]::SetEnvironmentVariable('V3_FUTURES_MYSQL',$null,'Process')
    Invoke-JavaBatch 'h2-adapter' @{
        'com.example.investsmart.market.LocalFuturesSimulationIntegrationTests'=10
        'com.example.investsmart.market.LocalFuturesSimulationControllerTests'=2
    }
    Push-Location (Join-Path $root 'frontend')
    try {
        & node --test src/api/futuresDepth.test.mjs src/api/futuresPractice.test.mjs src/api/futuresRecovery.test.mjs
        if ($LASTEXITCODE -ne 0) { throw 'Frontend helper regressions failed.' }
        & npm.cmd run build
        if ($LASTEXITCODE -ne 0) { throw 'Frontend build failed.' }
    } finally { Pop-Location }
    Write-Host 'H2 and frontend prerequisites passed. Checking disposable MySQL fixture prerequisites.'
    & docker info --format '{{.ServerVersion}}'
    if ($LASTEXITCODE -ne 0) { throw 'Docker daemon unavailable. No MySQL verification performed.' }
    & docker image inspect mysql:8.4 --format '{{.Id}}'
    if ($LASTEXITCODE -ne 0) { throw 'Local mysql:8.4 image unavailable; no image pull attempted.' }
    [Environment]::SetEnvironmentVariable('V3_FUTURES_MYSQL','true','Process')
    Invoke-JavaBatch 'mysql-schema' @{'com.example.investsmart.settlement.FuturesSchemaMySqlTests'=3}
    Invoke-JavaBatch 'mysql-adapter' @{'com.example.investsmart.market.LocalFuturesSimulationMySqlTests'=10}
    Invoke-JavaBatch 'mysql-core' @{'com.example.investsmart.settlement.FuturesServiceMySqlTests'=1}
    Write-Host "PASS: 12 focused H2/controller checks, frontend helpers/build and 14 disposable MySQL checks."
    Write-Host "Evidence: $evidence"
} finally {
    [Environment]::SetEnvironmentVariable('V3_FUTURES_MYSQL',$previousFlag,'Process')
    Pop-Location
}
