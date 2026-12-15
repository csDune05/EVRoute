<#
.SYNOPSIS
    Migrate external public station image URLs (e.g. evsafe.io) into EVRoute MinIO via API Gateway.
.DESCRIPTION
    Idempotent migration script:
    1. Authenticates as ADMIN against API Gateway (/iam/api/v1/auth/login) or accepts -AccessToken.
    2. Pages through all stations via GET /charging-infrastructure/api/v1/stations.
    3. For every station whose imageUrl is non-empty and does NOT already start with -ManagedBaseUrl:
       - Downloads the external image (validates HTTP 200 and image/* content type).
       - Uploads it to POST /charging-infrastructure/api/v1/admin/stations/{stationId}/image (multipart/form-data).
       - Charging service stores the object in MinIO and updates stations.image_url to the managed Gateway URL.
#>
param(
    [string]$GatewayBaseUrl = "http://localhost:8080",
    [string]$ManagedBaseUrl = "http://localhost:8080/media",
    [string]$AdminEmail = "",
    [string]$AdminPassword = "",
    [string]$AccessToken = "",
    [switch]$DryRun
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

Add-Type -AssemblyName System.Net.Http
[System.Net.ServicePointManager]::SecurityProtocol = [System.Net.ServicePointManager]::SecurityProtocol -bor [System.Net.SecurityProtocolType]::Tls12

$gateway = $GatewayBaseUrl.TrimEnd("/")
$managedPrefix = $ManagedBaseUrl.TrimEnd("/") + "/"

if (-not $AccessToken -and -not $DryRun) {
    if (-not $AdminEmail -or -not $AdminPassword) {
        $dotEnvPath = Join-Path (Split-Path $PSScriptRoot -Parent) ".env"
        if (Test-Path $dotEnvPath) {
            foreach ($line in Get-Content $dotEnvPath) {
                if ($line -match '^\s*IAM_BOOTSTRAP_ADMIN_EMAIL\s*=\s*(.+)$' -and -not $AdminEmail) {
                    $AdminEmail = $Matches[1].Trim().Trim('"').Trim("'")
                }
                if ($line -match '^\s*IAM_BOOTSTRAP_ADMIN_PASSWORD\s*=\s*(.+)$' -and -not $AdminPassword) {
                    $AdminPassword = $Matches[1].Trim().Trim('"').Trim("'")
                }
            }
        }
    }

    if (-not $AdminEmail -or -not $AdminPassword) {
        Write-Error "Provide -AccessToken, or -AdminEmail/-AdminPassword, or set IAM_BOOTSTRAP_ADMIN_EMAIL & IAM_BOOTSTRAP_ADMIN_PASSWORD in root .env."
        exit 1
    }

    Write-Host "Logging in as ADMIN ($AdminEmail) via $gateway/iam/api/v1/auth/login ..." -ForegroundColor Cyan
    $loginBody = @{ email = $AdminEmail; password = $AdminPassword } | ConvertTo-Json
    $loginResp = Invoke-RestMethod -Uri "$gateway/iam/api/v1/auth/login" -Method POST -ContentType "application/json" -Body $loginBody
    $AccessToken = $loginResp.accessToken
}

$candidates = [System.Collections.Generic.List[object]]::new()
$skippedAlreadyManaged = 0
$page = 0

Write-Host "Scanning stations from $gateway/charging-infrastructure/api/v1/stations ..." -ForegroundColor Cyan
while ($true) {
    $resp = Invoke-RestMethod -Uri "$gateway/charging-infrastructure/api/v1/stations?page=$page&size=100" -Method GET -TimeoutSec 15
    foreach ($station in $resp.items) {
        $imageUrlProp = $station.PSObject.Properties["imageUrl"]
        $imageUrl = if ($null -ne $imageUrlProp) { [string]$imageUrlProp.Value } else { "" }
        if ([string]::IsNullOrWhiteSpace($imageUrl)) {
            continue
        }
        if ($imageUrl.StartsWith($managedPrefix, [System.StringComparison]::OrdinalIgnoreCase)) {
            $skippedAlreadyManaged++
            continue
        }
        $candidates.Add($station)
    }

    if ($resp.page.last -or $resp.items.Count -eq 0) {
        break
    }
    $page++
}

Write-Host "Found $($candidates.Count) station(s) with external imageUrl (already managed: $skippedAlreadyManaged)." -ForegroundColor Yellow

if ($DryRun) {
    foreach ($c in $candidates) {
        Write-Host "  [DRY-RUN] $($c.id) | $($c.name) -> $($c.imageUrl)"
    }
    exit 0
}

$httpClient = [System.Net.Http.HttpClient]::new()
$httpClient.Timeout = [TimeSpan]::FromSeconds(25)

$migrated = 0
$failed = 0
$failures = [System.Collections.Generic.List[string]]::new()

try {
    foreach ($station in $candidates) {
        $stationId = $station.id
        $sourceUrl = $station.imageUrl

        try {
            $downloadResp = $httpClient.GetAsync($sourceUrl).GetAwaiter().GetResult()
            if (-not $downloadResp.IsSuccessStatusCode) {
                throw "Download failed with HTTP $([int]$downloadResp.StatusCode)"
            }

            $bytes = $downloadResp.Content.ReadAsByteArrayAsync().GetAwaiter().GetResult()
            $contentType = if ($downloadResp.Content.Headers.ContentType) {
                $downloadResp.Content.Headers.ContentType.MediaType
            } else {
                "image/jpeg"
            }

            if ($contentType -eq "application/octet-stream" -or -not $contentType.StartsWith("image/")) {
                if ($bytes.Length -ge 4 -and $bytes[0] -eq 0x89 -and $bytes[1] -eq 0x50) {
                    $contentType = "image/png"
                } elseif ($bytes.Length -ge 3 -and $bytes[0] -eq 0xFF -and $bytes[1] -eq 0xD8) {
                    $contentType = "image/jpeg"
                } elseif ($bytes.Length -ge 12 -and [System.Text.Encoding]::ASCII.GetString($bytes, 8, 4) -eq "WEBP") {
                    $contentType = "image/webp"
                }
            }

            $ext = switch ($contentType) {
                "image/png"  { "png" }
                "image/webp" { "webp" }
                default      { "jpg" }
            }

            $multipart = [System.Net.Http.MultipartFormDataContent]::new()
            $fileContent = New-Object System.Net.Http.ByteArrayContent -ArgumentList (,$bytes)
            $fileContent.Headers.ContentType = [System.Net.Http.Headers.MediaTypeHeaderValue]::Parse($contentType)
            $multipart.Add($fileContent, "file", "$stationId.$ext")

            $uploadReq = [System.Net.Http.HttpRequestMessage]::new(
                [System.Net.Http.HttpMethod]::Post,
                "$gateway/charging-infrastructure/api/v1/admin/stations/$stationId/image"
            )
            $uploadReq.Headers.Authorization = [System.Net.Http.Headers.AuthenticationHeaderValue]::new("Bearer", $AccessToken)
            $uploadReq.Content = $multipart

            $uploadResp = $httpClient.SendAsync($uploadReq).GetAwaiter().GetResult()
            $respBody = $uploadResp.Content.ReadAsStringAsync().GetAwaiter().GetResult()
            if (-not $uploadResp.IsSuccessStatusCode) {
                throw "Upload failed with HTTP $([int]$uploadResp.StatusCode): $respBody"
            }

            $parsed = $respBody | ConvertFrom-Json
            $migrated++
            Write-Host "  [OK $migrated/$($candidates.Count)] $stationId -> $($parsed.imageUrl)" -ForegroundColor Green
        } catch {
            $failed++
            $msg = "$stationId ($sourceUrl): $($_.Exception.Message)"
            $failures.Add($msg)
            Write-Host "  [FAIL] $msg" -ForegroundColor Red
        }
    }
} finally {
    $httpClient.Dispose()
}

Write-Host ""
Write-Host "Migration Summary: migrated=$migrated, skippedAlreadyManaged=$skippedAlreadyManaged, failed=$failed" -ForegroundColor Cyan
if ($failed -gt 0) {
    Write-Host "Failed items:" -ForegroundColor Red
    foreach ($f in $failures) {
        Write-Host "  - $f" -ForegroundColor Red
    }
    exit 1
}
