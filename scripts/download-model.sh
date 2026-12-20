#!/usr/bin/env bash
set -euo pipefail

MODEL_NAME="vosk-model-small-en-us-0.15"
MODEL_URL="https://alphacephei.com/vosk/models/${MODEL_NAME}.zip"
DEST_DIR="app/src/main/assets/model-en-us"

if [ -f "${DEST_DIR}/uuid" ]; then
  echo "Vosk model already present at ${DEST_DIR}"
  exit 0
fi

TMP_ZIP="$(mktemp /tmp/vosk-model.XXXXXX.zip)"
TMP_DIR="$(mktemp -d /tmp/vosk-extract.XXXXXX)"
trap 'rm -rf "${TMP_ZIP}" "${TMP_DIR}"' EXIT

echo "Downloading ${MODEL_NAME} (~40 MB) from Alpha Cephei..."
curl -fSL "${MODEL_URL}" -o "${TMP_ZIP}"

echo "Extracting into ${DEST_DIR}..."
unzip -q -o "${TMP_ZIP}" -d "${TMP_DIR}"
mkdir -p "app/src/main/assets"
rm -rf "${DEST_DIR}"
mv "${TMP_DIR}/${MODEL_NAME}" "${DEST_DIR}"
echo "${MODEL_NAME}-v1" > "${DEST_DIR}/uuid"

echo "Done! Model ready at ${DEST_DIR}"
