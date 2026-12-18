[CmdletBinding()]
param()

$ErrorActionPreference = 'Stop'

$root = Split-Path -Parent $PSScriptRoot
$stage = 'investsmart-original-stage-db'

function Assert-Guard {
    param([bool]$Condition,[string]$Message)

    if (-not $Condition) {
        throw "BLOCKED: $Message"
    }

    Write-Host "PASS: $Message" -ForegroundColor Green
}

Push-Location $root

try {
    $branch = git branch --show-current

    Assert-Guard ($branch -ceq 'work/sec03-isolated-acceptance') `
        'Isolated acceptance branch'

    $running = docker inspect --format '{{.State.Running}}' $stage

    Assert-Guard ($LASTEXITCODE -eq 0 -and $running -ceq 'true') `
        'Actual staging container running'

    $binding = @(docker port $stage '3306/tcp')

    Assert-Guard ($LASTEXITCODE -eq 0 -and
        $binding.Count -eq 1 -and
        $binding[0] -ceq '127.0.0.1:13313') `
        'Actual staging loopback binding'

    $mountText = docker inspect --format '{{json .Mounts}}' $stage

    if ($LASTEXITCODE -ne 0) {
        throw 'Cannot inspect staging volume'
    }

    $mounts = @($mountText | ConvertFrom-Json)

    $data = @($mounts | Where-Object {
        $_.Destination -eq '/var/lib/mysql'
    })

    Assert-Guard ($data.Count -eq 1 -and
        $data[0].Type -ceq 'volume' -and
        $data[0].Name -ceq 'investsmart-original-stage-data') `
        'Correct isolated staging volume'

    $jar = Join-Path $root 'target\InvestSmart-0.0.1-SNAPSHOT.jar'

    Assert-Guard (Test-Path -LiteralPath $jar -PathType Leaf) `
        'Backend artifact available'

    Assert-Guard (Test-Path -LiteralPath '.\frontend\dist\index.html' -PathType Leaf) `
        'Frontend artifact available'

    $expectedHashes = @{
        'scripts\sec03-proxy-channel.cjs' = '429AB59F08CBDF8D68FCFBC76B982A3C0BCABE386F11437C5FEE0022791C124B'
        'scripts\sec03-https-proxy.cjs' = 'E230A88CEFBB2CCFD7A12230C0E8D001501F8291AB3158E8C1CB6C62BEA880FD'
        'target\InvestSmart-0.0.1-SNAPSHOT.jar' = '4668F0DB67C7A49E0094B339978966DA9FE2B7175115F9BC43C49833948E2391'
        'frontend\dist\index.html' = '755610D4333706439244DB423E03DD6E28A7BE4843FCDA6597677AE4144BAE51'
        'src\main\resources\application-sec03-acceptance.properties' = '2DBE5F637892835C1B4206998B46925E4B98523809E0AF5D921AB1BD93B1E39A'
        'src\main\java\com\example\investsmart\security\AcceptanceBoundary.java' = 'BCFA5E43C81FB303D66213EDB2F0CB93F8DAAF03CEE1B3D0249C354F7289A1EC'
    }

    foreach ($file in $expectedHashes.Keys) {
        $actual = (Get-FileHash -LiteralPath $file -Algorithm SHA256).Hash
        Assert-Guard ($actual -ceq $expectedHashes[$file]) "Integrity: $file"
    }

    $manifestPath = '.\scripts\sec03-frontend-integrity.json'

    $manifestHash = (Get-FileHash `
        -LiteralPath $manifestPath `
        -Algorithm SHA256).Hash

    Assert-Guard ($manifestHash -ceq '2B0787476D551C1DEBA7BC8A846D3451DD7C548CFC24157F6BD73A600C3F623E') `
        'Frontend manifest integrity'

    $manifest = Get-Content -LiteralPath $manifestPath -Raw | ConvertFrom-Json

    $dist = (Resolve-Path '.\frontend\dist').Path

    $actualFiles = @(Get-ChildItem -LiteralPath $dist -Recurse -File)

    Assert-Guard ($manifest.Count -eq 20 -and
        $actualFiles.Count -eq 20) `
        'Frontend artifact count'

    $seen = @{}

    foreach ($entry in $manifest) {
        $file = [IO.Path]::GetFullPath(
            (Join-Path $dist $entry.Path)
        )

        Assert-Guard ($file.StartsWith(
            ($dist + '\'),
            [StringComparison]::OrdinalIgnoreCase
        )) 'Frontend artifact path containment'

        if ($seen.ContainsKey($file)) {
            throw 'Duplicate frontend manifest entry'
        }

        $seen[$file] = $true

        $actualHash = (Get-FileHash `
            -LiteralPath $file `
            -Algorithm SHA256).Hash

        Assert-Guard ($actualHash -ceq $entry.SHA256) `
            "Frontend integrity: $($entry.Path)"
    }

    foreach ($port in @(18447,18448)) {
        $listeners = @(Get-NetTCPConnection `
            -LocalPort $port -State Listen `
            -ErrorAction SilentlyContinue)

        Assert-Guard ($listeners.Count -eq 0) `
            "Acceptance port $port available"
    }

    Write-Host 'PASS: Preliminary launcher guards completed.'
    Write-Host 'STOP: Application startup is not implemented.'
}
finally {
    Pop-Location
}
