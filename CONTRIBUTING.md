# Cómo contribuir

¡Gracias por querer ayudar! Ideas, temas nuevos, arreglos y traducciones son bienvenidos.

## Formas de ayudar

1. **Reportar un problema:** abra un *issue*. Diga su modelo de TV y su versión de Fire OS o Android TV, qué pasó y qué esperaba. Si puede, agregue el registro:
   `adb logcat -d | findstr MiLauncher`
2. **Proponer una idea:** use *Discussions*.
3. **Hacer un tema:** vea [`docs/TEMAS.md`](docs/TEMAS.md). Los temas deben ser originales o de uso libre, nunca con personajes o imágenes con derechos de autor.
4. **Enviar código:** haga un *fork*, una rama y un *pull request*. Compile con `./build.sh` (solo necesita Docker).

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
