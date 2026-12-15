# Owner-local provider entitlement probe. Does not start InvestSmart or touch a database.
# The token is read securely and is never written to disk, printed, or passed in a command argument.
$ErrorActionPreference = 'Stop'
$secret = Read-Host 'Paste your Upstox read-only Analytics Token (hidden)' -AsSecureString
$ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secret)
try {
    $token = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr)
    if ([string]::IsNullOrWhiteSpace($token)) { throw 'No token supplied.' }
    $headers = @{ Authorization = "Bearer $token"; Accept = 'application/json' }
    $key = [Uri]::EscapeDataString('NSE_EQ|INE009A01021')
    $index = [Uri]::EscapeDataString('NSE_INDEX|Nifty 50')
    $day = [DateTime]::UtcNow.AddDays(-1).ToString('yyyy-MM-dd')
    $checks = [ordered]@{
        EquityQuote = "/v3/market-quote/quotes?instrument_key=$key"
        IndexQuote = "/v3/market-quote/quotes?instrument_key=$index"
        HistoricalCandle = "/v3/historical-candle/$key/days/1/$day/$day"
        InstrumentSearch = '/v2/instruments/search?query=INFY'
        ExchangeStatus = '/v2/market/status/NSE'
        OptionContracts = "/v2/option/contract?instrument_key=$index"
        IpoDiscovery = '/v2/ipos?status=open&page_number=1&records=10'
    }
    foreach ($check in $checks.GetEnumerator()) {
        try {
            $result = Invoke-WebRequest -Uri ("https://api.upstox.com" + $check.Value) -Method Get -Headers $headers -UseBasicParsing -MaximumRedirection 0 -TimeoutSec 20 -ErrorAction Stop
            $body = $result.Content | ConvertFrom-Json
            [pscustomobject]@{ Check=$check.Key; HTTP=[int]$result.StatusCode; ProviderSuccess=($body.status -eq 'success'); DataPresent=($null -ne $body.data); CheckedUtc=[DateTime]::UtcNow.ToString('o') }
        } catch {
            $status = 'NETWORK_OR_PARSE_ERROR'
            if ($null -ne $_.Exception.Response) {
                try { $status = [int]$_.Exception.Response.StatusCode } catch {}
            }
            [pscustomobject]@{ Check=$check.Key; HTTP=$status; ProviderSuccess=$false; DataPresent=$false; CheckedUtc=[DateTime]::UtcNow.ToString('o') }
        }
        if ($status -eq 401 -or $status -eq 429) { break }
        Start-Sleep -Milliseconds 500
    }
} finally {
    Remove-Variable token,headers,body,result -ErrorAction SilentlyContinue
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr)
    $secret.Dispose()
}
