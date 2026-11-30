#!/usr/bin/env bash
# Screenshots of the 32 BITS look on a running emulator (landscape 2400x1080): TITLE, PICK and a bonus screen.
#   bash scripts/shot32.sh [apk]     installs the dev APK (default: the newest dist/*-dev.apk), clears its data
#                                    (so it starts in 16 BITS), taps the 32 BITS chip and saves
#                                    dist/preview/title32.png, pick32.png, bonus32.png
# Tap positions: 1 game pixel = 6 screen pixels (180 virtual pixels over 1080), so the chips are at
# 32,13 (32 BITS), 32,57 (MENU) and the first bonus of the validation menu is at 101,51.
# Assumes no camera cutout (safeL = 0); with a cutout, add it to the X of the two chips.
set -euo pipefail
cd "$(dirname "$0")/.."
ADB="${ADB:-$HOME/Android/Sdk/platform-tools/adb}"
PKG=com.g12k.papaiescola.dev
APK="${1:-$(ls -t dist/*-dev.apk | head -1)}"
OUT=dist/preview
S=6 # screen pixels per game pixel
mkdir -p "$OUT"

tap() { "$ADB" shell input tap "$(( $1 * S ))" "$(( $2 * S ))"; }
shot() { "$ADB" exec-out screencap -p > "$OUT/$1.png"; echo "saved $OUT/$1.png"; }
launch() { "$ADB" shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 3; }

"$ADB" get-state >/dev/null
"$ADB" install -r "$APK" >/dev/null
"$ADB" shell pm clear "$PKG" >/dev/null   # a fresh start is 16 BITS
launch

tap 32 13; sleep 1                         # 32 BITS chip
shot title32
tap 200 90; sleep 1                        # any tap on the title opens the picker
shot pick32

"$ADB" shell input keyevent KEYCODE_HOME; sleep 1   # going home pauses the app: the 32 BITS choice is saved
"$ADB" shell am force-stop "$PKG"
launch
tap 32 57; sleep 1                         # MENU chip (dev build): the validation menu
tap 101 51; sleep 2.5                      # the first bonus of the list, after its transition
shot bonus32
echo "done: check that the people, the cat and the shapes have round edges, no big square pixels"
