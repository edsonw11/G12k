#!/usr/bin/env bash
# Runs the game-rule tests on a plain JVM (no Android, no emulator, no downloads).
# Compiles every rules file under the game package, subpackages included (the ones without Android classes),
# and runs every tests/*Test.java by its fully qualified name.
# Optional: --only=Name1,Name2 compiles everything as usual but runs only tests/Name1.java and tests/Name2.java,
# and skips the Python checks, e.g. bash scripts/test.sh --only=TaxiStageTest,ChapterTest
set -euo pipefail
cd "$(dirname "$0")/.."
only=""
for arg in "$@"; do
  case "$arg" in
    --only=*)
      only="${arg#--only=}"
      [[ -n "$only" ]] || { echo "--only needs at least one test name" >&2; exit 2; }
      ;;
    *) echo "unknown argument: $arg (the only option is --only=Name1,Name2)" >&2; exit 2 ;;
  esac
done
src=android/app/src/main/java/com/g12k/papai
out=build/test-classes
rm -rf "$out" && mkdir -p "$out"
rules=()
while IFS= read -r f; do
  if grep -q "^import android\." "$f" || [[ "$f" == *View.java || "$f" == *Views.java ]]; then continue; fi
  rules+=("$f")
done < <(find "$src" -name '*.java' | sort)
javac -d "$out" "${rules[@]}" tests/*.java
status=0
files=(tests/*Test.java)
if [[ -n "$only" ]]; then
  IFS=',' read -r -a names <<< "$only"
  files=()
  for n in "${names[@]}"; do
    [[ -f "tests/$n.java" ]] || { echo "no such test: tests/$n.java" >&2; exit 2; }
    files+=("tests/$n.java")
  done
else
  python3 tools/test_32bit_rules.py || status=1 # 32 BITS must change every sprite and every text
  python3 tools/test_render_audit.py || status=1 # the 16 / 32 bit screenshot check must tell the two looks apart
  python3 tools/test_big_font.py || status=1 # the big 32 bit font must be smooth, outlined on all sides and open
  python3 tools/test_bia_original.py || status=1 # Bia must not use the colors of the old superhero costume
  python3 tools/test_project_rules.py || status=1 # every stage has a view, the app and title names are official
  python3 tools/test_no_hardcoded_pt.py || status=1 # no new Portuguese text hard-coded in the game code (a ratchet per file)
fi
for t in "${files[@]}"; do
  name=$(basename "$t" .java)
  timeout 60 java -cp "$out" "com.g12k.papai.$name" || {
    if [ $? -eq 124 ]; then echo "TIMEOUT: $name did not finish in 60 s"; fi
    status=1
  }
done
exit $status
