# Instalador del Monitor de Launcher Anual México (Windows).
# Uso: doble clic en "instalar-monitor.bat" (en la carpeta principal del proyecto).
# Qué hace:
#   1. Revisa que haya Python 3. Si no hay, pregunta antes de instalarlo con winget.
#   2. Crea el acceso directo "Monitor Launcher Anual" en el Escritorio.
#   3. Avisa si falta Docker (solo se necesita para compilar el APK).
# No cambia nada más de la PC. Úselo bajo su propia responsabilidad (ver LICENCIA.md).
$ErrorActionPreference = "Continue"
$raiz = Resolve-Path (Join-Path $PSScriptRoot "..\..")
Write-Host ""
Write-Host "=== Monitor de Launcher Anual México ===" -ForegroundColor Cyan
Write-Host "Carpeta del proyecto: $raiz"
Write-Host ""

# 1. Python
$python = $null
foreach ($c in @("python", "py")) {
    $cmd = Get-Command $c -ErrorAction SilentlyContinue
    if ($cmd) {
        $v = & $c --version 2>&1
        if ("$v" -match "Python 3\.(\d+)" -and [int]$Matches[1] -ge 8) { $python = $c; break }
    }
}
if ($python) {
    Write-Host "[OK] Python encontrado: $(& $python --version 2>&1)" -ForegroundColor Green
} else {
    Write-Host "[FALTA] No se encontró Python 3.8 o más nuevo." -ForegroundColor Yellow
    $r = Read-Host "¿Instalar Python 3.12 con winget (unos 30 MB, de python.org)? (s/n)"
    if ($r -match "^[sS]") {
        winget install --id Python.Python.3.12 -e --accept-source-agreements --accept-package-agreements
        Write-Host "Cierre esta ventana y vuelva a ejecutar el instalador para terminar." -ForegroundColor Yellow
        Read-Host "Enter para salir"; exit 0
    } else {
        Write-Host "Puede instalarlo a mano desde https://www.python.org/downloads/ (marque 'Add python.exe to PATH')."
        Read-Host "Enter para salir"; exit 1
    }
}

# 2. Acceso directo en el Escritorio
$bat = Join-Path $raiz "herramientas\monitor\abrir-monitor.bat"
$escritorio = [Environment]::GetFolderPath("Desktop")
$lnk = Join-Path $escritorio "Monitor Launcher Anual.lnk"
$ws = New-Object -ComObject WScript.Shell
$a = $ws.CreateShortcut($lnk)
$a.TargetPath = $bat
$a.WorkingDirectory = "$raiz"
$a.Description = "Vista previa, temas, agenda y compilación de Launcher Anual México"
$a.Save()
Write-Host "[OK] Acceso directo creado: $lnk" -ForegroundColor Green

# 3. Docker (opcional)
if (Get-Command docker -ErrorAction SilentlyContinue) {
    Write-Host "[OK] Docker encontrado: puede compilar el APK desde el monitor." -ForegroundColor Green
} else {
    Write-Host "[Opcional] Docker no está instalado. El monitor funciona sin él;" -ForegroundColor Yellow
    Write-Host "           solo hace falta para compilar el APK: https://www.docker.com/products/docker-desktop/"
}

Write-Host ""
$r = Read-Host "¿Abrir el monitor ahora? (s/n)"
if ($r -match "^[sS]") { Start-Process $bat }
