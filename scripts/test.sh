#!/usr/bin/env bash
# Runs the game-rule tests on a plain JVM (no Android, no emulator, no downloads).
# Compiles every rules file (the ones without Android classes) and runs every tests/*Test.java.
set -euo pipefail
cd "$(dirname "$0")/.."
src=android/app/src/main/java/com/g12k/papai
out=build/test-classes
rm -rf "$out" && mkdir -p "$out"
rules=()
for f in "$src"/*.java; do
  grep -q "^import android\." "$f" || [[ "$f" == *View.java || "$f" == *Views.java ]] && continue
  rules+=("$f")
done
javac -d "$out" "${rules[@]}" tests/*.java
status=0
python3 tools/test_32bit_rules.py || status=1 # 32 BITS must change every sprite and every text
python3 tools/test_render_audit.py || status=1 # the 16 / 32 bit screenshot check must tell the two looks apart
for t in tests/*Test.java; do
  name=$(basename "$t" .java)
  java -cp "$out" "com.g12k.papai.$name" || status=1
done
exit $status
