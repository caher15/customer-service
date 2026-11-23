$asadmin = "C:\glassfish\glassfish-8.0.4\glassfish8\bin\asadmin.bat"
$war     = "target\sellers-api.war"
$appUrl  = "http://localhost:8080/sellers-api/api/v1/ping"

if (-not (Test-Path $asadmin)) {
    Write-Host "asadmin not found at: $asadmin" -ForegroundColor Red
    exit 1
}

Write-Host "Building..." -ForegroundColor Cyan
.\mvnw.cmd clean package -q
if ($LASTEXITCODE -ne 0) {
    Write-Host "Build failed" -ForegroundColor Red
    exit 1
}

Write-Host "Deploying to GlassFish..." -ForegroundColor Cyan
& $asadmin deploy --force=true $war
if ($LASTEXITCODE -ne 0) {
    Write-Host "Deployment failed (is GlassFish running? -> asadmin start-domain)" -ForegroundColor Red
    exit 1
}

Write-Host "Done: $appUrl" -ForegroundColor Green
