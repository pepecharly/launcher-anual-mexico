"""Monitor del Launcher Anual México.

Página local (solo en esta PC) para ver y controlar el desarrollo:
  - Estado: fases del plan, APKs compilados, Docker, Git y botón para compilar.
  - Vista previa: cómo se ve la pantalla de inicio (hora, fecha, clima, fondo).
  - Imágenes: subir y ver las imágenes de los paquetes de tema.

Uso:  python herramientas/monitor/monitor.py      (abre http://127.0.0.1:8765)
Solo usa la biblioteca estándar de Python: no hay que instalar nada.
"""

from __future__ import annotations

import json
import mimetypes
import re
import subprocess
import sys
import threading
import webbrowser
from datetime import datetime
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import unquote, urlparse

PUERTO = 8765
AQUI = Path(__file__).resolve().parent
RAIZ = AQUI.parent.parent  # carpeta del proyecto
DIST = RAIZ / "dist"
LOG_BUILD = DIST / "build.log"

# Paquetes de tema: "publico" se sube a GitHub; "privado" está en .gitignore (temas con derechos de autor).
CARPETAS_TEMAS = {"publico": RAIZ / "temas", "privado": RAIZ / "themes-private"}
EXTENSIONES = {".png", ".jpg", ".jpeg", ".webp"}
MAX_BYTES = 20 * 1024 * 1024
NOMBRE_OK = re.compile(r"^[A-Za-z0-9][A-Za-z0-9_\-]{0,40}$")

_proceso_build: subprocess.Popen | None = None
_candado = threading.Lock()


# ---------------------------------------------------------------- utilidades

def correr(cmd: list[str], timeout: int = 8) -> tuple[int, str]:
    try:
        r = subprocess.run(cmd, cwd=RAIZ, capture_output=True, text=True, timeout=timeout,
                           encoding="utf-8", errors="replace",
                           creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
        return r.returncode, (r.stdout + r.stderr).strip()
    except Exception as e:  # noqa: BLE001
        return -1, str(e)


def leer(p: Path) -> str:
    try:
        return p.read_text(encoding="utf-8")
    except OSError:
        return ""


def fases() -> list[dict]:
    filas = []
    for linea in leer(RAIZ / "docs" / "PLAN.md").splitlines():
        if not linea.startswith("|") or "---" in linea:
            continue
        celdas = [c.strip() for c in linea.strip("|").split("|")]
        if len(celdas) >= 3 and celdas[0] != "Fase":
            filas.append({"fase": celdas[0], "contenido": celdas[1], "estado": celdas[2]})
    return filas


def ultima_bitacora() -> str:
    texto = leer(RAIZ / "docs" / "BITACORA.md")
    partes = texto.split("\n## ")
    return ("## " + partes[-1]).strip() if len(partes) > 1 else texto[-2000:]


def apks() -> list[dict]:
    if not DIST.exists():
        return []
    lista = []
    for f in sorted(DIST.glob("*.apk"), key=lambda x: x.stat().st_mtime, reverse=True):
        st = f.stat()
        lista.append({"nombre": f.name, "mb": round(st.st_size / 1048576, 2),
                      "fecha": datetime.fromtimestamp(st.st_mtime).strftime("%d/%m/%Y %H:%M")})
    return lista


def estado() -> dict:
    global _proceso_build
    cod, docker = correr(["docker", "info", "--format", "{{.ServerVersion}}"])
    _, rama = correr(["git", "branch", "--show-current"])
    _, commits = correr(["git", "log", "--oneline", "-8"])
    _, cambios = correr(["git", "status", "--porcelain"])
    _, remoto = correr(["git", "remote", "get-url", "origin"])
    with _candado:
        compilando = _proceso_build is not None and _proceso_build.poll() is None
        resultado = None if _proceso_build is None or compilando else _proceso_build.returncode
    log = leer(LOG_BUILD)
    return {
        "fases": fases(),
        "bitacora": ultima_bitacora(),
        "apks": apks(),
        "docker": docker if cod == 0 else "Apagado (abra Docker Desktop)",
        "dockerOk": cod == 0,
        "git": {"rama": rama, "remoto": remoto, "commits": commits.splitlines(),
                "pendientes": [l for l in cambios.splitlines() if l.strip()]},
        "build": {"compilando": compilando, "resultado": resultado,
                  "log": "\n".join(log.splitlines()[-60:])},
    }


def compilar() -> dict:
    global _proceso_build
    with _candado:
        if _proceso_build is not None and _proceso_build.poll() is None:
            return {"ok": False, "mensaje": "Ya hay una compilación en marcha."}
        DIST.mkdir(exist_ok=True)
        salida = open(LOG_BUILD, "w", encoding="utf-8")
        salida.write(f"Compilación iniciada {datetime.now():%d/%m/%Y %H:%M}\n")
        salida.flush()
        if sys.platform == "win32":
            cmd = ["powershell", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File", str(RAIZ / "build.ps1")]
        else:
            cmd = ["sh", str(RAIZ / "build.sh")]
        _proceso_build = subprocess.Popen(cmd, cwd=RAIZ, stdout=salida, stderr=subprocess.STDOUT,
                                          creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
    return {"ok": True, "mensaje": "Compilación iniciada."}


# ---------------------------------------------------------------- imágenes

def carpeta_paquete(tipo: str, paquete: str) -> Path:
    if tipo not in CARPETAS_TEMAS or not NOMBRE_OK.match(paquete):
        raise ValueError("Nombre de paquete no válido (use letras, números, - o _).")
    return CARPETAS_TEMAS[tipo] / paquete


def nombre_archivo_seguro(nombre: str) -> str:
    base = Path(nombre).name
    ext = Path(base).suffix.lower()
    if ext not in EXTENSIONES:
        raise ValueError("Solo se aceptan imágenes PNG, JPG o WEBP.")
    tronco = re.sub(r"[^A-Za-z0-9_\-]+", "_", Path(base).stem).strip("_")[:60] or "imagen"
    return tronco + ext


def paquetes() -> list[dict]:
    lista = []
    for tipo, carpeta in CARPETAS_TEMAS.items():
        if not carpeta.exists():
            continue
        for p in sorted(x for x in carpeta.iterdir() if x.is_dir() and NOMBRE_OK.match(x.name)):
            dir_img = p / "imagenes"
            imgs = []
            if dir_img.exists():
                for f in sorted(dir_img.iterdir()):
                    if f.suffix.lower() in EXTENSIONES:
                        imgs.append({"nombre": f.name, "kb": round(f.stat().st_size / 1024),
                                     "url": f"/img/{tipo}/{p.name}/{f.name}"})
            lista.append({"tipo": tipo, "nombre": p.name, "imagenes": imgs})
    return lista


def crear_paquete(tipo: str, paquete: str) -> None:
    carpeta = carpeta_paquete(tipo, paquete)
    (carpeta / "imagenes").mkdir(parents=True, exist_ok=True)
    info = carpeta / "paquete.json"
    if not info.exists():
        info.write_text(json.dumps({"nombre": paquete, "privado": tipo == "privado"}, indent=2,
                                   ensure_ascii=False), encoding="utf-8")


# ---------------------------------------------------------------- servidor

class Manejador(BaseHTTPRequestHandler):
    def log_message(self, *_):  # sin ruido en la consola
        pass

    def _json(self, datos, codigo: int = 200):
        cuerpo = json.dumps(datos, ensure_ascii=False).encode("utf-8")
        self.send_response(codigo)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(cuerpo)))
        self.end_headers()
        self.wfile.write(cuerpo)

    def _archivo(self, ruta: Path, tipo: str | None = None):
        datos = ruta.read_bytes()
        self.send_response(200)
        self.send_header("Content-Type", tipo or mimetypes.guess_type(ruta.name)[0] or "application/octet-stream")
        self.send_header("Content-Length", str(len(datos)))
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        self.wfile.write(datos)

    def _permitido(self) -> bool:
        # Evita que una página web cualquiera mande órdenes a este monitor: el encabezado
        # personalizado obliga al navegador a pedir permiso (CORS), y aquí nunca se da.
        if self.headers.get("X-Monitor") != "1":
            self._json({"error": "No permitido"}, 403)
            return False
        return True

    def do_GET(self):
        ruta = unquote(urlparse(self.path).path)
        if ruta in ("/", "/index.html"):
            return self._archivo(AQUI / "pagina.html", "text/html; charset=utf-8")
        if ruta == "/api/estado":
            return self._json(estado())
        if ruta == "/api/paquetes":
            return self._json(paquetes())
        if ruta.startswith("/img/"):
            partes = ruta.split("/")
            if len(partes) == 5:
                try:
                    carpeta = carpeta_paquete(partes[2], partes[3]) / "imagenes"
                    archivo = (carpeta / nombre_archivo_seguro(partes[4])).resolve()
                    if archivo.parent == carpeta.resolve() and archivo.is_file():
                        return self._archivo(archivo)
                except ValueError:
                    pass
        self._json({"error": "No encontrado"}, 404)

    def do_POST(self):
        if not self._permitido():
            return
        ruta = urlparse(self.path).path
        largo = int(self.headers.get("Content-Length") or 0)
        try:
            if ruta == "/api/compilar":
                return self._json(compilar())
            if ruta == "/api/paquetes":
                datos = json.loads(self.rfile.read(largo) or b"{}")
                crear_paquete(datos.get("tipo", ""), datos.get("nombre", ""))
                return self._json({"ok": True})
            if ruta == "/api/subir":
                # Cuerpo = bytes de la imagen; datos en encabezados (sin módulos extra).
                if largo <= 0 or largo > MAX_BYTES:
                    raise ValueError("La imagen está vacía o pesa más de 20 MB.")
                carpeta = carpeta_paquete(self.headers.get("X-Tipo", ""), self.headers.get("X-Paquete", ""))
                nombre = nombre_archivo_seguro(unquote(self.headers.get("X-Nombre", "")))
                crear_paquete(self.headers["X-Tipo"], self.headers["X-Paquete"])
                (carpeta / "imagenes" / nombre).write_bytes(self.rfile.read(largo))
                return self._json({"ok": True, "nombre": nombre})
        except (ValueError, KeyError, json.JSONDecodeError) as e:
            return self._json({"ok": False, "error": str(e)}, 400)
        self._json({"error": "No encontrado"}, 404)

    def do_DELETE(self):
        if not self._permitido():
            return
        partes = unquote(urlparse(self.path).path).split("/")
        # /img/<tipo>/<paquete>/<archivo>
        try:
            if len(partes) == 5 and partes[1] == "img":
                carpeta = (carpeta_paquete(partes[2], partes[3]) / "imagenes").resolve()
                archivo = (carpeta / nombre_archivo_seguro(partes[4])).resolve()
                if archivo.parent == carpeta and archivo.is_file():
                    archivo.unlink()
                    return self._json({"ok": True})
        except ValueError as e:
            return self._json({"ok": False, "error": str(e)}, 400)
        self._json({"error": "No encontrado"}, 404)


def main():
    servidor = ThreadingHTTPServer(("127.0.0.1", PUERTO), Manejador)  # solo esta PC
    url = f"http://127.0.0.1:{PUERTO}"
    print(f"Monitor del Launcher Anual en {url}")
    print("Deje esta ventana abierta. Para cerrar el monitor: Ctrl+C o cierre la ventana.")
    if "--sin-navegador" not in sys.argv:
        threading.Timer(0.8, lambda: webbrowser.open(url)).start()
    try:
        servidor.serve_forever()
    except KeyboardInterrupt:
        pass


if __name__ == "__main__":
    main()
