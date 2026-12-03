$ErrorActionPreference = "Stop"

function New-RandomBase64([int]$Length) {
    $bytes = New-Object byte[] $Length
    $generator = [Security.Cryptography.RandomNumberGenerator]::Create()
    try {
        $generator.GetBytes($bytes)
        return [Convert]::ToBase64String($bytes)
    }
    finally {
        $generator.Dispose()
    }
}

if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
    throw "Docker no esta instalado o no esta disponible en PATH. Instala e inicia Docker Desktop."
}

$secretsFile = Join-Path $PSScriptRoot ".local-dev-secrets.json"
if (-not (Test-Path $secretsFile)) {
    $localSecrets = [ordered]@{
        aesKey = New-RandomBase64 32
        adminPassword = New-RandomBase64 24
        databasePassword = New-RandomBase64 24
    }
    [System.IO.File]::WriteAllText($secretsFile, ($localSecrets | ConvertTo-Json))
}
$localSecrets = Get-Content $secretsFile -Raw | ConvertFrom-Json
$env:APP_CRYPTO_AES_KEY = $localSecrets.aesKey
$env:APP_ADMIN_PASSWORD = $localSecrets.adminPassword
$env:LOCAL_POSTGRES_PASSWORD = $localSecrets.databasePassword

$composeFile = Join-Path $PSScriptRoot "docker-compose.dev.yml"
docker compose -f $composeFile up -d
if ($LASTEXITCODE -ne 0) {
    throw "No se pudo iniciar la base PostgreSQL local."
}

$attempt = 0
do {
    docker compose -f $composeFile exec -T postgres pg_isready -U mflogistica_dev -d mflogistica_dev *> $null
    if ($LASTEXITCODE -eq 0) {
        break
    }

    Start-Sleep -Seconds 2
    $attempt++
} while ($attempt -lt 30)

if ($LASTEXITCODE -ne 0) {
    throw "PostgreSQL local no estuvo disponible despues de 60 segundos."
}

$env:SPRING_DATASOURCE_URL = "jdbc:postgresql://localhost:5433/mflogistica_dev"
$env:SPRING_DATASOURCE_USERNAME = "mflogistica_dev"
$env:SPRING_DATASOURCE_PASSWORD = $env:LOCAL_POSTGRES_PASSWORD
$env:APP_ADMIN_USERNAME = "mfadmin"
$env:APP_ADMIN_FULL_NAME = "Administrador local"
$env:APP_LOCAL_DATA_RESET_ENABLED = "false"

Write-Host "Usuario local: mfadmin"
Write-Host "La contrasena local esta guardada en .local-dev-secrets.json."

Push-Location $PSScriptRoot
try {
    mvn spring-boot:run "-Dspring-boot.run.profiles=local"
    exit $LASTEXITCODE
}
finally {
    Pop-Location
}
