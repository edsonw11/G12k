"""Ratchet: no new Portuguese UI or speech text hard-coded in the game code.

The game text lives in the lines files (android/app/src/main/assets/lines). A string literal in the game code that looks
like Portuguese (an accented letter, or one of the upper case words of the Portuguese inventory in
docs/audit/raw/17_phase1_causes.md section 4) counts against its file. BASELINE holds the count of every file now.
The check fails only when a file has MORE such literals than its baseline, so no new Portuguese is added silently,
and every literal moved to the lines files lowers the baseline of its file.
"""
import re
import sys
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
JAVA = ROOT / "android/app/src/main/java/com/g12k/papai"
# the dev tools, the notes screens and the audio panel are not the game screens
SKIPPED_STEMS = ("DevMenu", "DevPanel", "DevNotes", "AudioPanel", "LinesPanel", "NotesPanel", "NoteEditorActivity")
SKIPPED_PACKAGES = ("notes",)
ACCENTED = re.compile("[ÀÁÂÃÉÊÍÓÔÕÚÇàáâãéêíóôõúç]")
PT_WORDS = re.compile(
    r"\b(PALAVRA|COMPLETA|COMPLETOU|TUDO|MUITO|BEM|FOTOS|ESTRELA|ENTRAR|ESCOLA|ESCOLAR|SUBIR|PULAR|DESCER|CUIDADO"
    r"|PARABENS|TOQUE|SIM|NAO|TCHIBUM|DONA|PASSEANDO|AAAH|HIHI|UPA|FRESQUINHO|QUE|FRUTAS|PADARIA|FLORES|SORVETE"
    r"|LIVROS|ULTRAPASSE|ACORDAR|MANHA|RUA|AULA|ALMOCO|NOITE|BAIRRO|FAZENDA|PRAIA|CIDADE|GRANDE|ESPACO|SEMAFORO"
    r"|VILAO|FESTA|BOM|DIA|BOLA|CASA|PAPAI|MAMAE|FASE|VOCE)\b"
)
QUOTED = re.compile(r'"((?:[^"\\]|\\.)*)"')
# literals per file measured on the code now (paths relative to the papai package, only files with some)
BASELINE = {
    "BoatStage.java": 1,
    "BoatStageView.java": 1,
    "BossArt.java": 1,
    "BossStage.java": 2,
    "BottleStageArt.java": 3,
    "BridgeStage.java": 3,
    "CarPuzzleBonus.java": 1,
    "Chapter.java": 24,
    "CityRideStage.java": 4,
    "ClearCardView.java": 3,
    "Companions.java": 5,
    "DiveCombat.java": 2,
    "DiveCombatArt.java": 2,
    "DiveStage.java": 1,
    "DressBonus.java": 2,
    "Drive.java": 6,
    "DriveRenderer.java": 2,
    "FarmRideStage.java": 3,
    "FinaleStage.java": 1,
    "FinaleStageView.java": 6,
    "FineStage.java": 2,
    "FineStageView.java": 1,
    "FlightStage.java": 1,
    "Landmarks.java": 15,
    "LettersBonus.java": 6,
    "MapView.java": 3,
    "MathBonus.java": 1,
    "MealBonus.java": 7,
    "MonsterStage.java": 2,
    "MoonStage.java": 2,
    "MoonStageView.java": 2,
    "NumbersBonus.java": 4,
    "PixelFont.java": 1,
    "PrankKind.java": 4,
    "Pranks.java": 1,
    "Renderer.java": 14,
    "SkateRide.java": 3,
    "SleepBonus.java": 2,
    "SpaceStage.java": 2,
    "Stages.java": 8,
    "TaxiArt.java": 1,
    "TaxiStage.java": 5,
    "TrafficLightArt.java": 2,
    "TrafficLightStage.java": 1,
    "TrafficLightStageView.java": 6,
    "WakeBonus.java": 2,
    "Weather.java": 4,
    "WordPicker.java": 8,
    "Words.java": 25,
    "finale/CreditsCast.java": 6,
}


def is_skipped(path, java=JAVA):
    rel = path.relative_to(java)
    if len(rel.parts) > 1 and rel.parts[0] in SKIPPED_PACKAGES:
        return True
    return path.stem.startswith(SKIPPED_STEMS)


def looks_portuguese(literal):
    return bool(ACCENTED.search(literal) or PT_WORDS.search(literal))


def literals(text):
    """The quoted strings of the code lines; whole comment lines and trailing // comments are left out."""
    found = []
    for line in text.split("\n"):
        stripped = line.strip()
        if stripped.startswith(("//", "/*", "*")):
            continue
        code = re.sub(r'//(?=[^"]*$).*', "", line)
        found += [m.group(1) for m in QUOTED.finditer(code)]
    return found


def count_per_file(java=JAVA):
    counts = {}
    for path in sorted(java.rglob("*.java")):
        if is_skipped(path, java):
            continue
        n = sum(1 for lit in literals(path.read_text(encoding="utf-8")) if looks_portuguese(lit))
        if n:
            counts[path.relative_to(java).as_posix()] = n
    return counts


def ratchet_problems(counts, baseline=BASELINE):
    return [
        f"{name} has {n} Portuguese literals, the baseline allows {baseline.get(name, 0)}"
        for name, n in sorted(counts.items())
        if n > baseline.get(name, 0)
    ]


def lower_hints(counts, baseline=BASELINE):
    return [
        f"{name} has {counts.get(name, 0)} now, lower its baseline from {want}"
        for name, want in sorted(baseline.items())
        if counts.get(name, 0) < want
    ]


def main():
    counts = count_per_file()
    bad = ratchet_problems(counts)
    # self test: accented and listed words in a literal count, English and comments do not
    flags = [looks_portuguese(x) for x in literals('String a = "MUITO BEM!";\n// "ESCOLA"\nString b = "Hello";\nString c = "NÃO";')]
    assert flags == [True, False, True], flags
    # self test: the ratchet fails only above the baseline, and a new file counts from zero
    assert ratchet_problems({"A.java": 3}, {"A.java": 2}) == ["A.java has 3 Portuguese literals, the baseline allows 2"]
    assert ratchet_problems({"A.java": 2}, {"A.java": 2}) == []
    assert ratchet_problems({"B.java": 1}, {"A.java": 2}) == ["B.java has 1 Portuguese literals, the baseline allows 0"]
    # self test: dev, notes and audio files are skipped, the game files count
    with tempfile.TemporaryDirectory() as tmp:
        java = Path(tmp)
        (java / "notes").mkdir()
        (java / "Renderer.java").write_text('class R { String s = "MUITO"; }', encoding="utf-8")
        (java / "DevMenu.java").write_text('class D { String s = "MUITO"; }', encoding="utf-8")
        (java / "notes" / "Note.java").write_text('class N { String s = "MUITO"; }', encoding="utf-8")
        assert count_per_file(java) == {"Renderer.java": 1}, count_per_file(java)
    for b in bad:
        print("FAIL", b)
    for h in lower_hints(counts):
        print("NOTE", h)
    print("PORTUGUESE LITERALS PASSED" if not bad else "PORTUGUESE LITERALS FAILED")
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main())
