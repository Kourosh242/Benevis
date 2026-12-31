#!/usr/bin/env bash
# Downloads the speech model files and the VAD model, verifies SHA-256 for each, and places them in
# the app assets. Every file is pinned in native/versions.env; nothing is used unless it matches.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
# shellcheck source=../native/versions.env
source "$ROOT/native/versions.env"

CACHE="$ROOT/build/model-cache"
DEST="$ROOT/app/src/main/assets/models"
mkdir -p "$CACHE" "$DEST/rizeh"

if [ -z "${RIZEH_TOKENS_SHA256:-}" ]; then
  # tokens.txt has no pinned hash yet. Download it from the pinned revision only so its SHA-256
  # can be reported; it is NOT installed. The hash must be checked and pinned in versions.env.
  curl -fL --retry 3 -o "$CACHE/rizeh-tokens.txt.unpinned" "$RIZEH_BASE_URL/tokens.txt"
  echo "tokens.txt at revision $RIZEH_REVISION has SHA-256: $(sha256sum "$CACHE/rizeh-tokens.txt.unpinned" | cut -d' ' -f1)"
  echo "::error::RIZEH_TOKENS_SHA256 is not pinned in native/versions.env; refusing to use tokens.txt."
  exit 1
fi

fetch() {
  local url="$1" out="$2" sha="$3"
  if [ -z "$sha" ]; then
    echo "::error::No SHA-256 pinned for $(basename "$out") in native/versions.env; refusing to use it."
    exit 1
  fi
  # A cached file from another revision (or a damaged one) is downloaded again.
  if [ -f "$out" ] && ! echo "$sha  $out" | sha256sum -c - >/dev/null 2>&1; then
    rm -f "$out"
  fi
  if [ ! -f "$out" ]; then
    curl -fL --retry 3 -o "$out.part" "$url"
    mv "$out.part" "$out"
  fi
  echo "$sha  $out" | sha256sum -c -
}

fetch "$RIZEH_BASE_URL/encoder.int8.onnx" "$CACHE/rizeh-encoder.int8.onnx" "$RIZEH_ENCODER_SHA256"
fetch "$RIZEH_BASE_URL/decoder.int8.onnx" "$CACHE/rizeh-decoder.int8.onnx" "$RIZEH_DECODER_SHA256"
fetch "$RIZEH_BASE_URL/joiner.int8.onnx"  "$CACHE/rizeh-joiner.int8.onnx"  "$RIZEH_JOINER_SHA256"
fetch "$RIZEH_BASE_URL/tokens.txt"        "$CACHE/rizeh-tokens.txt"        "$RIZEH_TOKENS_SHA256"

cp "$CACHE/rizeh-encoder.int8.onnx" "$DEST/rizeh/encoder.int8.onnx"
cp "$CACHE/rizeh-decoder.int8.onnx" "$DEST/rizeh/decoder.int8.onnx"
cp "$CACHE/rizeh-joiner.int8.onnx"  "$DEST/rizeh/joiner.int8.onnx"
cp "$CACHE/rizeh-tokens.txt"        "$DEST/rizeh/tokens.txt"

fetch "$VAD_URL" "$CACHE/$VAD_MODEL" "$VAD_SHA256"
cp "$CACHE/$VAD_MODEL" "$DEST/$VAD_MODEL"

ls -l "$DEST" "$DEST/rizeh"
