# Bitácora del proyecto

Registro de cada paso, con fecha, para poder repetirlo.

## 03-dic-2026: Arranque

1. La idea nació en el proyecto de la red de casa (`C:\Proyectos\WiFi`), al personalizar una TV Amazon Fire TV:
   - Projectivy funciona, pero tarda en aparecer y se ven los anuncios de Amazon.
   - El usuario quería que el fondo cambiara por temporada, hora y clima.
2. Se revisaron otros launchers como referencia:
   - DumbTV, LTvLauncher y PLUI;
   - CleanYourTV, cuyo launcher no aplica a Fire TV;
   - Grand Line, de One Piece.
3. Se definió el alcance de la versión 1 (fases 1, 2, 3 y 6) y se dejaron para la versión 2 el VPS, las fotos y Alexa.
4. Se revisó la PC:
   - **ya instalado:** Docker, Git, Node, Python y ADB;
   - **faltan:** Java, el Android SDK y GitHub CLI.
   - Se decidió compilar dentro de Docker para no instalar Java ni el SDK en Windows.
5. Se creó esta carpeta con `CLAUDE.md` (contexto), `CLAUDE.local.md` (datos privados, no se sube), `.gitignore` y esta bitácora.

**Siguiente paso:** abrir Claude Code en esta carpeta y resolver las "decisiones abiertas" de `CLAUDE.md`. Después empieza la Fase 1.

## 03-dic-2026: Decisiones y repositorio

1. Se resolvieron las decisiones abiertas con el usuario:
   - **Docker:** aprobado crear la imagen de compilación (~2.5 GB).
   - **GitHub:** repositorio **público** con licencia **MIT**, abierto a aportaciones.
   - **Nombre de paquete:** `io.github.granmasterjc.launcher`.
2. Se agregaron `README.md`, `LICENSE` y `docs/PLAN.md`.
3. Se creó el repositorio `pepecharly/launcher-anual-mexico` usando la API de GitHub con la sesión guardada de git (no se instaló GitHub CLI).

## 03-dic-2026: Reinicio de la PC y subida a GitHub

1. Se reinició la PC; se volvió a arrancar Docker Desktop.
2. Se revisó qué cuenta de GitHub tiene sesión en esta PC: es **pepecharly** (no GranMasterJC). El repositorio quedó en `github.com/pepecharly/launcher-anual-mexico`. El usuario decidió usar esa cuenta.
3. Para no publicar el correo personal, los commits de este proyecto usan el correo privado de GitHub (`...@users.noreply.github.com`).

## 03-dic-2026: Fase 1 (código) y monitor de desarrollo

1. Se completó el código de la Fase 1: faltaba la pantalla de **Ajustes** (`ui/Raiz.kt`):
   - buscar la ciudad del clima;
   - encender o apagar la redirección del botón Inicio;
   - "Usar el inicio de Amazon 30 min", para HDMI o TV en vivo;
   - abrir los ajustes de accesibilidad.
2. `build.ps1` fallaba porque PowerShell 5.1 trataba como error el avance que Docker escribe. Se cambió para revisar solo el código de salida.
3. Se creó el **monitor de desarrollo** (`herramientas/monitor/`): una página local en Python, sin dependencias, con tres pestañas: Estado, Vista previa e Imágenes.
4. Se crearon dos accesos directos en el Escritorio de la PC:
   - "Claude Launcher Anual": abre Claude Code en esta carpeta;
   - "Monitor Launcher Anual": abre el monitor.
5. Primera compilación en Docker: **correcta**, en 7 min 54 s. Resultado: `dist/launcher-anual-mexico-0.1.0.apk` (1.8 MB):
   - paquete `io.github.granmasterjc.launcher`, minSdk 28;
   - `internalOnly`;
   - incluye armeabi-v7a.

**Siguiente paso:** instalarlo en la TV desde el proyecto WiFi y probar el control, el clima y el botón Inicio.

## 03-dic-2026: Imágenes de ejemplo y editor en el monitor

1. Se agregó `herramientas/monitor/generar_ejemplos.py`. Dibuja con código (usa Pillow) el paquete público `temas/ejemplos`:
   - 6 fondos de 1920×1080, de 57 a 148 KB cada uno: Navidad, Día de Muertos, Fiestas patrias, Primavera, Halloween y Verano;
   - `para-ajustar-4x3-grande`, que mide mal a propósito, para practicar con el editor.
2. Cambios en el monitor:
   - **Imágenes:** una guía de qué imagen se necesita (medida, formato, peso, memoria de la TV, zonas que se tapan y derechos de autor).
   - **Vista previa:** el fondo "Ejemplo según el mes".
   - **Editor**, una pestaña nueva:
     - llenar la pantalla o mostrar la imagen completa;
     - mover y acercar con el mouse;
     - brillo, contraste, color, oscurecer, desenfocar y espejo;
     - guías de dónde quedan la hora y las apps;
     - calidad JPG con el peso del resultado.
     Guarda la imagen en 1920×1080, como imagen nueva o reemplazando la original.
