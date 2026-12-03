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


_estado_cache: dict = {}


def vigilar_estado() -> None:
    """Calcula el estado en segundo plano: Docker y Git pueden tardar mucho (p. ej. mientras compila)
    y la página no debe quedarse esperando."""
    import time
    global _estado_cache
    while True:
        try:
            _estado_cache = calcular_estado()
        except Exception as e:  # noqa: BLE001
            _estado_cache = {**_estado_cache, "error": str(e)}
        time.sleep(4)


def estado() -> dict:
    """Lo último calculado, más el avance de la compilación (eso sí es al instante)."""
    base = dict(_estado_cache) if _estado_cache else {
        "fases": fases(), "bitacora": ultima_bitacora(), "apks": apks(), "docker": "Revisando…", "dockerOk": False,
        "git": {"rama": "", "remoto": "", "commits": [], "pendientes": []}}
    base["build"] = estado_build()
    base["apks"] = apks()
    return base


def estado_build() -> dict:
    with _candado:
        compilando = _proceso_build is not None and _proceso_build.poll() is None
        resultado = None if _proceso_build is None or compilando else _proceso_build.returncode
    log = leer(LOG_BUILD)
    return {"compilando": compilando, "resultado": resultado, "log": "\n".join(log.splitlines()[-60:])}


def calcular_estado() -> dict:
    cod, docker = correr(["docker", "info", "--format", "{{.ServerVersion}}"])
    _, rama = correr(["git", "branch", "--show-current"])
    _, commits = correr(["git", "log", "--oneline", "-8"])
    _, cambios = correr(["git", "status", "--porcelain"])
    _, remoto = correr(["git", "remote", "get-url", "origin"])
    return {
        "fases": fases(),
        "bitacora": ultima_bitacora(),
        "apks": apks(),
        "docker": docker if cod == 0 else "Apagado (abra Docker Desktop)",
        "dockerOk": cod == 0,
        "git": {"rama": rama, "remoto": remoto, "commits": commits.splitlines(),
                "pendientes": [l for l in cambios.splitlines() if l.strip()]},
    }


def compilar(personal: bool = False) -> dict:
    global _proceso_build
    with _candado:
        if _proceso_build is not None and _proceso_build.poll() is None:
            return {"ok": False, "mensaje": "Ya hay una compilación en marcha."}
        DIST.mkdir(exist_ok=True)
        salida = open(LOG_BUILD, "w", encoding="utf-8")
        salida.write(f"Compilación {'PERSONAL ' if personal else ''}iniciada {datetime.now():%d/%m/%Y %H:%M}\n")
        salida.flush()
        if sys.platform == "win32":
            cmd = ["powershell", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File", str(RAIZ / "build.ps1")]
            if personal:
                cmd.append("-Personal")
        else:
            cmd = ["sh", str(RAIZ / "build.sh")] + (["--personal"] if personal else [])
        _proceso_build = subprocess.Popen(cmd, cwd=RAIZ, stdout=salida, stderr=subprocess.STDOUT,
                                          creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
    return {"ok": True, "mensaje": "Compilación iniciada."}


# ---------------------------------------------------------------- paquetes de tema e imágenes

FUENTES = RAIZ / "app" / "src" / "main" / "res" / "font"
CARPETAS_IMG = ("imagenes", "fondos", "deco")  # subcarpetas de un paquete que tienen imágenes
MOMENTOS = ("dia", "tarde", "noche")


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


def archivo_de_paquete(tipo: str, paquete: str, relativo: str) -> Path:
    """Ruta de un archivo dentro de un paquete, sin dejar salir de su carpeta."""
    base = carpeta_paquete(tipo, paquete).resolve()
    destino = (base / relativo).resolve()
    if base not in destino.parents or not destino.is_file():
        raise ValueError("Archivo no encontrado.")
    return destino


def leer_ficha(carpeta: Path) -> dict:
    try:
        return json.loads((carpeta / "paquete.json").read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError):
        return {}


def paquetes() -> list[dict]:
    lista = []
    for tipo, carpeta in CARPETAS_TEMAS.items():
        if not carpeta.exists():
            continue
        for p in sorted(x for x in carpeta.iterdir() if x.is_dir() and NOMBRE_OK.match(x.name)):
            imgs = []
            for sub in CARPETAS_IMG:
                d = p / sub
                if d.exists():
                    for f in sorted(d.iterdir()):
                        if f.suffix.lower() in EXTENSIONES:
                            imgs.append({"nombre": f.name, "ruta": f"{sub}/{f.name}", "carpeta": sub,
                                         "kb": round(f.stat().st_size / 1024),
                                         "url": f"/pack/{tipo}/{p.name}/{sub}/{f.name}"})
            lista.append({"tipo": tipo, "nombre": p.name, "imagenes": imgs, "ficha": leer_ficha(p)})
    return lista


def crear_paquete(tipo: str, paquete: str) -> None:
    carpeta = carpeta_paquete(tipo, paquete)
    (carpeta / "imagenes").mkdir(parents=True, exist_ok=True)
    info = carpeta / "paquete.json"
    if not info.exists():
        info.write_text(json.dumps({"nombre": paquete, "privado": tipo == "privado"}, indent=2,
                                   ensure_ascii=False), encoding="utf-8")


def asignar_fondo(datos: dict) -> None:
    """Usa una imagen del paquete como fondo de un mes (o de todo el año) y un momento (o todos)."""
    tipo, paquete, ruta = datos.get("tipo", ""), datos.get("paquete", ""), datos.get("ruta", "")
    mes, momento = str(datos.get("mes", "todos")), datos.get("momento", "todos")
    carpeta = carpeta_paquete(tipo, paquete)
    archivo_de_paquete(tipo, paquete, ruta)  # valida que exista dentro del paquete
    if mes != "todos" and mes not in {str(i) for i in range(1, 13)}:
        raise ValueError("Mes no válido.")
    if momento != "todos" and momento not in MOMENTOS:
        raise ValueError("Momento no válido.")
    ficha = leer_ficha(carpeta) or {"nombre": paquete, "privado": tipo == "privado"}
    destino = ficha.setdefault("todos", {}) if mes == "todos" else ficha.setdefault("meses", {}).setdefault(mes, {})
    fondos = destino.setdefault("fondos", {})
    for m in (MOMENTOS if momento == "todos" else (momento,)):
        fondos[m] = ruta
    (carpeta / "paquete.json").write_text(json.dumps(ficha, indent=2, ensure_ascii=False), encoding="utf-8")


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
        if ruta.startswith("/fuentes/"):
            f = (FUENTES / Path(ruta).name).resolve()
            if f.parent == FUENTES.resolve() and f.suffix == ".ttf" and f.is_file():
                return self._archivo(f, "font/ttf")
        if ruta.startswith("/pack/"):
            partes = ruta.split("/", 4)  # "", "pack", tipo, paquete, resto
            if len(partes) == 5:
                try:
                    return self._archivo(archivo_de_paquete(partes[2], partes[3], partes[4]))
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
                return self._json(compilar(personal="personal=1" in (urlparse(self.path).query or "")))
            if ruta == "/api/paquetes":
                datos = json.loads(self.rfile.read(largo) or b"{}")
                crear_paquete(datos.get("tipo", ""), datos.get("nombre", ""))
                return self._json({"ok": True})
            if ruta == "/api/asignar":
                asignar_fondo(json.loads(self.rfile.read(largo) or b"{}"))
                return self._json({"ok": True})
            if ruta == "/api/subir":
                # Cuerpo = bytes de la imagen; datos en encabezados (sin módulos extra).
                if largo <= 0 or largo > MAX_BYTES:
                    raise ValueError("La imagen está vacía o pesa más de 20 MB.")
                tipo, paquete = self.headers.get("X-Tipo", ""), self.headers.get("X-Paquete", "")
                sub = self.headers.get("X-Carpeta", "imagenes")
                if sub not in ("imagenes", "fondos"):
                    raise ValueError("Carpeta no válida.")
                carpeta = carpeta_paquete(tipo, paquete)
                nombre = nombre_archivo_seguro(unquote(self.headers.get("X-Nombre", "")))
                crear_paquete(tipo, paquete)
                (carpeta / sub).mkdir(exist_ok=True)
                (carpeta / sub / nombre).write_bytes(self.rfile.read(largo))
                return self._json({"ok": True, "nombre": nombre, "ruta": f"{sub}/{nombre}"})
        except (ValueError, KeyError, json.JSONDecodeError) as e:
            return self._json({"ok": False, "error": str(e)}, 400)
        self._json({"error": "No encontrado"}, 404)

    def do_DELETE(self):
        if not self._permitido():
            return
        partes = unquote(urlparse(self.path).path).split("/", 4)
        try:
            if len(partes) == 5 and partes[1] == "pack":
                archivo = archivo_de_paquete(partes[2], partes[3], partes[4])
                if archivo.suffix.lower() in EXTENSIONES and archivo.parent.name in CARPETAS_IMG:
                    archivo.unlink()
                    return self._json({"ok": True})
        except ValueError as e:
            return self._json({"ok": False, "error": str(e)}, 400)
        self._json({"error": "No encontrado"}, 404)


def main():
    threading.Thread(target=vigilar_estado, daemon=True).start()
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
