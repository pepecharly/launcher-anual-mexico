# 🇲🇽 Launcher Anual México

**Tu TV cambia con el año, con la hora y con el clima de tu ciudad.**

Una pantalla de inicio (launcher) para **Fire TV** y **Android TV**, con un paisaje vivo para cada mes. En diciembre, tus apps son esferas que se mecen colgadas de una escarcha sobre un pueblito nevado. En septiembre ondea papel picado tricolor y hay fuegos artificiales. En noviembre florece el cempasúchil. Si afuera llueve, en tu pantalla también llueve.

![Navidad de noche: las apps son esferas colgadas de una escarcha](docs/capturas/navidad-noche.jpg)

<p align="center">
  <img src="docs/capturas/muertos-tarde.jpg" width="49%" alt="Día de Muertos al atardecer">
  <img src="docs/capturas/patrias-noche.jpg" width="49%" alt="Fiestas patrias de noche con papel picado">
  <img src="docs/capturas/amor-dia-nublado.jpg" width="49%" alt="Amor y amistad en un día nublado">
  <img src="docs/capturas/halloween-tormenta.jpg" width="49%" alt="Halloween con tormenta y rayos">
</p>

> Las capturas son del simulador incluido, con apps y datos de ejemplo.

## ✨ Qué tiene

| | |
|---|---|
| 🗓️ **12 temas mexicanos** | Reyes, Amor y amistad, Primavera, Día del Niño, Día de las Madres, Día del Padre, Verano, Regreso a clases, Fiestas patrias, Halloween, Día de Muertos y Navidad. Cada mes trae su paisaje, sus adornos, su letra y su animación al abrir una app. |
| 🌅 **Día, tarde y noche** | El paisaje cambia con la hora: sol brillante, atardecer naranja o luna y estrellas. |
| 🌦️ **Clima real en vivo** | Nubes que pasan más rápido cuanto más viento hay, lluvia, rayos en tormenta, nieve y neblina, con los datos reales de [Open-Meteo](https://open-meteo.com) (sin cuenta ni llave). |
| 🎠 **Carrusel tipo PS3** | Tus apps se deslizan como adornos del mes: esferas, regalos, corazones, globos, calabazas, flores… Las que más usas salen primero. |
| 📅 **Agenda del día** | "Hoy: cumpleaños de Juan", "Pagar la luz: el 5 (en 2 días)", "Hoy no hay actividades". Lee tu Google Calendar y una lista de fechas fijas. |
| 📰 **Línea de noticias discreta** | Dólar, euro, IPC de la Bolsa Mexicana y titulares generales, de tu zona y de deportes. Tú eliges qué ver, o la apagas. |
| ⚙️ **Ajustes con vista previa** | Tamaño de letra y de apps, tipo de letra, 12 o 24 horas, °C o °F, ocultar y ordenar apps, efectos… y una pantalla chica que te muestra cómo quedará. |
| 📺 **Entradas HDMI** | Cambia directo a HDMI 1, 2 o 3 sin pasar por el inicio de Amazon. |
| 🪶 **Ligero** | Hecho para una TV de 2 GB de RAM: los paisajes se dibujan una vez y solo se animan; todo se pausa cuando abres otra app. |
| 🎨 **Temas propios** | Haz tu propio paquete de tema con tus imágenes, sin tocar código ([`docs/TEMAS.md`](docs/TEMAS.md)). |

<p align="center">
  <img src="docs/capturas/doce-meses.jpg" alt="Los 12 temas del año">
</p>

![Ajustes con vista previa: el marco amarillo señala lo que cambia](docs/capturas/ajustes-vista-previa.jpg)

## 📥 Instalar

Requisitos: Fire TV o Android TV con Android 9 (Fire OS 7) o superior.

1. Descarga el APK de la sección [**Releases**](https://github.com/pepecharly/launcher-anual-mexico/releases). Si todavía no hay ninguno publicado, compílalo tú (ver abajo).
2. Instálalo en la **memoria interna** de la TV, por ejemplo con ADB:
   ```bash
   adb install --install-location 1 launcher-anual-mexico-<versión>.apk
   ```
3. **Fire TV:** activa el servicio de accesibilidad **Launcher Anual**, para que el botón Inicio del control abra este launcher.
   Nunca desactives el inicio de Amazon: en una TV Fire también maneja las entradas HDMI y los ajustes.
4. **Android TV:** elígelo como pantalla de inicio.
5. En **Ajustes → Clima**, escribe tu ciudad o alcaldía.

## 🛠️ Compilar

Solo necesitas **Docker** y **Git**. No hace falta instalar Java ni el Android SDK.

```bash
git clone https://github.com/pepecharly/launcher-anual-mexico.git
cd launcher-anual-mexico
./build.sh          # Linux / macOS
.\build.ps1         # Windows (PowerShell)
```

El APK queda en `dist/`.

Con `-Personal` (Windows) o `--personal` (Linux/macOS), el APK incluye también tus temas privados y tu agenda. Ese APK es solo para tu TV.

## 🖥️ Monitor de desarrollo

Una página local para ver y probar todo desde la PC. Solo necesita Python 3.

```bash
python herramientas/monitor/monitor.py     # abre http://127.0.0.1:8765
```

- **Vista previa:** un simulador de la TV. Las flechas y Enter funcionan como el control. Ahí eliges mes, hora, clima, nubes y viento, y ves las pantallas de Ajustes, Todas las apps y Entradas.
- **Temas:** los 12 meses, con sus fondos de día, tarde y noche y sus adornos.
- **Mis imágenes y Editor:** sube tus imágenes, recórtalas a 1920×1080 y úsalas como fondo de un mes.
- **Agenda:** escribe tus fechas fijas (cumpleaños, pagos, rutinas). Se guardan en `privado/`, que nunca se sube.
- **Estado:** fases del plan, APK compilados y botones para compilar.

![Monitor: pestaña Agenda](docs/capturas/monitor-agenda.jpg)

## 🗺️ Qué sigue

Ver [`docs/PLAN.md`](docs/PLAN.md). Para la versión 2 están planeados:

- pantallas táctiles y otras Smart TV;
- un asistente de voz;
- temas por país y por gustos (anime, deportes, gaming, ciencia);
- avisos de YouTube y Spotify;
- música en segundo plano y portarretrato.

Todo el proceso de creación está en la [bitácora](docs/BITACORA.md).

## 🤝 Contribuir

Ideas, temas nuevos, arreglos y traducciones son bienvenidos:

- abre un *issue* o una *discusión*;
- o manda un *pull request*.

Lee antes [`CONTRIBUTING.md`](CONTRIBUTING.md). Los temas deben ser originales: no se aceptan personajes ni imágenes con derechos de autor.

## ⚖️ Licencia y derechos de autor

**© 2026 pepecharly (GranMasterJC). Todos los derechos de autor son del autor.**

Se publica con la licencia [**PolyForm Noncommercial 1.0.0**](LICENSE) ([resumen en español](LICENCIA.md)):

- puedes usarlo, estudiarlo, modificarlo y compartirlo **gratis y sin fines comerciales**;
- **no** se permite venderlo ni usarlo en productos o servicios comerciales sin permiso del autor.

Las fuentes tienen licencia [SIL OFL 1.1](docs/licencias-fuentes/). Las versiones hasta la 0.4.0 se publicaron con licencia MIT.

---

### In English

**Launcher Anual México** is a home-screen launcher for **Fire TV** and **Android TV**. Its look changes with:

- **the month:** 12 Mexican themes, from Día de Reyes to Día de Muertos and Christmas;
- **the time of day:** day, afternoon or night;
- **the real weather:** live clouds driven by the wind, rain, lightning and snow.

Apps slide in a PS3-style carousel as themed ornaments. It also shows a daily agenda (Google Calendar plus fixed dates) and a discreet ticker with exchange rates and headlines. Settings show a live preview of each change.

It is built with Kotlin and Jetpack Compose for TV, and runs smoothly on a 2 GB TV. You only need Docker to build it.

Free for **non-commercial** use, study and sharing ([PolyForm Noncommercial 1.0.0](LICENSE)). © 2026 pepecharly. Contributions are welcome: see [CONTRIBUTING.md](CONTRIBUTING.md).
