# Offline only. Construct operator arguments from a fixed allowlist, never from a linked project.
[CmdletBinding()]
param(
    [Parameter(Mandatory)][string]$ProjectRef,
    [Parameter(Mandatory)][string]$ProjectUrl,
    [string]$SessionHost = '',
    [string]$DatabaseRole = 'postgres'
)
$ErrorActionPreference = 'Stop'
$allowed = 'cgsjvybwtfngxdjgzaij'
$denied = 'oxyatnulauoqmrflinjk'
if ($ProjectRef -ceq $denied -or $ProjectRef -cne $allowed -or
    $ProjectUrl -cne "https://$allowed.supabase.co") {
    throw 'Target refused: expected the exact calma-test ref and HTTPS origin.'
}
if ($DatabaseRole -cnotmatch '\A[a-z_][a-z0-9_]{0,62}\z' -or $DatabaseRole.Contains($denied)) {
    throw 'Invalid database role.'
}
$server = "db.$allowed.supabase.co"
$user = $DatabaseRole
if ($SessionHost) {
    # Only the shared session pooler for Ireland, as displayed in Connect.
    if ($SessionHost -cnotmatch '\Aaws-[0-9]+-eu-west-1\.pooler\.supabase\.com\z') {
        throw 'Invalid session pooler host. Verify the region in Connect.'
    }
    $server = $SessionHost
    $user = "$DatabaseRole.$allowed"
}

$root = (Resolve-Path (Join-Path $PSScriptRoot '../../..')).Path
$expected = @(
    '20261227000100_calma_schema.sql'
    '20261227000200_calma_authorization.sql'
    '20261227000300_calma_integrity.sql'
    '20261227000400_calma_membership_consent.sql'
    '20261227000500_calma_period_security.sql',
    '20261227000600_calma_identity_gateway.sql',
    '20261227000700_calma_verified_claims.sql'
)
$migrations = Join-Path $root 'supabase/migrations'
$actual = @(Get-ChildItem -LiteralPath $migrations -File -Force |
    Where-Object { $_.Extension -eq '.sql' } | Sort-Object Name)
if (($actual.Name -join '|') -cne ($expected -join '|') -or
    @($actual | Where-Object { $_.Attributes -band [IO.FileAttributes]::ReparsePoint }).Count) {
    throw 'Unexpected migration files. Review before continuing.'
}
# This script never starts psql, the Supabase CLI, or an HTTP client.
[pscustomobject]@{
    Name = 'calma-test'
    Ref = $allowed
    Origin = "https://$allowed.supabase.co"
    Issuer = "https://$allowed.supabase.co/auth/v1"
    Root = $root
    Migrations = $expected
    Catalog = (Join-Path $PSScriptRoot 'catalog.sql')
    PsqlArgs = @('-X','-W','-v','ON_ERROR_STOP=1','-h',$server,'-p','5432','-U',$user,'-d','postgres')
    HistoryArgs = @('migration','list',"--remote=$allowed",'--workdir',$root)
    PreviewArgs = @('db','push',"--remote=$allowed",'--workdir',$root,'--dry-run','--skip-vault')
    MigrationArgs = @('db','push',"--remote=$allowed",'--workdir',$root,'--skip-vault')
}
