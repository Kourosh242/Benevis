#!/usr/bin/env bash
# Builds sherpa-onnx (JNI) and ONNX Runtime for one ABI.
# Usage: ANDROID_NDK=/path/to/ndk scripts/build-native.sh armeabi-v7a|arm64-v8a
# Output: native-out/<abi>/libsherpa-onnx-jni.so and libonnxruntime.so
set -euo pipefail

ABI="${1:?usage: build-native.sh armeabi-v7a|arm64-v8a}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
# shellcheck source=../native/versions.env
source "$ROOT/native/versions.env"
: "${ANDROID_NDK:?set ANDROID_NDK to the NDK directory}"

case "$ABI" in
  arm64-v8a)   SCRIPT=build-android-arm64-v8a.sh; BUILD_DIR=build-android-arm64-v8a ;;
  armeabi-v7a) SCRIPT=build-android-armv7-eabi.sh; BUILD_DIR=build-android-armv7-eabi ;;
  *) echo "unsupported ABI: $ABI"; exit 1 ;;
esac

WORK="$ROOT/build/native"
mkdir -p "$WORK"

# 1. ONNX Runtime: download once, verify the checksum, extract for the sherpa script.
ZIP="$WORK/onnxruntime-android-$ORT_VERSION.zip"
if [ ! -f "$ZIP" ]; then
  curl -fL --retry 3 -o "$ZIP.part" "$ORT_ZIP_URL"
  mv "$ZIP.part" "$ZIP"
fi
echo "$ORT_ZIP_SHA256  $ZIP" | sha256sum -c -
ORT_ROOT="$WORK/ort-$ORT_VERSION"
rm -rf "$ORT_ROOT"
mkdir -p "$ORT_ROOT"
unzip -q "$ZIP" -d "$ORT_ROOT"

# 2. sherpa-onnx source at the pinned commit.
SRC="$WORK/sherpa-onnx"
if [ ! -d "$SRC/.git" ]; then
  git clone --depth 1 --branch "$SHERPA_ONNX_TAG" https://github.com/k2-fsa/sherpa-onnx.git "$SRC"
fi
ACTUAL="$(git -C "$SRC" rev-parse 'HEAD^{commit}')"
if [ "$ACTUAL" != "$SHERPA_ONNX_COMMIT" ]; then
  echo "sherpa-onnx commit mismatch: got $ACTUAL, expected $SHERPA_ONNX_COMMIT"
  exit 1
fi

# 3. Build. TTS must stay OFF: the TTS build links espeak-ng (GPL-3.0).
cd "$SRC"
export SHERPA_ONNX_ONNXRUNTIME_ROOT="$ORT_ROOT"
export SHERPA_ONNX_ENABLE_TTS=OFF
export SHERPA_ONNX_ENABLE_JNI=ON
export SHERPA_ONNX_ENABLE_C_API=OFF
export SHERPA_ONNX_ENABLE_BINARY=OFF
export SHERPA_ONNX_ENABLE_SPEAKER_DIARIZATION=OFF
export BUILD_SHARED_LIBS=ON
bash "$SCRIPT"

# 4. Collect the two libraries the app needs.
OUT="$ROOT/native-out/$ABI"
rm -rf "$OUT"
mkdir -p "$OUT"
cp "$SRC/$BUILD_DIR/install/lib/libsherpa-onnx-jni.so" "$OUT/"
cp "$SRC/$BUILD_DIR/install/lib/libonnxruntime.so" "$OUT/"
ls -l "$OUT"
