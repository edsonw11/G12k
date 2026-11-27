#!/usr/bin/env bash
# Builds the installable APK into dist/.
#   bash scripts/build-apk.sh     assets -> rule tests -> release APK -> dist/papai-escola-v<version>.apk
set -euo pipefail
cd "$(dirname "$0")/.."
if [ -z "${ANDROID_HOME:-}" ] && [ -d "$HOME/Android/Sdk/platforms" ]; then export ANDROID_HOME="$HOME/Android/Sdk"; fi
[ -d "${ANDROID_HOME:-/nonexistent}/platforms" ] || { echo "ERROR: ANDROID_HOME is not an Android SDK" >&2; exit 1; }
python3 tools/gen_assets.py
python3 tools/gen_hd.py
bash scripts/test.sh
(cd android && ./gradlew --no-daemon -q assembleRelease)
version=$(sed -n "s/^def gameVersionName = '\(.*\)'/\1/p" android/app/build.gradle)
mkdir -p dist
out="dist/papai-escola-v${version}.apk"
cp android/app/build/outputs/apk/release/app-release.apk "$out"
echo "APK: $out ($(du -h "$out" | cut -f1))"
