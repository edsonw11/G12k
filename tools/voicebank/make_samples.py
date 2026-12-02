"""Generate Piper TTS voice samples (mono 22 kHz WAV) for listening tests.

Usage: python3 -I make_samples.py <piper_executable> <voices_dir> <out_dir>
Each voice gets 3 samples with the same sentences. Prints realtime factors.
"""
import subprocess
import sys
import time
import wave
from pathlib import Path

# (voice model name, speaker id or None, language)
VOICES = [
    ("en_US-joe-medium", None, "en"),
    ("en_US-kristin-medium", None, "en"),
    ("en_GB-alba-medium", None, "en"),
    ("es_ES-davefx-medium", None, "es"),
    ("es_ES-sharvard-medium", 1, "es"),  # speaker 1 is the female voice
]

LINES = {
    "en": [
        "Hello! Let's go to school. Say it with me: apple!",
        "Great job! You did it!",
        "Hello! Let's go to school. Say it with me: apple!",
    ],
    "es": [
        "Hola! Vamos a la escuela. Repite conmigo: manzana!",
        "Muy bien! Lo lograste!",
        "Hola! Vamos a la escuela. Repite conmigo: manzana!",
    ],
}


def main():
    piper_exe, voices_dir, out_dir = (Path(a) for a in sys.argv[1:4])
    out_dir.mkdir(parents=True, exist_ok=True)
    for name, speaker, lang in VOICES:
        for n, text in enumerate(LINES[lang], start=1):
            out = out_dir / f"{name}_{n}.wav"
            cmd = [str(piper_exe), "--model", str(voices_dir / f"{name}.onnx"),
                   "--output_file", str(out)]
            if speaker is not None:
                cmd += ["--speaker", str(speaker)]
            start = time.time()
            subprocess.run(cmd, input=text.encode(), check=True, capture_output=True)
            elapsed = time.time() - start
            with wave.open(str(out)) as w:
                dur = w.getnframes() / w.getframerate()
                rate = w.getframerate()
            print(f"{out.name}: {out.stat().st_size} bytes, {dur:.2f}s audio, "
                  f"{rate} Hz, realtime x{dur / elapsed:.1f}")


if __name__ == "__main__":
    main()
