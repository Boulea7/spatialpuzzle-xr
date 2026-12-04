#!/usr/bin/env python3
"""Generate the original completion arpeggio for SpatialPuzzle (WP9).

Reproducibility
---------------
The completion cue is a short five-note ascending arpeggio (~1.2 s) synthesized
with the Python standard library only (``wave`` + ``math`` + ``random``).
Every note, envelope and the tiny seeded attack transient come from the fixed
seed ``SEED = 20261204``; running this script twice writes a byte-for-byte
equivalent 16-bit mono PCM WAV (the ``wave`` header contains no timestamps).

Run (isolated mode, stdlib only):

    python3 -I tools/gen_puzzle_audio.py

Output:

    app/src/main/assets/audio/complete_arpeggio.wav

The cue is original to this project and released under the MIT License
(Copyright (c) 2026 Boulea7), together with the product code. It is the
``AudioCue.COMPLETE`` layer played once when a puzzle reaches COMPLETED
(SPEC section 6.1). No third-party audio is used for this file; the other
eight packaged cues are Kenney CC0 OGG files registered in ASSET_CREDITS.md.

The script never contains machine-specific absolute paths: the repository root
is derived from this file's location.
"""

from __future__ import annotations

import math
import random
import struct
import sys
import wave
from pathlib import Path

SEED = 20261204
SAMPLE_RATE_HZ = 44_100
DURATION_SECONDS = 1.2
CHANNELS = 1
SAMPLE_WIDTH_BYTES = 2  # 16-bit PCM

# Five-note ascending major arpeggio: C5 E5 G5 C6 E6 (Hz).
# Frequencies use equal-tempered A4 = 440 Hz; the table is explicit so the
# output never depends on any external audio library or system configuration.
NOTES_HZ: tuple[float, ...] = (
    523.2511,  # C5
    659.2551,  # E5
    783.9909,  # G5
    1046.5023,  # C6
    1318.5102,  # E6
)

# Onset spacing and per-note ringing length. The last note rings until the
# 1.2 s tail, so the whole cue is about 1.2 s with a natural decay.
ONSET_STEP_SECONDS = 0.16
NOTE_LENGTH_SECONDS = 0.56
ATTACK_SECONDS = 0.006
DECAY_PER_SECOND = 3.2  # exponential envelope rate (higher = shorter ring)

# Bell-like partial mix (fundamental + harmonics), kept gentle to avoid
# harshness on the PICO controller/speaker path.
PARTIALS: tuple[tuple[float, float], ...] = (
    (1.0, 1.00),
    (2.0, 0.22),
    (3.0, 0.10),
    (4.0, 0.04),
)

# Target peak after normalization (leave headroom for SoundPool gain scaling).
TARGET_PEAK = 0.82


def _note_samples(
    frequency_hz: float,
    start_sample: int,
    length_samples: int,
    sample_rate: int,
    rng: random.Random,
    mix: list[float],
) -> None:
    """Add one decaying bell note into the shared float ``mix`` buffer."""
    # Deterministic per-note velocity/brightness variation from the seeded RNG.
    velocity = 0.92 + rng.random() * 0.08
    detune_cents = (rng.random() - 0.5) * 6.0  # +/- 3 cents, inaudible drift
    freq = frequency_hz * (2.0 ** (detune_cents / 1200.0))
    attack_samples = max(1, int(ATTACK_SECONDS * sample_rate))

    for i in range(length_samples):
        t = i / sample_rate
        # Short linear attack ramp (prevents a click at the onset).
        attack = min(1.0, i / attack_samples)
        # Exponential decay; a small sustain floor keeps the tail musical.
        envelope = math.exp(-DECAY_PER_SECOND * t) * attack
        sample = 0.0
        for harmonic, amplitude in PARTIALS:
            phase = 2.0 * math.pi * freq * harmonic * t
            sample += amplitude * math.sin(phase)
        # Tiny seeded attack transient (a soft "mallet" tick), only in the
        # first 12 ms and at low level; deterministic across runs.
        if i < int(0.012 * sample_rate):
            tick_env = math.exp(-i / (0.0025 * sample_rate))
            sample += rng.uniform(-1.0, 1.0) * 0.05 * tick_env
        index = start_sample + i
        if 0 <= index < len(mix):
            mix[index] += sample * envelope * velocity


def render_pcm() -> list[int]:
    """Render the arpeggio and return clamped 16-bit PCM samples."""
    total_samples = int(round(DURATION_SECONDS * SAMPLE_RATE_HZ))
    mix = [0.0] * total_samples
    rng = random.Random(SEED)

    for note_index, frequency in enumerate(NOTES_HZ):
        start = int(round(note_index * ONSET_STEP_SECONDS * SAMPLE_RATE_HZ))
        length = int(round(NOTE_LENGTH_SECONDS * SAMPLE_RATE_HZ))
        _note_samples(frequency, start, length, SAMPLE_RATE_HZ, rng, mix)

    peak = max((abs(s) for s in mix), default=0.0)
    scale = TARGET_PEAK / peak if peak > 0.0 else 1.0

    pcm: list[int] = []
    for sample in mix:
        scaled = sample * scale
        if scaled > 1.0:
            scaled = 1.0
        elif scaled < -1.0:
            scaled = -1.0
        pcm.append(int(round(scaled * 32767.0)))
    return pcm


def write_wav(path: Path, pcm: list[int]) -> None:
    """Write mono 16-bit PCM WAV using the standard-library ``wave`` module."""
    path.parent.mkdir(parents=True, exist_ok=True)
    frames = struct.pack("<%dh" % len(pcm), *pcm)
    with wave.open(str(path), "wb") as wav:
        wav.setnchannels(CHANNELS)
        wav.setsampwidth(SAMPLE_WIDTH_BYTES)
        wav.setframerate(SAMPLE_RATE_HZ)
        wav.writeframes(frames)


def repo_root() -> Path:
    return Path(__file__).resolve().parent.parent


def default_output() -> Path:
    return repo_root() / "app" / "src" / "main" / "assets" / "audio" / "complete_arpeggio.wav"


def main(argv: list[str] | None = None) -> int:
    argv = list(sys.argv[1:] if argv is None else argv)
    out = default_output()
    if "--out" in argv:
        out = Path(argv[argv.index("--out") + 1]).expanduser().resolve()

    pcm = render_pcm()
    write_wav(out, pcm)

    peak = max(abs(s) for s in pcm) / 32767.0
    duration = len(pcm) / SAMPLE_RATE_HZ
    size = out.stat().st_size
    print(
        f"[gen-audio] wrote {out} ({size} bytes, {len(pcm)} samples, "
        f"{duration:.3f}s, peak={peak:.3f}, seed={SEED})"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
