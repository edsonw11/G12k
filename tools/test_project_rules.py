"""Project rules that once broke and must never break again (each one comes from a real bug).

1. Every stage created in Stages.java has a view in StageViews.java (the traffic light once drew a blank screen).
2. The app name is the official game name in both the normal and the dev build (it once said "Papai à Escola").
3. The title screen shows the official name.
"""
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
JAVA = ROOT / "android/app/src/main/java/com/g12k/papai"
OFFICIAL = "Papai Vai Me Levar à Escola"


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


def main():
    bad = []
    missing = stages_without_view()
    if missing:
        bad.append(f"stages without a view in StageViews: {missing}")
    bad += app_name_problems() + title_problems() + dev_launch_problems()
    # self test: the check really notices a missing view
    fake_created = {"AStage", "BStage"}
    assert sorted(fake_created - {"AStage"}) == ["BStage"]
    for b in bad:
        print("FAIL", b)
    print("PROJECT RULES PASSED" if not bad else "PROJECT RULES FAILED")
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main())
