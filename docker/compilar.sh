#!/bin/sh
# Se ejecuta DENTRO del contenedor: compila el APK y lo copia a dist/.
# PERSONAL=1 incluye los temas privados (themes-private/): ese APK NO se publica.
set -e
cd /proyecto
VERSION=$(sed -n 's/^APP_VERSION=//p' gradle.properties | tr -d '\r')
if [ "$PERSONAL" = "1" ]; then
    gradle --no-daemon --console=plain -PincluirPrivados=true assembleRelease
    NOMBRE="launcher-anual-mexico-$VERSION-personal.apk"
    echo "AVISO: este APK lleva temas privados. Es solo para uso personal; no lo subas a GitHub."
else
    gradle --no-daemon --console=plain -PincluirPrivados=false assembleRelease
    NOMBRE="launcher-anual-mexico-$VERSION.apk"
fi
mkdir -p dist
cp app/build/outputs/apk/release/app-release.apk "dist/$NOMBRE"
echo "Listo: dist/$NOMBRE"
