param(
    [Parameter(Mandatory = $true)]
    [ValidateSet('charging', 'routing')]
    [string]$Service,
    [Parameter(Mandatory = $true)]
    [string]$ReferenceDatabase,
    [Parameter(Mandatory = $true)]
    [string]$TargetDatabase,
    [string]$HostName = 'localhost',
    [int]$Port = 5432,
    [string]$Username = 'postgres',
    [string]$PgBin = 'C:\Program Files\PostgreSQL\18\bin'
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
if ($ReferenceDatabase -eq $TargetDatabase) {
    throw 'Reference and target databases must be different.'
}
# Credentials come from PGPASSWORD/pgpass, never from command arguments or printed config.
$schema = if ($Service -eq 'charging') { 'public' } else { 'routing' }
$pgDump = Join-Path $PgBin 'pg_dump.exe'
$definitions = @{}
foreach ($database in @($ReferenceDatabase, $TargetDatabase)) {
    $dump = & $pgDump -w -h $HostName -p $Port -U $Username -d $database `
        --schema-only --no-owner --no-privileges "--schema=$schema" `
        --exclude-table=public.spatial_ref_sys --exclude-table=public.flyway_schema_history
    if ($LASTEXITCODE -ne 0) { throw "Schema inspection failed for $database" }

    $definitions[$database] = @($dump | Where-Object {
        $_ -notmatch '^\s*(--|\\|SET |SELECT pg_catalog\.set_config|COMMENT ON SCHEMA public)' `
            -and $_.Trim().Length -gt 0
    } | ForEach-Object {
        $definition = $_.Trim()
        # PostgreSQL deparses the equivalent varchar-array -> text-array coercion in
        # two ways after dump/restore. Normalize only this known, simple status check.
        if ($definition -match '^CONSTRAINT (chk_outbox_events_status|ck_station_read_model_status|ck_station_read_model_availability_state) CHECK ') {
            $definition = $definition.Replace('::character varying', '').Replace('::text[]', '').Replace('::text', '')
            $definition = $definition -replace '[()\s]', ''
        }
        $definition
    })
}

if (($definitions[$ReferenceDatabase] -join "`n") -cne ($definitions[$TargetDatabase] -join "`n")) {
    Compare-Object $definitions[$ReferenceDatabase] $definitions[$TargetDatabase] | Format-List
    throw 'Schema definitions differ. Investigate before recording a baseline; do not auto-repair.'
}
Write-Output "Schema comparison PASSED for $Service (see runbook for narrowly normalized dump metadata)."
