#!/bin/sh
# Se ejecuta DENTRO del contenedor: compila el APK y lo copia a dist/.
set -e
cd /proyecto
VERSION=$(sed -n 's/^APP_VERSION=//p' gradle.properties | tr -d '\r')
gradle --no-daemon --console=plain assembleRelease
mkdir -p dist
cp app/build/outputs/apk/release/app-release.apk "dist/launcher-anual-mexico-$VERSION.apk"
echo "Listo: dist/launcher-anual-mexico-$VERSION.apk"
