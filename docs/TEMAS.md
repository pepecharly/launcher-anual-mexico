# Paquetes de tema

Un paquete de tema cambia el aspecto del launcher **sin tocar el código**: solo datos (`paquete.json`) e imágenes.

## Dónde van

| Carpeta | Se sube a GitHub | Para qué |
|---|---|---|
| `temas/<nombre>/` | Sí | Temas propios o libres. `temas/mexico` es el tema por omisión. |
| `themes-private/<nombre>/` | **No** (está en `.gitignore`) | Temas con derechos de autor (anime, películas, marcas). Solo para uso personal. |

Al compilar, `temas/` entra al APK. `themes-private/` solo entra con `.\build.ps1 -Personal` (o `./build.sh --personal`). Ese APK es **solo para su TV**: no se publica.

La forma fácil de hacer un paquete es el **monitor** (`herramientas/monitor`):
1. En **Mis imágenes**, cree un paquete y suba sus imágenes.
2. Use **Editor** para dejarlas en 1920×1080.
3. Presione **Usar como fondo** y elija el mes y el momento del día.

## Cómo se combina

El paquete `mexico` es la base. Un paquete propio solo trae lo que cambia; lo demás se toma de México. Por ejemplo, si solo trae fondos, se usan los adornos, letras y animaciones de México.

Orden en que se busca cada mes:
1. `meses.<n>` del paquete propio (n = 1 a 12);
2. `todos` del paquete propio (para todo el año);
3. el mismo mes del tema México.

## `paquete.json`

```json
{
  "nombre": "Mi tema",
  "privado": true,
  "todos": {
    "fondos": { "dia": "imagenes/playa.jpg", "tarde": "imagenes/playa.jpg", "noche": "imagenes/playa-noche.jpg" }
  },
  "meses": {
    "12": {
      "titulo": "Navidad",
      "saludo": "¡Feliz Navidad!",
      "fuente": "navidena",
      "acento": "#E53935",
      "fondos": { "dia": "fondos/12-dia.jpg", "tarde": "fondos/12-tarde.jpg", "noche": "fondos/12-noche.jpg" },
      "sol": { "x": 0.60, "y": 0.17 },
      "decoracion": {
        "imagenes": ["deco/12-1.png", "deco/12-2.png"],
        "ventana": { "forma": "circulo", "x": 0.5, "y": 0.548, "r": 0.256 },
        "movimiento": "colgar",
        "cuerda": "escarcha"
      },
      "particulas": { "tipo": "nieve", "color": "#FFFFFF" },
      "abrir": "girar"
    }
  }
}
```

| Campo | Valores |
|---|---|
| `fondos` | Imágenes JPG de **1920×1080** para `dia` (06:00–17:00), `tarde` (17:00–19:30) y `noche`. Deje **cielo libre arriba**: ahí la app dibuja el sol, la luna, las nubes y la lluvia. Ideal: menos de 300 KB cada una. |
| `fuente` | `lobster`, `navidena` (Berkshire Swash), `pacifico`, `creepster` o `sniglet`. Todas son OFL y vienen dentro de la app. |
| `acento` | Color del saludo, el nombre de la app y el foco. |
| `sol` | Dónde se dibuja el sol o la luna (fracción del ancho y del alto). En la tarde el sol baja un poco. |
| `decoracion.imagenes` | PNG transparentes de **360×420**: el adorno donde va cada app. Con varias imágenes, cada app recibe siempre la misma. |
| `decoracion.ventana` | El hueco del ícono. `circulo`: centro `x`, `y` y radio `r` (fracción del ancho). `rect`: esquina `x`, `y` y tamaño `w`, `h`. En una ventana rectangular se usa el banner de la app. |
| `decoracion.movimiento` | `colgar` (cuelgan de una cuerda y se mecen al moverse el carrusel) o `flotar` (suben y bajan suave). |
| `decoracion.cuerda` | Solo con `colgar`: `escarcha` (Navidad) o `cordel`. |
| `particulas.tipo` | `nieve`, `destellos`, `corazones`, `petalos`, `burbujas`, `hojas` o `fuegos` (fuegos artificiales, solo de tarde y de noche). |
| `abrir` | Animación al abrir una app: `girar`, `rebote`, `latido`, `subir`, `temblar` o `zoom`. |

## El clima

No va en el paquete: lo dibuja la app encima de cualquier fondo, con el clima real de Open-Meteo.

| Clima | Qué se ve |
|---|---|
| Despejado | Sol brillante con rayos que giran. De tarde, sol naranja grande. De noche, luna y estrellas que titilan. Si hay algo de nubosidad, pasan algunas nubes por encima del sol. |
| Nublado | Más nubes cuanto más nubosidad; el sol se ve tenue. |
| Lluvia | Cielo gris cubierto de nubes oscuras y lluvia inclinada por el viento. |
| Tormenta | Lo mismo, con más lluvia, destellos y rayos. |
| Nieve / neblina | Copos que caen y bandas de neblina que avanzan. |

La velocidad de las nubes depende del **viento real** (km/h): con viento fuerte cruzan rápido la pantalla.

## Tema México

Se genera con `python herramientas/generar_tema_mexico.py` (requiere Pillow). Todo está dibujado con código (© 2026 pepecharly, uso sin fines comerciales: ver `LICENCIA.md`).

| Mes | Tema | Adorno de las apps | Partículas | Al abrir |
|---|---|---|---|---|
| Enero | Día de Reyes | Regalo con moño | Destellos | Rebote |
| Febrero | Amor y amistad | Corazón colgado de un cordel | Corazones | Latido |
| Marzo | Primavera | Flor | Pétalos | Girar |
| Abril | Día del Niño | Globo | Burbujas | Subir (el globo se va) |
| Mayo | Día de las Madres | Corona de rosas | Pétalos | Latido |
| Junio | Día del Padre | Medalla colgada | — | Girar |
| Julio | Verano | Salvavidas | Burbujas | Rebote |
| Agosto | Regreso a clases | Pizarrón | — | Zoom |
| Septiembre | Fiestas patrias | Papel picado tricolor | Fuegos artificiales | Rebote |
| Octubre | Halloween | Calabaza | Hojas | Temblar |
| Noviembre | Día de Muertos | Cempasúchil | Pétalos naranjas | Girar |
| Diciembre | Navidad | Esferas colgadas de una escarcha | Nieve | Girar |
