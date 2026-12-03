# Launcher Anual México

Pantalla de inicio (launcher) para **Fire TV** y **Android TV** que cambia de aspecto según:

- **el mes**: 12 temas mexicanos (Día de Reyes, Fiestas patrias, Día de Muertos, Navidad…);
- **la hora**: día, tarde y noche;
- **el clima real**: soleado, nublado, lluvia y tormenta (datos de [Open-Meteo](https://open-meteo.com), sin llave).

Cada mes tiene su paisaje en tres versiones (día, tarde y noche) y sus adornos: en Navidad las apps son esferas colgadas de una escarcha; en febrero, corazones; en Halloween, calabazas. Encima, el launcher dibuja en vivo el sol, la luna, las nubes (más rápidas con más viento), la lluvia, los rayos y la nieve según el clima real.

Las apps se recorren en un carrusel, como en el PS3. Las que más usas aparecen primero.

En **Ajustes** puedes cambiar el tamaño de la letra y de las apps, el tipo de letra, la hora de 12 o 24 horas, °C o °F, el orden de las apps, ocultar apps del carrusel y la ubicación del clima. **Entradas** cambia directo a HDMI 1, 2 o 3.

**Agenda del día**: un letrero discreto con lo de hoy y mañana ("Hoy: cumpleaños de Juan", "Pagar la luz: el 5 de diciembre (en 2 días)" o "Hoy no hay actividades"). Lee tu Google Calendar (enlace iCal privado) y una lista fija que escribes en el monitor. Esa lista se guarda en `privado/`, que nunca se sube; ver el formato en [`docs/agenda-ejemplo.json`](docs/agenda-ejemplo.json).

**Línea de noticias**: una línea pequeña abajo con dólar, euro, IPC y titulares (generales, de tu zona, deportes…). Se elige qué mostrar y la región, o se apaga.

> Estado: en desarrollo. Ver [`docs/PLAN.md`](docs/PLAN.md).

## Temas propios

Puedes hacer tu propio paquete de tema con tus imágenes, sin tocar el código: ver [`docs/TEMAS.md`](docs/TEMAS.md).
Los temas con derechos de autor van en `themes-private/`, que nunca se sube.

## Instalar

1. Descarga el APK más reciente de la sección **Releases** de este repositorio.
2. Instálalo en la TV (por ejemplo con `adb install --install-location 1 launcher-anual-mexico-<versión>.apk`).
3. En Fire TV, activa el servicio de accesibilidad **Launcher Anual** para que el botón HOME abra este launcher.

Requisitos: Android 9 (Fire OS 7) o superior.

## Compilar

Solo necesitas **Docker** y **Git**. No hace falta instalar Java ni el Android SDK.
Con `-Personal` (Windows) o `--personal` (Linux/macOS), el APK incluye también tus temas privados. Ese APK es solo para tu TV.

```bash
git clone https://github.com/pepecharly/launcher-anual-mexico.git
cd launcher-anual-mexico
./build.sh          # Linux / macOS
.\build.ps1         # Windows (PowerShell)
```

El APK queda en `dist/`.

## Monitor de desarrollo

Una página local para ver el estado del proyecto, una vista previa de la pantalla de inicio y las imágenes de los paquetes de tema. Solo necesita Python 3 (sin instalar nada más).

```bash
python herramientas/monitor/monitor.py     # abre http://127.0.0.1:8765
```

- **Estado:** fases del plan, APK compilados, Docker, Git y un botón para compilar.
- **Vista previa:** un simulador de la pantalla de la TV. Las flechas y Enter funcionan como el control. Se pueden elegir el mes, la hora, el clima, las nubes y el viento.
- **Temas:** los 12 meses, con sus fondos de día, tarde y noche y sus adornos.
- **Mis imágenes:** subir imágenes a un paquete de tema, ver qué medida y peso se necesitan, y usarlas como fondo de un mes.
- **Editor:** recortar, mover, acercar, aclarar u oscurecer una imagen y guardarla en 1920×1080.

El tema México (`temas/mexico`) se dibuja con código: `python herramientas/generar_tema_mexico.py`.

Los paquetes **públicos** van en `temas/`; los **privados** (con derechos de autor) van en `themes-private/`, que nunca se sube.

## Contribuir

Las aportaciones son bienvenidas: abre un *issue* o un *pull request*.
Los temas con derechos de autor (personajes de anime, marcas, etc.) **no** se aceptan en este repositorio.

## Licencia

[MIT](LICENSE). Las fuentes (Lobster, Berkshire Swash, Pacifico, Creepster y Sniglet) son de Google Fonts, con licencia [SIL OFL 1.1](docs/licencias-fuentes/).
