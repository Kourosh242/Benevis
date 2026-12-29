#!/usr/bin/env bash
# Usage: check-native.sh <dir-with-so-files> <abi>
# Fails if a required library is missing, if espeak appears, or (arm64) if a LOAD segment is under 16 KB.
set -euo pipefail
DIR="$1"
ABI="$2"

for lib in libsherpa-onnx-jni.so libonnxruntime.so; do
  if [ ! -f "$DIR/$lib" ]; then
    echo "::error::missing $DIR/$lib"; exit 1
  fi
done

for f in "$DIR"/*.so; do
  if grep -a -q -i 'espeak' "$f"; then
    echo "::error::espeak reference found in $f (TTS must be OFF)"; exit 1
  fi
done
echo "OK: no espeak references in $ABI libraries"

if [ "$ABI" = "arm64-v8a" ]; then
  for f in "$DIR"/*.so; do
    while read -r align; do
      if ! python3 -c "import sys; sys.exit(0 if int(sys.argv[1], 16) >= 0x4000 else 1)" "$align"; then
        echo "::error::$f has LOAD alignment $align (need >= 0x4000)"; exit 1
      fi
    done < <(readelf -lW "$f" | awk '$1=="LOAD"{print $NF}')
    echo "OK: 16 KB alignment in $(basename "$f")"
  done
fi
