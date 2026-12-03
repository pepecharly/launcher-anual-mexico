# Launcher Anual México

Pantalla de inicio (launcher) para **Fire TV** y **Android TV** que cambia de aspecto según:

- **el mes**: 12 temas mexicanos (Día de Reyes, Fiestas patrias, Día de Muertos, Navidad…);
- **la hora**: día, tarde y noche;
- **el clima real**: soleado, nublado, lluvia y tormenta (datos de [Open-Meteo](https://open-meteo.com), sin llave).

> Estado: en desarrollo. Ver [`docs/PLAN.md`](docs/PLAN.md).

## Instalar

1. Descarga el APK más reciente de la sección **Releases** de este repositorio.
2. Instálalo en la TV (por ejemplo con `adb install --install-location 1 launcher-anual-mexico-<versión>.apk`).
3. En Fire TV, activa el servicio de accesibilidad **Launcher Anual** para que el botón HOME abra este launcher.

Requisitos: Android 9 (Fire OS 7) o superior.

## Compilar

Solo necesitas **Docker** y **Git**. No hace falta instalar Java ni el Android SDK.

```bash
git clone https://github.com/pepecharly/launcher-anual-mexico.git
cd launcher-anual-mexico
./build.sh          # Linux / macOS
.\build.ps1         # Windows (PowerShell)
```

El APK queda en `dist/`.

## Contribuir

Las aportaciones son bienvenidas: abre un *issue* o un *pull request*.
Los temas con derechos de autor (personajes de anime, marcas, etc.) **no** se aceptan en este repositorio.

## Licencia

[MIT](LICENSE).
