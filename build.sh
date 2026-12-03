#!/bin/sh
# Compila el APK dentro de Docker. Uso: ./build.sh   (o ./build.sh --personal para incluir temas privados)
set -e
cd "$(dirname "$0")"
PERSONAL=0
[ "$1" = "--personal" ] && PERSONAL=1
docker build -t launcher-anual-builder docker
# Volúmenes: caché de Gradle (descargas) y llave de firma de prueba (para poder actualizar la app).
docker run --rm -e PERSONAL=$PERSONAL -v "$PWD:/proyecto" -v launcher-anual-gradle:/root/.gradle -v launcher-anual-android:/root/.android launcher-anual-builder
