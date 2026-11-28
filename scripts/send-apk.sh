#!/usr/bin/env bash
# Builds the APKs (the full log shows in the terminal) and sends dist/papai-escola-v<version>.apk and -dev.apk to Telegram
# (same bot and .env as FINANCE-GOAL-1300K).
#   bash scripts/send-apk.sh             builds, shows the chat and the caption, asks [y/N], then sends
#   bash scripts/send-apk.sh --no-build  sends the APK already in dist/ without building
#   bash scripts/send-apk.sh --dry-run   builds and shows what would be sent, sends nothing
#   bash scripts/send-apk.sh --chat NAME --note "text"
set -euo pipefail
cd "$(dirname "$0")/.."
build=1
args=()
for a in "$@"; do
  if [ "$a" = "--no-build" ]; then build=0; else args+=("$a"); fi
done
if [ "$build" = 1 ]; then
  echo "==> building the APK"
  bash scripts/build-apk.sh
fi
version=$(sed -n "s/^def gameVersionName = '\(.*\)'/\1/p" android/app/build.gradle)
for apk in "$(pwd)/dist/papai-escola-v${version}.apk" "$(pwd)/dist/papai-escola-v${version}-dev.apk"; do
  [ -f "$apk" ] || { echo "ERROR: $apk not found" >&2; exit 1; }
  echo "==> sending $apk"
  node tools/send-apk.mjs --file "$apk" "${args[@]+"${args[@]}"}"
done
