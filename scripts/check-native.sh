#!/usr/bin/env bash
# Usage: check-native.sh <dir-with-so-files> <abi>
# Fails if a required library is missing, if an espeak SYMBOL is present (TTS must be off),
# or (arm64-v8a only) if a LOAD segment is aligned below 16 KB.
set -euo pipefail
DIR="$1"
ABI="$2"

for lib in libsherpa-onnx-jni.so libonnxruntime.so; do
  if [ ! -f "$DIR/$lib" ]; then
    echo "::error::missing $DIR/$lib"; exit 1
  fi
done

shopt -s nullglob
SOS=("$DIR"/*.so)
if [ "${#SOS[@]}" -eq 0 ]; then echo "::error::no .so files in $DIR"; exit 1; fi

for f in "${SOS[@]}"; do
  # Symbol tables (defined and undefined). Plain strings do not count as symbols.
  # No "grep -q" here: with pipefail, early exit can hide a match.
  symbols="$(readelf -sW "$f" | grep -i 'espeak' || true)"
  if [ -n "$symbols" ]; then
    echo "::error::espeak symbols in $(basename "$f") (TTS must be OFF):"
    echo "$symbols" | head -n 20
    exit 1
  fi
  count="$(grep -a -c -i 'espeak' "$f" || true)"
  echo "info: $(basename "$f"): no espeak symbols (plain-text matches: ${count})"
done
echo "OK: no espeak symbols in $ABI libraries"

if [ "$ABI" = "arm64-v8a" ]; then
  for f in "${SOS[@]}"; do
    while read -r align; do
      if ! python3 -c "import sys; sys.exit(0 if int(sys.argv[1], 16) >= 0x4000 else 1)" "$align"; then
        echo "::error::$(basename "$f") has LOAD alignment $align (need >= 0x4000)"; exit 1
      fi
    done < <(readelf -lW "$f" | awk '$1=="LOAD"{print $NF}')
    echo "OK: 16 KB alignment in $(basename "$f")"
  done
fi
