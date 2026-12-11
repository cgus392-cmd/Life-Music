#!/usr/bin/env bash
# Baja el AAR de sherpa-onnx (voz HD de Nova) a app/libs/ si no esta.
#
# El AAR pesa ~39 MB y vive fuera de Git (ver docs/versiones/2.0/PARA-RETOMAR.md).
# Sin el, Gradle no compila la app. El CI lo baja con este script, y en un PC
# nuevo sirve igual: ./scripts/descargar-sherpa-onnx.sh
#
# Se comprueba el sha256 para que nunca entre a la app un archivo distinto al
# que se reviso. Si se cambia de version, hay que cambiar VERSION, SHA256 y la
# linea implementation(files(...)) de app/build.gradle.kts.
set -euo pipefail

VERSION="1.13.8"
SHA256="b22c3fc1b6a45666d28892bb2f7694beeb77a8362d7ebd77c1a5431ec9435471"
NOMBRE="sherpa-onnx-static-link-onnxruntime-${VERSION}.aar"
URL="https://github.com/k2-fsa/sherpa-onnx/releases/download/v${VERSION}/${NOMBRE}"

RAIZ="$(cd "$(dirname "$0")/.." && pwd)"
DESTINO="${RAIZ}/app/libs/${NOMBRE}"

comprobar() {
  echo "${SHA256}  $1" | sha256sum --check --status
}

if [ -f "${DESTINO}" ] && comprobar "${DESTINO}"; then
  echo "sherpa-onnx ${VERSION} ya esta en app/libs."
  exit 0
fi

mkdir -p "$(dirname "${DESTINO}")"
TEMPORAL="$(mktemp)"
trap 'rm -f "${TEMPORAL}"' EXIT

echo "Bajando ${URL}"
curl --fail --location --silent --show-error --retry 3 -o "${TEMPORAL}" "${URL}"

if ! comprobar "${TEMPORAL}"; then
  echo "El sha256 del AAR no coincide con ${SHA256}. No se usa." >&2
  exit 1
fi

mv "${TEMPORAL}" "${DESTINO}"
trap - EXIT
echo "sherpa-onnx ${VERSION} listo en app/libs."
