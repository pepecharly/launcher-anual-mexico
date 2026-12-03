# 🇲🇽 Launcher Anual México

> [!CAUTION]
> **Úselo bajo su propia responsabilidad.** Es una versión de prueba que se ofrece "tal cual", sin garantía. Quien instala el APK, activa el servicio de accesibilidad o cambia ajustes de su TV lo hace por su cuenta. El autor no responde por fallas, pérdida de datos ni daños al equipo.
> Antes de instalar, lea **[Antes de instalar](#antes-de-instalar)** (respaldo y preparación) y **[Cómo dejar la TV como estaba](#dejar-como-estaba)**.

**Tu TV cambia con el año, con la hora y con el clima de tu ciudad.**

🎯 **El objetivo:** una pantalla de inicio **sin la publicidad** del inicio de Amazon, más amigable y hecha a su gusto: sus apps, su agenda, su clima y sus temas.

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
| 📺 **Entradas y conexiones** | HDMI, antena y cable, Wi-Fi, cable de red, audio y USB, cada una con su estado (activa o inactiva). Póngales nombre: "HDMI 1 · PlayStation", "Cable · izzi". Muestra el HDMI dentro del launcher, sin pasar por TV en vivo. Mide la velocidad de internet y abre la USB con VLC. |
| ☼ **Propiedades de la TV** | Volumen y accesos directos a imagen (brillo, contraste), sonido, red y Bluetooth. |
| 🪶 **Ligero** | Hecho para una TV de 2 GB de RAM: los paisajes se dibujan una vez y solo se animan; todo se pausa cuando abres otra app. |
| 🎨 **Temas propios** | Haz tu propio paquete de tema con tus imágenes, sin tocar código ([`docs/TEMAS.md`](docs/TEMAS.md)). |

<p align="center">
  <img src="docs/capturas/doce-meses.jpg" alt="Los 12 temas del año">
</p>

![Ajustes con vista previa: el marco amarillo señala lo que cambia](docs/capturas/ajustes-vista-previa.jpg)

<a id="antes-de-instalar"></a>

## 🛡️ Antes de instalar

Hágalo en este orden. **Primero el respaldo, después los cambios.**

1. **Respalde lo suyo.** Fire TV no tiene un respaldo completo, así que anote o tome foto de:
   - sus ajustes de **imagen y sonido**;
   - los **nombres de sus entradas HDMI**;
   - las **apps que tiene instaladas** y las cuentas y contraseñas de esas apps.

   Las apps compradas quedan en su cuenta de Amazon. Con ADB (paso 4) puede guardar la lista de apps:
   `adb shell pm list packages -3 > mis-apps.txt`
2. **Active el modo de desarrollador.** Fire TV no tiene un "modo administrador"; esto es lo que hace sus veces:
   - **Ajustes → Mi Fire TV → Acerca de**: presione OK **7 veces** sobre el nombre del equipo, hasta que diga que ya es desarrollador;
   - **Ajustes → Mi Fire TV → Opciones para desarrolladores**: active **Depuración ADB** y **Apps de origen desconocido** (en algunas versiones se activa para la app con la que instala, como *Downloader*).
3. **Anote la dirección de la TV:** **Ajustes → Mi Fire TV → Acerca de → Red** (algo como `192.168.x.x`).
4. **Conecte su PC a la TV** (para instalar, y para que un asistente de IA en su PC pueda instalar y revisar errores por usted):
   - en la PC: `adb connect <dirección-de-la-TV>:5555`;
   - en la TV acepte **"Permitir siempre desde esta computadora"**.

   Así un asistente como Claude Code puede entrar a la TV, pero solo desde su PC y con su permiso. Al terminar, puede apagar la Depuración ADB.
5. **No instale en una USB adoptada como almacenamiento:** use siempre la memoria interna (`--install-location 1`).
6. **Nunca desactive el inicio de Amazon** (`pm disable-user com.amazon.tv.launcher`): en una TV Fire maneja las entradas HDMI, la TV en vivo y los ajustes. Este launcher no lo necesita.

<a id="dejar-como-estaba"></a>

## ↩️ Cómo dejar la TV como estaba

Este launcher no borra ni cambia nada del sistema. Para quitarlo:

1. **Ajustes → Accesibilidad**: apague **Launcher Anual**. El botón Inicio vuelve a abrir el inicio de Amazon de inmediato.
2. **Ajustes → Aplicaciones → Administrar aplicaciones instaladas → Launcher Anual → Desinstalar**. Con ADB: `adb uninstall io.github.granmasterjc.launcher`.
3. Si ya no lo necesita, apague **Depuración ADB** y **Apps de origen desconocido** en Opciones para desarrolladores.
4. **Solo como último recurso:** **Ajustes → Mi Fire TV → Restablecer a valores de fábrica**. Borra todo: por eso es importante el respaldo del paso 1.

## 📥 Instalar

Requisitos: Fire TV o Android TV con Android 9 (Fire OS 7) o superior.

1. Descarga el APK de la sección [**Releases**](https://github.com/pepecharly/launcher-anual-mexico/releases). Es una **versión de prueba**: úsela bajo su responsabilidad. Si todavía no hay ninguno publicado, compílalo tú (ver abajo).
2. Instálalo en la **memoria interna** de la TV, por ejemplo con ADB:
   ```bash
   adb install --install-location 1 launcher-anual-mexico-<versión>.apk
   ```
3. **Fire TV:** activa el servicio de accesibilidad **Launcher Anual**, para que el botón Inicio del control abra este launcher.
   Nunca desactives el inicio de Amazon: en una TV Fire también maneja las entradas HDMI y los ajustes.
4. **Android TV:** elígelo como pantalla de inicio.
5. En **Ajustes → Clima**, escribe tu ciudad o alcaldía.
6. Opcional: para ver el nombre de la Wi-Fi en **Entradas**, Android 9 pide el permiso de ubicación (se pide al apretar el botón, o con `adb shell pm grant io.github.granmasterjc.launcher android.permission.ACCESS_COARSE_LOCATION`). La app no usa la ubicación para nada más.

> El APK oficial está firmado por el autor. Un APK que usted compile se firma con una llave de prueba y no puede instalarse encima del oficial: desinstale uno antes de poner el otro.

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

## 🖥️ Monitor (para la PC)

Una página que se abre en el navegador de su PC para ver y personalizar todo sin tocar la TV. El código está en [`herramientas/monitor/`](herramientas/monitor/).

**Qué necesita:** solo **Python 3.8 o más nuevo**, sin librerías extra. Docker es opcional: solo hace falta para compilar el APK desde el monitor.

**Instalarlo:**

1. Descargue el proyecto: botón verde **Code → Download ZIP** y descomprímalo, o use `git clone`.
2. **Windows:** doble clic en **`instalar-monitor.bat`**. Revisa Python (si falta, pregunta antes de instalarlo), crea el acceso directo **"Monitor Launcher Anual"** en el Escritorio y lo abre.
3. **Linux / macOS:** `sh herramientas/monitor/instalar-monitor.sh` y luego `monitor-launcher`.
4. Sin instalar nada más: `python herramientas/monitor/monitor.py`. Se abre en http://127.0.0.1:8765, que solo es visible desde su PC.

**Qué tiene:**

- **Vista previa:** un simulador de la TV. Las flechas y Enter funcionan como el control. Ahí elige mes, hora, clima, nubes y viento, y ve las pantallas de Ajustes, Todas las apps y Entradas.
- **Temas:** los 12 meses, con sus fondos de día, tarde y noche y sus adornos.
- **Mis imágenes y Editor:** suba sus imágenes, recórtelas a 1920×1080 y úselas como fondo de un mes.
- **Agenda:** escriba sus fechas fijas (cumpleaños, pagos, rutinas). Se guardan en `privado/`, que nunca se sube.
- **Estado:** fases del plan, APK compilados y botones para compilar.

**Personalizarlo:**

| Quiero… | Dónde |
|---|---|
| Mis propios fondos o adornos | Pestaña **Mis imágenes**, o un paquete de tema nuevo en `temas/<nombre>/` ([`docs/TEMAS.md`](docs/TEMAS.md)). |
| Temas solo para mí (con personajes, fotos familiares) | `themes-private/<nombre>/`. Nunca se sube; se incluye compilando con `.\build.ps1 -Personal`. |
| Mi agenda fija | Pestaña **Agenda** (se guarda en `privado/agenda.json`). |
| Cambiar los dibujos del tema México | `herramientas/generar_tema_mexico.py` (requiere Pillow) y vuelva a generarlo. |
| Cambiar el monitor en sí | `herramientas/monitor/monitor.py` (servidor) y `pagina.html` (la página). Es HTML y Python sin librerías. |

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

**La versión 1 se conserva intacta.** Las mejoras de la comunidad entran como **módulos**: un paquete de tema, o una función nueva en su propia carpeta y apagada por omisión. Se trabajan en la rama `main`. La versión 1 publicada queda fija en su etiqueta (`v1.0.0`) y en la rama protegida `version-1`. Cómo hacer un módulo: [`CONTRIBUTING.md`](CONTRIBUTING.md#modulos).

### 💛 Donaciones

Por ahora el proyecto es para **probar, mejorar y estudiar**, y no se pide dinero. Cuando llegue la **versión completa** (la versión 2, para tiendas de apps), habrá una forma de **donar** para apoyar su desarrollo.

## 🙌 ¿Le gustó? Compártalo

- Dele una **⭐ estrella** al repositorio: así más gente lo encuentra.
- **Compártalo** con quien tenga una Fire TV o Android TV.
- Si lo instala, hace un tema o lo muestra en video, **etiquete al autor**. Las redes sociales del autor se agregan aquí pronto; mientras tanto, cuéntenos en [Discussions](https://github.com/pepecharly/launcher-anual-mexico/discussions) y suba una foto de su TV. ¡Queremos verlo!

## 🙏 Créditos

- **Launcher Anual México** es un proyecto de código abierto de **pepecharly**. Si le sirvió, dele una estrella.
- Clima: [Open-Meteo](https://open-meteo.com) (gratis, sin llave).
- Divisas: [Frankfurter](https://www.frankfurter.app) (Banco Central Europeo).
- IPC: Yahoo Finanzas.
- Titulares: Google Noticias. Cada dato es de su dueño.
- Fuentes: Lobster, Berkshire Swash, Pacifico, Creepster y Sniglet, de Google Fonts, con licencia [SIL OFL 1.1](docs/licencias-fuentes/).
- Hecho con Kotlin y Jetpack Compose for TV (Apache 2.0).
- Los 12 temas mexicanos están dibujados con código: no usan fotos ni personajes de nadie.
- Fire TV es una marca de Amazon y Android TV es una marca de Google. Este proyecto **no está afiliado** a ninguna de las dos.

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

The goal: a friendlier, personal home screen **without the ads of the Amazon home screen**. Apps slide in a PS3-style carousel as themed ornaments. It also shows a daily agenda (Google Calendar plus fixed dates) and a discreet ticker with exchange rates and headlines. Settings show a live preview of each change.

It is built with Kotlin and Jetpack Compose for TV, and runs smoothly on a 2 GB TV. You only need Docker to build it.

Free for **non-commercial** use, study and sharing ([PolyForm Noncommercial 1.0.0](LICENSE)). © 2026 pepecharly. Contributions are welcome: see [CONTRIBUTING.md](CONTRIBUTING.md).

**Test release, provided "as is" with no warranty.** You install and use it at your own risk; the author is not liable for any damage or side effects. Back up your settings first; to undo, turn off the "Launcher Anual" accessibility service and uninstall the app. If you like it, give it a ⭐ and share it!
