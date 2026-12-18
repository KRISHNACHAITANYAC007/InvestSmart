[CmdletBinding()]
param([switch]$Run,[switch]$ManagedSession)

$ErrorActionPreference = 'Stop'
if($PSVersionTable.PSVersion.Major -eq 5){$env:PSModulePath=$PSHOME+'\Modules'}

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

    Assert-Guard ($branch -cin @('work/sec03-isolated-acceptance','work/v3-progress-20261127')) `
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
        'scripts\Sec03RuntimeHead.ps1' = 'E74115E21F65A0CF2CBA1DB051F00A8B4F6C207F0DA6AD201AFFD45BC9C50305'
        'scripts\SecurityAcceptanceCheckpoint.java' = 'FC5E0979505EE9F1E61EC2F296DB2D2E44C86E9E8740F5DD4284F625A0858990'
        'scripts\SecurityAcceptanceCheckpointStore.java' = '2731461CABC089A51FA21F6EAB861C944E04BCF77BB9D40EF68EE6487483934C'
        'scripts\SecurityAcceptanceMigrationReview.java' = '09A2F8BED98D58E3676F746F0CA2B981128AE50A9B8EB36AA02F0CF8CF5C78C9'
        'scripts\SecurityAcceptanceLiveReview.java' = 'F2F464262A966988377235723BB6D704760E777ECC720039218037D53699CD55'
        'scripts\sec03-auth-table-policy.candidate.json' = '4A44468DC5B7EF51C7E21E79AE57B46412279E6FA1C0EAD9CD539E604E71A036'
        'scripts\Test-Sec03RuntimeCustody.ps1' = 'D88014255EAA442AA2E28AA9034302ECADB62BB39A8097FACB592EDCB5CDF24B'
        'scripts\SecurityAcceptanceBaseline.java' = '21DADF0647C90EBDD05704224287D79AC6AF2C685D02BE33FCCC2B5F468FE726'
        'scripts\SecurityAcceptanceAccount.java' = 'B5CCAE3AEDC1A67F5C65FCA9FA1F0221805F5C1CD36F7F2B8FB3652EF61CCD48'
        'scripts\SecurityAcceptanceDeltaTest.java' = '699CDB66AA45D2B161396A14195522999BD5B943DAFE20659B2795BE5DCC49FB'
        'scripts\SecurityAcceptanceDelta.java' = 'BE9914CCD1F1888E82A456BC5F81D2297064E5B736E05E9D743E0F5E0A8384C5'
        'scripts\SecurityAcceptanceRuntime.java' = '53A2484FD210FF11011E98288BEC0AECB15B7027312F211F3D771C6EC2234E8E'
        'scripts\Invoke-Sec03GuardedRuntime.ps1' = '31069DC1AA1D496ABA1BC4B6633F4527731BB19C1123B6BE59D6DEF8A3E4A226'
        'scripts\sec03-proxy-channel.cjs' = '429AB59F08CBDF8D68FCFBC76B982A3C0BCABE386F11437C5FEE0022791C124B'
        'scripts\sec03-https-proxy.cjs' = 'DB7B68C8E0212A208D2AA8433B2EE631CA4B3978E43DF10530A7CEC5B8E27FF4'
        'target\InvestSmart-0.0.1-SNAPSHOT.jar' = '03767EC4FD4FEA00ADDF385EEC1EF3C8F26AD296CA8D97A788472978D6DF9966'
        'frontend\dist\index.html' = '755610D4333706439244DB423E03DD6E28A7BE4843FCDA6597677AE4144BAE51'
        'src\main\resources\application-sec03-acceptance.properties' = '2DBE5F637892835C1B4206998B46925E4B98523809E0AF5D921AB1BD93B1E39A'
        'src\main\java\com\example\investsmart\security\AcceptanceBoundary.java' = '6E24FE42E2DF6A020205982329F11FE339D3D8916737914BDFF490C294261E31'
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

    & (Join-Path $PSScriptRoot 'Invoke-Sec03GuardedRuntime.ps1') -Run:$Run -ManagedSession:$ManagedSession
}
finally {
    Pop-Location
}
