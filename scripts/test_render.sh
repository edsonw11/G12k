#!/usr/bin/env bash
# Visits every screen of the -dev build in 16 and 32 bits on an emulator and checks that the look matches the mode.
#   bash scripts/test_render.sh             all screens, both modes (about 10 minutes)
#   bash scripts/test_render.sh --quick     a short list of screens (about 2 minutes)
#   bash scripts/test_render.sh --only=bonus:5,pick --modes=32
# Starts the emulator when none is running and stops it at the end (it loads the CPU); does not build: run build-apk.sh before.
set -uo pipefail
cd "$(dirname "$0")/.."
ADB="${ADB:-$HOME/Android/Sdk/platform-tools/adb}"
export ADB
started=0
if ! "$ADB" get-state 2>/dev/null | grep -q device; then
  echo "==> starting the emulator"
  nohup "$HOME/Android/Sdk/emulator/emulator" -avd everfox_35 -no-window -gpu swiftshader_indirect -no-audio -no-snapshot-save >/tmp/emu.log 2>&1 &
  started=1
fi
"$ADB" wait-for-device
until [ "$("$ADB" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ]; do sleep 3; done
# A slow emulator pops "app isn't responding" boxes over the game: hide them and let the launcher settle
"$ADB" shell settings put global hide_error_dialogs 1 >/dev/null 2>&1 || true
sleep 20
apk=$(ls -t dist/*-dev.apk | head -1)
python3 tools/test_apk_twins.py "$apk" || exit 1
echo "==> installing $apk"
"$ADB" install -r "$apk" >/dev/null
status=0
(cd tools && python3 test_render_modes.py "$@") || status=1
if [ "$started" = 1 ]; then "$ADB" emu kill >/dev/null 2>&1 || true; fi
exit $status
