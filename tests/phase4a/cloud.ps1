# Requires a dedicated operator console and disposable synthetic test identities.
$ErrorActionPreference='Stop'
$root=(Resolve-Path "$PSScriptRoot\..\..").Path
$ref='cgsjvybwtfngxdjgzaij'
$plan=& "$root\tests\phase4a2\cloud\target.ps1" -ProjectRef $ref -ProjectUrl "https://$ref.supabase.co" -SessionHost 'aws-1-eu-west-1.pooler.supabase.com'
if ($plan.Ref -cne $ref -or $plan.Migrations.Count -ne 7 -or (git -C $root branch --show-current) -cne 'feat/backend-security') {throw 'Target refused'}
function Read-CalmaLocal([string]$prompt) {
  $value=Read-Host $prompt -AsSecureString
  try {return [Net.NetworkCredential]::new('',$value).Password} finally {$value.Dispose()}
}
# Use a fresh child process, never dot-source this file.
Get-ChildItem Env: | Where-Object Name -Match '^(PG|SUPABASE_|CALMA_TEST_|NODE_OPTIONS|NODE_TLS_REJECT_UNAUTHORIZED|NODE_EXTRA_CA_CERTS)' | ForEach-Object {Remove-Item -LiteralPath ("Env:"+$_.Name)}
Write-Host "Fantastice Five / calma-test / $ref / synthetic Auth + committed case tests"
try {
  $env:CALMA_TEST_REF=$ref
  $env:PGPASSWORD=Read-CalmaLocal 'Password database test'
  $env:CALMA_TEST_PUBLIC=Read-CalmaLocal 'Publishable key test'
  $env:CALMA_TEST_OPERATOR=Read-CalmaLocal 'Secret key test (operator only)'
  if ($args.Count -eq 1 -and $args[0] -ceq '--hosted') {
    & node "$PSScriptRoot\cloud.mjs" --hosted
  } elseif (!$args.Count) {
    & node "$PSScriptRoot\cloud.mjs"
  } else {throw 'Unknown mode'}
  if($LASTEXITCODE){throw 'Test failed'}
} finally {
  Remove-Item Env:PGPASSWORD,Env:CALMA_TEST_PUBLIC,Env:CALMA_TEST_OPERATOR,Env:CALMA_TEST_REF -ErrorAction SilentlyContinue
}
