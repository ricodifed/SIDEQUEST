# Esegue i test E2E su uno stack Docker separato (progetto "sidequest-e2e", porta 8082) con un
# database nuovo, che viene cancellato alla fine: i dati di test non finiscono nel database della demo.
# Uso (dalla cartella del progetto): powershell -ExecutionPolicy Bypass -File e2e\run-isolated.ps1
$compose = Join-Path $PSScriptRoot '..\docker-compose.yml'
$env:FRONTEND_PORT = '8082'

docker compose -f $compose -p sidequest-e2e up -d --build --wait frontend
if ($LASTEXITCODE -ne 0) { Write-Host 'Avvio dello stack di test fallito'; exit $LASTEXITCODE }

docker compose -f $compose -p sidequest-e2e --profile e2e run --rm e2e
$code = $LASTEXITCODE

docker compose -f $compose -p sidequest-e2e --profile e2e down -v
exit $code
