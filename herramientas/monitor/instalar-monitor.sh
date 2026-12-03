#!/bin/sh
# Instalador del Monitor de Launcher Anual México (Linux y macOS).
# Uso: sh herramientas/monitor/instalar-monitor.sh
# Revisa Python 3 y crea el comando "monitor-launcher" en ~/.local/bin. No cambia nada más.
RAIZ=$(cd "$(dirname "$0")/../.." && pwd)
if ! command -v python3 >/dev/null 2>&1; then
  echo "Falta Python 3. Instálelo con su gestor de paquetes (apt install python3, brew install python) y vuelva a ejecutar esto."
  exit 1
fi
echo "[OK] $(python3 --version)"
mkdir -p "$HOME/.local/bin"
printf '#!/bin/sh\ncd "%s" && exec python3 herramientas/monitor/monitor.py "$@"\n' "$RAIZ" > "$HOME/.local/bin/monitor-launcher"
chmod +x "$HOME/.local/bin/monitor-launcher"
echo "[OK] Listo. Abra el monitor con:  monitor-launcher   (o: python3 herramientas/monitor/monitor.py)"
command -v docker >/dev/null 2>&1 && echo "[OK] Docker encontrado: puede compilar el APK." || echo "[Opcional] Docker solo hace falta para compilar el APK."
