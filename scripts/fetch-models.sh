#!/usr/bin/env bash
# Downloads the speech model and VAD model, verifies SHA-256, and places the files in app assets.
# Only model.int8.onnx and tokens.txt are taken from the archive.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
# shellcheck source=../native/versions.env
source "$ROOT/native/versions.env"

CACHE="$ROOT/build/model-cache"
DEST="$ROOT/app/src/main/assets/models"
mkdir -p "$CACHE" "$DEST/rizeh"

fetch() {
  local url="$1" out="$2" sha="$3"
  if [ ! -f "$out" ]; then
    curl -fL --retry 3 -o "$out.part" "$url"
    mv "$out.part" "$out"
  fi
  echo "$sha  $out" | sha256sum -c -
}

fetch "$MODEL_ARCHIVE_URL" "$CACHE/$MODEL_ARCHIVE" "$MODEL_ARCHIVE_SHA256"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
tar -xjf "$CACHE/$MODEL_ARCHIVE" -C "$TMP"
MODEL_SRC="$(find "$TMP" -name model.int8.onnx -print -quit)"
TOKENS_SRC="$(find "$TMP" -name tokens.txt -print -quit)"
if [ -z "$MODEL_SRC" ] || [ -z "$TOKENS_SRC" ]; then
  echo "unexpected archive layout"; exit 1
fi
cp "$MODEL_SRC" "$DEST/rizeh/model.int8.onnx"
cp "$TOKENS_SRC" "$DEST/rizeh/tokens.txt"

fetch "$VAD_URL" "$CACHE/$VAD_MODEL" "$VAD_SHA256"
cp "$CACHE/$VAD_MODEL" "$DEST/$VAD_MODEL"

ls -l "$DEST" "$DEST/rizeh"
