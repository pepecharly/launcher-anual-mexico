# Cómo contribuir

¡Gracias por querer ayudar! Ideas, temas nuevos, arreglos y traducciones son bienvenidos.

Por ahora el proyecto es para **probar, mejorar y estudiar**. Cuando salga la versión completa (versión 2), también se podrá **donar** para apoyar el desarrollo. Mientras, la mejor ayuda es probarlo, reportar errores, darle una ⭐ y compartirlo.

## Formas de ayudar

1. **Reportar un problema:** abra un *issue*. Diga su modelo de TV y su versión de Fire OS o Android TV, qué pasó y qué esperaba. Si puede, agregue el registro:
   `adb logcat -d | findstr MiLauncher`
2. **Proponer una idea:** use *Discussions*.
3. **Hacer un tema:** vea [`docs/TEMAS.md`](docs/TEMAS.md). Los temas deben ser originales o de uso libre, nunca con personajes o imágenes con derechos de autor.
4. **Enviar código:** haga un *fork*, una rama y un *pull request*. Compile con `./build.sh` (solo necesita Docker).

<a id="modulos"></a>

## Mejoras como módulos

La **versión 1 se conserva intacta**: queda fija en la etiqueta `v1.0.0` y en la rama protegida `version-1`, que solo cambia el autor (arreglos). Las mejoras entran a `main` como **módulos** que no rompen lo que ya funciona:

1. **Temas:** una carpeta nueva en `temas/<nombre>/` con su `paquete.json` y sus imágenes ([`docs/TEMAS.md`](docs/TEMAS.md)). No se toca código.
2. **Funciones nuevas** (un letrero, una fuente de datos, una pantalla):
   - su código va en su propia carpeta: `app/src/main/java/io/github/granmasterjc/launcher/modulos/<nombre>/`;
   - se enciende con un ajuste propio que viene **apagado** por omisión;
   - solo agrega una línea donde se conecta (un botón en Ajustes, un renglón en la pantalla). No reescribe pantallas existentes;
   - no agrega bibliotecas pesadas: la TV de prueba tiene 2 GB de RAM.
3. **Arreglos** a la versión 1: abra un *issue* primero. Si se acepta, el autor lo pasa también a `version-1`.

Cada *pull request* debe compilar con `./build.sh` y explicar cómo probarlo, de preferencia con el simulador del monitor.

## Reglas del código

- Kotlin y Jetpack Compose for TV, con las menos bibliotecas posibles: la TV de prueba tiene 2 GB de RAM.
- Comentarios en español donde ayuden. Etiqueta de log: `MiLauncher`.
- Nada de datos personales en el repositorio: ubicaciones, IPs, nombres o claves.

## Términos de las contribuciones

El proyecto usa la licencia [PolyForm Noncommercial 1.0.0](LICENSE) y los derechos de autor son de su autor (pepecharly).
Al enviar una contribución (código, imágenes, textos o temas), usted:

1. confirma que es suya, o que tiene derecho a aportarla;
2. le da al autor del proyecto un permiso **perpetuo, mundial, gratuito e irrevocable** para usarla, modificarla, sublicenciarla y distribuirla con cualquier licencia, **incluso en versiones comerciales** (como la versión 2 planeada);
3. conserva el crédito: su nombre aparecerá en la lista de colaboradores.

Si no está de acuerdo con estos términos, no envíe la contribución. Puede abrir un *issue* para hablarlo.
