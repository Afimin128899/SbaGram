#!/usr/bin/env bash
set -euo pipefail

if [[ $# != 1 || ! -f "$1/TMessagesProj/build.gradle" ]]; then
    echo "Usage: $0 /path/to/Telegram" >&2
    exit 2
fi

project_root="$(cd -- "$(dirname -- "$0")/.." && pwd)"
telegram_root="$(cd -- "$1" && pwd)"
output="$telegram_root/TMessagesProj/src/main/jniLibs"
cd -- "$project_root/rust"
cargo ndk -t arm64-v8a --platform 23 -o "$output" build --release
test -s "$output/arm64-v8a/libmargygram_core.so"
