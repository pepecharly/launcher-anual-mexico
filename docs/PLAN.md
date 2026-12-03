# Plan del proyecto

| Fase | Contenido | Estado |
|---|---|---|
| 0 | Decisiones, repo en GitHub, licencia | ✅ Hecha (03-dic-2026) |
| 1 | MVP: cuadrícula de apps, barra con hora/fecha/clima, foco con control, servicio HOME, fondo fijo, compilación en Docker | ✅ Probado en la TV real (v1.0.0, 03-dic-2026) |
| 2 | Temas: 12 meses × día/tarde/noche, adornos de apps, carrusel, paquetes de tema (`docs/TEMAS.md`), transición de fondo | ✅ Probado en la TV real (v1.0.0, 03-dic-2026) |
| 3 | Animaciones: clima real (sol, nubes con viento, lluvia, rayos, nieve, neblina), partículas por mes, animación al abrir, pausa en onPause | ✅ Probado en la TV real (v1.0.0, 03-dic-2026) |
| 3.1 | Ajustes: tamaño de letra y apps, tipo de letra, 12/24 h, °C/°F, ocultar y ordenar apps; Entradas directo a HDMI | ✅ Probado en la TV real (v1.0.0, 03-dic-2026) |
| 4 | Agenda del día (Google Calendar + lista fija del monitor) y línea discreta de noticias (dólar, euro, IPC, titulares por zona) | ✅ Probado en la TV real (v1.0.0, 03-dic-2026) |
| 5 | Entradas y conexiones (HDMI dentro del launcher, estados, nombres, red, audio, USB) y botón TV | ✅ Probado en la TV real (0.5.1) |
| 6 | Empaquetado: APK firmado, Release en GitHub, instrucciones | ✅ v1.0.0 publicada (03-dic-2026) |
| v2 | VPS, fotos de Immich, música, Alexa (pedir la agenda, recordatorios, temporizadores, hora de salir) | 💤 Más adelante |
| — | Monitor de desarrollo (`herramientas/monitor`) | ✅ Hecho (03-dic-2026) |

## Ideas para la versión 2 (pedidas el 03-dic-2026, no empezar todavía)

1. **Otras pantallas:**
   - pantallas táctiles, como un estéreo de auto;
   - cualquier pantalla inteligente o Smart TV, no solo Fire TV y Android TV.
2. **Asistente de voz:** Alexa, Gemini, Home Assistant o uno propio. Usos: pedir la agenda, recordatorios, temporizadores y la hora de salir.
3. **Versiones personalizadas:**
   - por país;
   - por gustos: anime, deportes, gaming, ciencia, etc.
4. **Avisos de apps vinculadas:** YouTube (salió un video nuevo de un canal), Spotify (canción o podcast nuevo), etc.
5. **Escuchar en segundo plano:** música o podcast mientras se usa el launcher.
6. **Protector de pantalla / portarretrato:** fotos con efecto Ken Burns, por ejemplo de Immich.
7. **Más ajustes:**
   - **Brillo:** una app no puede cambiar el brillo del panel de Fire TV. Se puede hacer un "brillo del fondo" (oscurecer o aclarar el paisaje, por ejemplo más oscuro de noche) y un botón a los ajustes de imagen de la TV.
   - **Elegir plantilla** de la pantalla de inicio: carrusel de adornos (el actual), fila clásica de banners, o reloj grande con las apps abajo.
   - **Personalizar con imágenes propias** desde la TV, por ejemplo una carpeta de fotos de la TV o las imágenes de un paquete de tema.
8. **Versión para la tienda** (Amazon Appstore o Google Play):
   - firma de lanzamiento, ficha de la tienda (ícono, banner, capturas, descripción) y política de privacidad;
   - Amazon suele rechazar apps que reemplazan su inicio, y el servicio de accesibilidad requiere una declaración especial en Google Play. Puede hacer falta una versión de tienda sin el servicio de Inicio.
9. **Logo y derechos de autor:** logo propio para el ícono y el banner de TV, y "© 2026 pepecharly" en Acerca de, en el README y en la ficha de la tienda.
10. ~~Cajas de texto de Ajustes: el teclado se abría con solo pasar el control.~~ **Hecho en 0.5.0:** se abre solo al presionar OK.
    - Entradas: reproductor propio para la USB (fotos, videos y música) sin depender de VLC; mini-vista del HDMI en la pantalla de Entradas.
    - Propiedades de la TV: control directo de brillo y modo de imagen, si Amazon o el fabricante abren una forma de hacerlo.
11. **Idioma:** elegir el idioma de la app en Ajustes (español, inglés…) o tomar el idioma del sistema de la TV. Los textos pasan a `strings.xml` por idioma.
12. **Modelo comercial:**
    - la versión 2 tendrá derechos para publicarse en las tiendas y que cualquier dispositivo la descargue;
    - si es posible, venta de plantillas y de funciones (recordatorios, noticias, etc.);
    - será un producto aparte, con sus propios términos. La versión 1 sigue siendo gratuita y sin fines comerciales (PolyForm Noncommercial).
13. Lo ya previsto: servidor propio en el VPS (`/api/theme`, `/api/photos`, WebSocket) y música con ExoPlayer.
