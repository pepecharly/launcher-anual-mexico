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

## 03-dic-2026: Temas por mes, clima en vivo y carrusel (fases 2 y 3)

1. Se tomó como referencia el launcher de fan de One Piece (`kevinAcevedo240/grand-line-tv`) y se adaptaron sus ideas a México:
   - carrusel tipo PS3;
   - paisaje vivo;
   - saludo, hora grande y fecha;
   - botones abajo;
   - niveles de efectos.

   No se copió ninguna de sus imágenes ni su diseño.
2. Se descargaron 5 fuentes OFL de Google Fonts: Lobster, Berkshire Swash, Pacifico, Creepster y Sniglet. Sus licencias están en `docs/licencias-fuentes/`. Mountains of Christmas se descartó porque es Apache, no OFL.
3. `herramientas/generar_tema_mexico.py` dibuja con código el paquete `temas/mexico`:
   - 36 fondos (12 meses × día, tarde y noche);
   - 37 adornos de apps;
   - `paquete.json`.

   También genera el paquete de práctica `temas/practica`. Se borró el paquete `temas/ejemplos`.
4. En la app:
   - `Temas.kt` lee los paquetes y los combina con México.
   - `Paisaje.kt` dibuja el clima en vivo: sol, luna, estrellas y nubes según la nubosidad y el viento; lluvia, rayos, nieve, neblina y las partículas de cada mes. Todo se pausa en onPause.
   - `Carrusel.kt` muestra las apps como adornos que cuelgan y se mecen, o flotan, cada mes con su animación al abrir.
   - En Ajustes se agregaron el nivel de efectos, el paquete de tema y un modo de prueba de mes, hora y clima.
5. Compilación:
   - Los paquetes de `temas/` entran al APK.
   - `themes-private/` solo entra con `build.ps1 -Personal`. Ese APK es personal y no se publica.
6. Cambios en el monitor:
   - la Vista previa se volvió un simulador: flechas y Enter como el control; mes, hora, clima, nubes y viento;
   - pestaña **Temas**, con los 12 meses;
   - en **Mis imágenes**, la opción "Usar como fondo".
7. El monitor no mostraba las imágenes mientras Docker compilaba. El estado tardaba 28 s en responder y llenaba las conexiones del navegador. Ahora el estado se calcula en segundo plano.
8. Compilación de `launcher-anual-mexico-0.2.0.apk` (5.6 MB):
   - el primer intento falló por una variable `visible` que chocaba con Android; se renombró;
   - en el segundo intento, Claude Code detuvo la ventana que seguía la compilación porque la PC tenía poca memoria, pero Docker la terminó por su cuenta;
   - se revisó el APK: trae los temas y las fuentes, es `internalOnly` e incluye armeabi-v7a.

**Siguiente paso:** instalar el APK 0.2.0 en la TV desde el proyecto WiFi y probarlo.

## 03-dic-2026: Primera prueba en la TV y arreglo de "Entradas" (0.2.1)

1. Resultado de la prueba del APK 0.2.0 en la TV (instalado desde el proyecto WiFi):
   - se ve muy bien;
   - abre apps y regresa al launcher sin problemas;
   - va fluido;
   - el efecto del clima se ve bien.
2. Error encontrado: **Entradas** abría el inicio de Amazon y pausaba 30 min la redirección. Al apagar y encender la TV la pausa seguía, así que el launcher ya no volvía.
3. Arreglo en la versión 0.2.1:
   - **Entradas** ahora muestra las entradas HDMI de la TV (`TvInputManager`) y cambia directo a la elegida (`TvContract.buildChannelUriForPassthroughInput`), sin pasar por el inicio de Amazon. Queda como opción "Ir al inicio de Amazon".
   - La pausa se cancela al apagar la pantalla (`ACTION_SCREEN_OFF`), al arrancar el servicio (encender o reiniciar la TV) y al volver a abrir el launcher.
4. También se reportó que no abrían **Ajustes** ni **Todas las apps**. Falta el registro (logcat) de la TV para saber si fue por la pausa o por un cierre de la app.
5. `launcher-anual-mexico-0.2.1.apk` compiló sin errores ni advertencias (5.6 MB).

## 03-dic-2026: Segunda prueba en la TV y versión 0.3.0 (más ajustes)

1. Resultado de la prueba (informe del proyecto WiFi):
   - **Ajustes** y **Todas las apps** sí abrían.
   - **Entradas** abría el inicio de Amazon. El registro confirma que en la TV seguía la 0.2.0: la prueba fue a las 13:48 y la 0.2.1 (que ya cambia directo a HDMI) se compiló a las 13:52.
   - El launcher nunca se cerró: su número de proceso fue el mismo en todas las pruebas y no hubo errores graves.
2. El usuario pidió letras e íconos más chicos, elegir el tipo de letra y más ajustes. Versión 0.3.0:
   - **Apariencia**: tamaño de letra y tamaño de apps (chico, mediano, grande; el nuevo valor por omisión, mediano, es 15 % más chico que antes), tipo de letra (la del mes, cualquiera de las 5 OFL o la del sistema), efectos y tema.
   - **Pantalla de inicio**: hora de 12 o 24 horas, °C o °F, mostrar u ocultar el saludo y el viento y las nubes.
   - **Apps**: orden (más usadas o A-Z), ocultar apps del carrusel (siguen en "Todas las apps") y reiniciar el conteo de uso.
   - **Clima**: botón "Actualizar clima ahora".
   - **Anuncios y actualizaciones de Fire TV**: instrucciones y un botón a los ajustes de Fire TV. Una app normal no puede bloquear las actualizaciones del sistema; eso le toca al proyecto WiFi.
   - **Acerca de**: la versión instalada.
   - Los botones de Ajustes bajan de renglón si no caben.
3. Avisos `PACKAGE_CHANGED`: ahora se juntan durante 2 s, y la lista solo cambia si de verdad cambió. Así el carrusel no salta.
4. Monitor: **Todas las apps**, **Ajustes** y **Entradas** solo mostraban un aviso. Ahora el simulador dibuja las tres pantallas, y los ajustes cambian la vista del inicio igual que en la TV.
5. `launcher-anual-mexico-0.3.0.apk` compiló sin errores.

## 03-dic-2026: Agenda del día y línea de noticias (fase 4, versión 0.4.0)

1. Decisiones del usuario:
   - La agenda se lee de **las dos** fuentes: Google Calendar y una lista fija escrita en el monitor.
   - La línea de noticias muestra dólar, euro, IPC, noticias generales y deportes. Debe ser configurable, con zona como el clima, opciones por omisión y muy discreta.
2. Agenda (`datos/Agenda.kt`):
   - **Lista fija** en `privado/agenda.json`, en `.gitignore`. Solo entra al APK personal. Tipos: cada año (cumpleaños), cada mes (pagos), cada semana y una vez, con hora opcional y "avisar N días antes".
   - **Google Calendar**: se lee la "dirección secreta en formato iCal". Se pega en la TV (Ajustes) o en el monitor. Entiende eventos de todo el día y de varios días, zonas horarias y las repeticiones comunes (diaria, semanal, mensual, incluido "segundo lunes", anual, UNTIL y COUNT).
   - Letrero arriba (bajo la hora), abajo (sobre los botones) o apagado. Cambia de mensaje cada 7 s. Si no hay nada: "Hoy no hay actividades".
3. Línea de noticias (`datos/Noticias.kt`), discreta (12 sp, semitransparente):
   - **Fuentes**:
     - dólar y euro: Frankfurter / Banco Central Europeo;
     - IPC: Yahoo Finanzas;
     - titulares: Google Noticias, generales, de la zona (la ciudad del clima u otra), deportes, economía, tecnología y espectáculos.
   - **Opciones**: se pueden elegir región y fuentes. Los titulares cambian cada 9 s. Todo se lee cada 30 min y solo con la pantalla encendida.
4. Monitor:
   - pestaña **Agenda**, para escribir las fechas fijas y ver "así se ve hoy";
   - el simulador muestra el letrero y la línea con datos reales, a través de `/api/ticker`;
   - en Ajustes del simulador están las mismas opciones de agenda y noticias.
5. Alexa (recordatorios, temporizadores, avisar la hora de salir) queda para la versión 2. Mientras tanto, Alexa ya hace eso por sí sola en la TV.
6. `launcher-anual-mexico-0.4.0.apk` compiló, después de corregir un `\;` en un texto de Kotlin.

## 03-dic-2026: Vista previa en Ajustes (0.4.1) e ideas para la versión 2

1. El usuario revisó la 0.4.0: "ya se visualiza todo muy bien". Pidió que Ajustes muestre un ejemplo del cambio.
2. Versión 0.4.1: Ajustes se divide en dos.
   - **Izquierda:** las opciones.
   - **Derecha:** "Así se verá", una pantalla chica con la misma pantalla de inicio en miniatura. Está quieta, no toma el foco del control y usa el fondo reducido para cuidar la memoria. Cambia en vivo al cambiar una opción.
   - Un **marco amarillo** señala la parte que cambia con la opción donde está el control (letra, hora, clima, saludo, apps, agenda, noticias o toda la pantalla), con una frase que lo explica.
3. Lo mismo se hizo en el simulador del monitor.
4. Se guardaron en `docs/PLAN.md` las ideas para la versión 2: pantallas táctiles, asistente de voz, versiones por país y por gustos, avisos de YouTube y Spotify, escuchar en segundo plano y portarretrato.
5. `launcher-anual-mexico-0.4.1.apk` compiló sin errores. Por pedido del usuario, no se sube a GitHub hasta que lo revise.

## 03-dic-2026: Licencia nueva, README con capturas y comunidad (0.4.2)

1. Por decisión del usuario, los derechos de autor son suyos (© 2026 pepecharly). El proyecto se puede usar libremente solo sin fines comerciales: estudio, uso personal y educación.
   - Se cambió la licencia de MIT a **PolyForm Noncommercial 1.0.0** (`LICENSE`), con un resumen en español en `LICENCIA.md`.
   - Las versiones hasta la 0.4.0 quedaron con MIT, que no se puede retirar de quien ya las tenga.
   - `CONTRIBUTING.md`: quien aporte le da al autor permiso de usar su aportación, incluso en la versión 2 comercial.
2. Versión 2 (en `docs/PLAN.md`): comercial, con tiendas y venta de plantillas y funciones. También se anotó que las cajas de texto de Ajustes no deben abrir el teclado solo con pasar el control.
3. README nuevo, más atractivo, con capturas en `docs/capturas/`:
   - las capturas salen del simulador en modo `?solo=1&demo=1`, con noticias de ejemplo y sin titulares reales;
   - incluye una galería de los 12 meses.
4. Textos para publicar en comunidades (Reddit, XDA, Facebook) en `privado/publicaciones.md`, que no se sube. El usuario los publica con sus cuentas.
5. "Acerca de" en la app ahora dice "© 2026 pepecharly · Uso libre sin fines comerciales". Versión 0.4.2.

## 03-dic-2026: Entradas que sí cambian de HDMI, conexiones y botón TV (0.5.0)

1. **Error en la TV real (reporte del proyecto WiFi):** elegir HDMI 1 abría TV en vivo de Amazon. Esa app no sabe abrir entradas HDMI, ponía el último canal de antena y pedía el PIN de Prime Video.
   - El reproductor de entradas de Amazon exige un permiso que solo tienen las apps de Amazon.
   - Arreglo, en este orden:
     1. **mostrar el HDMI dentro del launcher** con un `TvView` (`ReproductorEntrada`);
     2. si la TV no lo permite, el **servicio de accesibilidad** abre el inicio de Amazon y aprieta la entrada;
     3. si tampoco, un aviso para usar el botón de entradas del control.
   - Ya nunca se manda una entrada HDMI a TV en vivo. La forma de cambiar se puede elegir en la pantalla de Entradas.
2. **Entradas y conexiones:**
   - HDMI (incluidos los aparatos HDMI-CEC, como la PlayStation) y antena/cable, con su estado (conectado, en espera o sin conectar) y un nombre propio ("HDMI 1 · PlayStation", "Cable · izzi");
   - Wi-Fi (red, banda, velocidad de enlace, señal) y cable de red;
   - prueba de velocidad de internet;
   - salidas y entradas de audio;
   - memoria USB portátil, que se abre con VLC, Kodi o X-plore si están instalados.
3. **Botón "☼ TV" (Propiedades de la TV):** volumen, y accesos a las pantallas de imagen, sonido, red y Bluetooth de la TV. El brillo no se puede cambiar desde una app.
4. Las cajas de texto ya no abren el teclado al pasar por ellas: solo al presionar OK.
5. Otros arreglos del reporte:
   - al bajar desde el carrusel, el foco cae en "Todas las apps";
   - los avisos `PACKAGE_CHANGED` de apps internas de Amazon ya no recargan la lista de apps.
6. **Firma oficial:**
   - el APK se firma con la llave del autor, que está en `privado/firma/` y nunca se sube;
   - quien compile sin esa llave usa la de prueba;
   - para pasar de la 0.4.x a la 0.5.0 hay que desinstalar antes: se pierden los ajustes.
7. GitHub:
   - instalador del monitor (`instalar-monitor.bat` y `instalar-monitor.sh`);
   - aviso de "versión de prueba, bajo su responsabilidad";
   - las mejoras de la comunidad entran como módulos, y la versión 1 se conserva en `v1.0.0` y en la rama `version-1`.
8. README:
   - aviso de responsabilidad al inicio y el objetivo del proyecto: una pantalla de inicio sin la publicidad del inicio de Amazon;
   - nuevas secciones: "Antes de instalar" (respaldo, modo de desarrollador, ADB para que un asistente de IA ayude) y "Cómo dejar la TV como estaba";
   - créditos, invitación a compartir y dar estrellas (las redes del autor se agregan después);
   - donaciones solo para la versión completa (versión 2).

## 03-dic-2026: Arreglos de la prueba de la 0.5.0 en la TV (0.5.1)

En la TV real, la 0.5.0 ya abre HDMI 1 y HDMI 4 dentro del launcher, sin TV en vivo y sin PIN. El proyecto WiFi reportó cuatro detalles:

1. **A. Sin señal = pantalla negra.**
   - Ahora sale "Cargando…" y luego el aviso "HDMI 1: sin señal. Encienda el aparato…".
   - En esta TV la capa de video tapa los textos, por eso el TvView se oculta mientras no hay imagen.
   - OK vuelve a intentar.
2. **B. La PS4 salía dos veces.**
   - Cada aparato HDMI-CEC (PlayStation, Nintendo) se junta con su puerto en un solo renglón: "HDMI 4 · PlayStation 4".
   - Estados nuevos con color propio: con señal o cable conectado (verde), en reposo o sin señal (amarillo), sin cable (gris).
3. **C. Foco al bajar.** Desde el carrusel, ahora siempre va a "Todas las apps". `focusRestorer` no bastaba.
4. **D. La PS4 no se encendía.**
   - Ahora se abre la entrada del aparato CEC y no la del puerto. Así la TV le manda `<Set Stream Path>`.
   - Si sigue sin señal, OK la abre desde el inicio de Amazon (con el servicio de accesibilidad), que sí puede encenderla.
   - En la consola debe estar activo "Activar enlace de dispositivos HDMI".

## 03-dic-2026: Versión 1.0.0

1. El proyecto WiFi probó la 0.5.1 en la TV real y todo funcionó: HDMI dentro del launcher, la PS4 en un solo renglón, el aviso sin señal y el foco.
2. Se publicó como **v1.0.0**, versión de prueba:
   - con la firma oficial del autor;
   - en GitHub Releases, con el aviso de responsabilidad;
   - con la etiqueta `v1.0.0` y la rama protegida `version-1`, para conservar la versión 1 intacta.
3. README nuevo en inglés completo (`README.en.md`), con enlace entre los dos idiomas. Nuevas capturas: Entradas y el botón TV.
4. El simulador del monitor ya tiene el botón "☼ TV" y la nueva pantalla de Entradas y conexiones.
5. Para la versión 2: elegir el idioma de la app o tomar el de la TV.
