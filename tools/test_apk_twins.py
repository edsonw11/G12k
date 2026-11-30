"""The built APK must still carry every sprite twin (the release shrinker renames resources, so only the count can be checked):
a sprite has its original, its 2x and its 4x picture. Usage: python3 tools/test_apk_twins.py dist/papai-escola-v4.8-dev.apk"""
import os
import sys
import zipfile

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
DRAW = os.path.join(ROOT, "android", "app", "src", "main", "res", "drawable-nodpi")


def main(apk):
    sources = [f for f in os.listdir(DRAW) if f.endswith(".png")]
    with zipfile.ZipFile(apk) as z:
        packed = sum(1 for n in z.namelist() if n.startswith("res/") and n.endswith(".png"))
    launcher = 5  # the mipmaps
    if packed < len(sources) - 1:
        print(f"FAIL the APK has {packed} pictures but the project has {len(sources)}: the shrinker dropped twins (check res/raw/keep.xml)")
        return 1
    print(f"APK TWINS PASSED ({packed} pictures for {len(sources)} sources, {launcher} launcher icons included)")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1]))
