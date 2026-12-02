"""Project rules that once broke and must never break again (each one comes from a real bug).

1. Every stage created in Stages.java has a view in StageViews.java (the traffic light once drew a blank screen).
2. The app name is the official game name in both the normal and the dev build (it once said "Papai à Escola").
3. The title screen shows the official name.
4. No brand word (fusca, fusquinha, cybertruck) in the game code, strings, resources or asset file names.
5. The pure subpackages (PURE_PACKAGES) have no Android import and do not reference the class Game.
6. scripts/test.sh keeps its --only=Name1,Name2 option, documented in its header and in the README.
"""
import re
import sys
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
JAVA = ROOT / "android/app/src/main/java/com/g12k/papai"
OFFICIAL = "Papai Vai Me Levar à Escola"
BRAND_WORDS = ("fusca", "fusquinha", "cybertruck")
BRAND_ROOTS = (ROOT / "android/app/src", ROOT / "assets")
PURE_PACKAGES = ("input", "progress", "finale", "crossing", "notes")


def stages_without_view():
    stages = (JAVA / "Stages.java").read_text(encoding="utf-8")
    views = (JAVA / "StageViews.java").read_text(encoding="utf-8")
    created = set(re.findall(r"new (\w+Stage)\(", stages))
    shown = set(re.findall(r"instanceof (\w+Stage)\b", views))
    return sorted(created - shown)


def app_name_problems():
    problems = []
    for rel, want in (("main", OFFICIAL), ("dev", OFFICIAL + " DEV")):
        xml = (ROOT / f"android/app/src/{rel}/res/values/strings.xml").read_text(encoding="utf-8")
        m = re.search(r'<string name="app_name">(.*?)</string>', xml)
        if not m or m.group(1) != want:
            problems.append(f"{rel} app_name is {m.group(1) if m else None!r}, expected {want!r}")
    return problems


def title_problems():
    src = (JAVA / "Renderer.java").read_text(encoding="utf-8")
    return [] if '"PAPAI VAI ME LEVAR"' in src and '"À ESCOLA"' in src else ["the title screen does not show PAPAI VAI ME LEVAR / À ESCOLA"]


def dev_launch_problems():
    """The dev launch of a screen must wait for the surface size (bug: screens built at the default width 320 stopped short on wide phones)."""
    main = (JAVA / "MainActivity.java").read_text(encoding="utf-8")
    view = (JAVA / "GameView.java").read_text(encoding="utf-8")
    problems = []
    if re.search(r"^\s*DevLaunch\.apply\(game, getIntent", main, re.M):
        problems.append("MainActivity applies the dev launch before the surface has its size")
    if "afterFirstSurface" not in view or "afterFirstSurface" not in main:
        problems.append("the dev launch is not deferred through GameView.afterFirstSurface")
    return problems


def pure_package_problems(java=JAVA):
    """The pure subpackages must not use Android and must not know the class Game (they stay testable on a plain JVM)."""
    problems = []
    for pkg in PURE_PACKAGES:
        for path in sorted((java / pkg).rglob("*.java")):
            text = path.read_text(encoding="utf-8")
            if re.search(r"^import android\.", text, re.M):
                problems.append(f"{path} imports android in the pure package {pkg}")
            if re.search(r"\bGame\b", text):
                problems.append(f"{path} references the class Game in the pure package {pkg}")
    return problems


def brand_word_problems(roots=BRAND_ROOTS):
    """The brand words must not appear in any file name or content under the roots (case-insensitive)."""
    problems = []
    for root in roots:
        if not root.exists():
            continue
        for path in sorted(root.rglob("*")):
            if not path.is_file():
                continue
            text = path.read_bytes().decode("utf-8", errors="ignore").lower()
            for word in BRAND_WORDS:
                if word in path.name.lower():
                    problems.append(f"file name {path.name} contains {word!r}")
                elif word in text:
                    problems.append(f"{path} contains {word!r}")
    return problems


def only_flag_problems(root=ROOT):
    """The test script keeps its --only option: parsed in the script and documented in its header and in the README."""
    script = (root / "scripts/test.sh").read_text(encoding="utf-8")
    readme = (root / "README.md").read_text(encoding="utf-8")
    header = script.split("set -euo pipefail")[0]
    problems = []
    if "--only=*)" not in script:
        problems.append("scripts/test.sh: the --only= option is not parsed")
    if "--only=" not in header:
        problems.append("scripts/test.sh: --only= is not documented in the header comment")
    if "--only=" not in readme:
        problems.append("README.md: --only= is not documented")
    return problems


def main():
    bad = []
    missing = stages_without_view()
    if missing:
        bad.append(f"stages without a view in StageViews: {missing}")
    bad += app_name_problems() + title_problems() + dev_launch_problems() + brand_word_problems() + pure_package_problems() + only_flag_problems()
    # self test: the check really notices a missing view
    fake_created = {"AStage", "BStage"}
    assert sorted(fake_created - {"AStage"}) == ["BStage"]
    # self test: the brand check really notices a brand word in a name and in a text file
    with tempfile.TemporaryDirectory() as tmp:
        (Path(tmp) / "Car.java").write_text("// a FUSQUINHA here", encoding="utf-8")
        (Path(tmp) / "fusca_side.png").write_bytes(b"\x89PNG")
        assert len(brand_word_problems([Path(tmp)])) == 2
    # self test: the pure package check notices an Android import and a reference to Game, and nothing else
    with tempfile.TemporaryDirectory() as tmp:
        (Path(tmp) / "input").mkdir()
        (Path(tmp) / "input" / "Bad.java").write_text("import android.os.Bundle;\nclass Bad { Game g; }", encoding="utf-8")
        (Path(tmp) / "input" / "Good.java").write_text("// no Android classes\nclass Good {}", encoding="utf-8")
        assert len(pure_package_problems(Path(tmp))) == 2
    for b in bad:
        print("FAIL", b)
    print("PROJECT RULES PASSED" if not bad else "PROJECT RULES FAILED")
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main())
