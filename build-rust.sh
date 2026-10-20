#!/usr/bin/env bash
# Cross-compiles the Rust core for Android and drops the .so files into jniLibs.
# Needs: rustup targets aarch64-linux-android armv7-linux-androideabi x86_64-linux-android, and the Android NDK.
set -euo pipefail
cd "$(dirname "$0")"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
NDK="${ANDROID_NDK_HOME:-$(ls -d "$SDK"/ndk/* | sort -V | tail -1)}"
HOST=$(ls "$NDK/toolchains/llvm/prebuilt" | head -1)
BIN="$NDK/toolchains/llvm/prebuilt/$HOST/bin"
API=26
OUT=app/src/main/jniLibs
build() { # target abi clang-prefix
  local t=$1 abi=$2 cc="$BIN/$3$API-clang"
  local up=$(echo "$t" | tr 'a-z-' 'A-Z_')
  env "CARGO_TARGET_${up}_LINKER=$cc" "CC_${t//-/_}=$cc" "AR_${t//-/_}=$BIN/llvm-ar" \
    cargo build --release --target "$t" --manifest-path rust/cuki_core/Cargo.toml
  mkdir -p "$OUT/$abi"
  cp "rust/cuki_core/target/$t/release/libcuki_core.so" "$OUT/$abi/"
}
build aarch64-linux-android arm64-v8a aarch64-linux-android
build armv7-linux-androideabi armeabi-v7a armv7a-linux-androideabi
build x86_64-linux-android x86_64 x86_64-linux-android
ls -la "$OUT"/*
