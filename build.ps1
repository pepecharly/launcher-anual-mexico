# Compila el APK dentro de Docker. Uso: .\build.ps1
# Nota: Docker escribe su avance en stderr; por eso NO se usa ErrorActionPreference=Stop
# (en PowerShell 5.1 lo convertiria en error). Se revisa $LASTEXITCODE en su lugar.
$ErrorActionPreference = "Continue"
Set-Location $PSScriptRoot
docker build -t launcher-anual-builder docker
if ($LASTEXITCODE -ne 0) { Write-Host "No se pudo crear la imagen de Docker"; exit 1 }
# Volumenes: cache de Gradle (descargas) y llave de firma de prueba (para poder actualizar la app).
docker run --rm -v "${PWD}:/proyecto" -v launcher-anual-gradle:/root/.gradle -v launcher-anual-android:/root/.android launcher-anual-builder
if ($LASTEXITCODE -ne 0) { Write-Host "La compilacion fallo"; exit 1 }
