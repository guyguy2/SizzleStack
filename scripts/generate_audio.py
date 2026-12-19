#!/usr/bin/env python3
"""
Synthesizes peak-normalized 16-bit mono PCM .wav (22050 Hz) SFX (-0.7 dB peak)
and an original upbeat 1950s swing-chiptune loop bgm_diner_main.wav (-6.0 dB peak)
for Sizzle Stack.
"""
from __future__ import annotations

import math
import os
import random
import struct
import wave

SAMPLE_RATE = 22050
REPO_ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SFX_DIR = os.path.join(REPO_ROOT, "app", "src", "main", "assets", "sfx")
MUSIC_DIR = os.path.join(REPO_ROOT, "app", "src", "main", "assets", "music")


def db_to_amp(db: float) -> float:
    return 10.0 ** (db / 20.0)


def write_wav(path: str, samples: list[float], peak_db: float = -0.7) -> None:
    os.makedirs(os.path.dirname(path), exist_ok=True)
    max_abs = max((abs(s) for s in samples), default=1e-9)
    if max_abs < 1e-9:
        max_abs = 1.0
    scale = db_to_amp(peak_db) / max_abs
    pcm = bytearray()
    for s in samples:
        v = max(-1.0, min(1.0, s * scale))
        pcm += struct.pack("<h", int(round(v * 32767.0)))
    with wave.open(path, "wb") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(SAMPLE_RATE)
        wf.writeframes(pcm)


def square(phase: float, duty: float = 0.5) -> float:
    return 1.0 if (phase % 1.0) < duty else -1.0


def tri(phase: float) -> float:
    p = phase % 1.0
    return 4.0 * p - 1.0 if p < 0.5 else 3.0 - 4.0 * p


def note_freq(midi: int) -> float:
    return 440.0 * (2.0 ** ((midi - 69) / 12.0))


def synth_tone(dur: float, f0: float, f1: float, wave_type: str = "square", env_pow: float = 1.4, vol: float = 1.0) -> list[float]:
    n = int(dur * SAMPLE_RATE)
    out = []
    phase = 0.0
    for i in range(n):
        t = i / max(1, n - 1)
        f = f0 + (f1 - f0) * t
        phase += f / SAMPLE_RATE
        if wave_type == "square":
            s = square(phase, 0.5)
        elif wave_type == "pulse25":
            s = square(phase, 0.25)
        elif wave_type == "tri":
            s = tri(phase)
        elif wave_type == "noise":
            s = random.uniform(-1.0, 1.0)
        else:
            s = math.sin(2.0 * math.pi * phase)
        env = (1.0 - t) ** env_pow
        out.append(s * env * vol)
    return out


def mix(tracks: list[tuple[float, list[float]]], total_dur: float) -> list[float]:
    n = int(total_dur * SAMPLE_RATE)
    buf = [0.0] * n
    for start, data in tracks:
        offset = int(start * SAMPLE_RATE)
        for i, val in enumerate(data):
            idx = offset + i
            if 0 <= idx < n:
                buf[idx] += val
    return buf


def generate_sfx() -> None:
    random.seed(1957)

    # 1. step_segment: crisp crunchy tap
    write_wav(os.path.join(SFX_DIR, "step_segment.wav"),
              mix([(0.0, synth_tone(0.055, 420, 210, "pulse25", 1.8, 0.8)),
                   (0.0, synth_tone(0.04, 1000, 500, "noise", 2.5, 0.35))], 0.06))

    # 2. ingredient_drop: zippy downward whoosh
    write_wav(os.path.join(SFX_DIR, "ingredient_drop.wav"),
              synth_tone(0.18, 520, 160, "square", 1.1, 0.9))

    # 3. ingredient_land: chunky thump + sizzle
    write_wav(os.path.join(SFX_DIR, "ingredient_land.wav"),
              mix([(0.0, synth_tone(0.14, 180, 62, "tri", 1.3, 1.0)),
                   (0.0, synth_tone(0.09, 900, 400, "noise", 2.0, 0.4))], 0.16))

    # 4. cascade_chain: energetic rising blip
    write_wav(os.path.join(SFX_DIR, "cascade_chain.wav"),
              mix([(0.0, synth_tone(0.08, 340, 620, "square", 1.2, 0.9)),
                   (0.06, synth_tone(0.11, 520, 880, "pulse25", 1.2, 0.8))], 0.18))

    # 5. plate_stack: ceramic clink
    write_wav(os.path.join(SFX_DIR, "plate_stack.wav"),
              mix([(0.0, synth_tone(0.12, 1320, 1280, "sine", 1.8, 0.9)),
                   (0.0, synth_tone(0.08, 220, 90, "tri", 1.4, 0.6))], 0.15))

    # 6. burger_complete: happy 4-note diner bell arpeggio
    bc = [(i * 0.065, synth_tone(0.18, note_freq(m), note_freq(m), "pulse25", 1.3, 0.85))
          for i, m in enumerate([60, 64, 67, 72])]
    write_wav(os.path.join(SFX_DIR, "burger_complete.wav"), mix(bc, 0.48))

    # 7. enemy_squash: comical splat crunch
    write_wav(os.path.join(SFX_DIR, "enemy_squash.wav"),
              mix([(0.0, synth_tone(0.11, 680, 110, "square", 1.0, 0.9)),
                   (0.0, synth_tone(0.16, 500, 100, "noise", 1.6, 0.7))], 0.18))

    # 8. ridedown_bonus: jackpot cascading sparkle
    rd = [(i * 0.05, synth_tone(0.14, note_freq(m), note_freq(m + 2), "square", 1.3, 0.85))
          for i, m in enumerate([67, 71, 74, 79, 83])]
    write_wav(os.path.join(SFX_DIR, "ridedown_bonus.wav"), mix(rd, 0.45))

    # 9. spice_puff: fiery pepper spray hiss
    write_wav(os.path.join(SFX_DIR, "spice_puff.wav"),
              mix([(0.0, synth_tone(0.22, 1600, 600, "noise", 1.1, 0.9)),
                   (0.0, synth_tone(0.12, 320, 720, "tri", 1.6, 0.5))], 0.24))

    # 10. enemy_sneeze: playful high-low achoo chirp
    write_wav(os.path.join(SFX_DIR, "enemy_sneeze.wav"),
              mix([(0.0, synth_tone(0.09, 520, 960, "pulse25", 1.2, 0.7)),
                   (0.09, synth_tone(0.12, 1400, 420, "noise", 1.4, 0.9))], 0.22))

    # 11. bonus_pickup: bright coin/chime double-ping
    write_wav(os.path.join(SFX_DIR, "bonus_pickup.wav"),
              mix([(0.0, synth_tone(0.08, note_freq(76), note_freq(76), "square", 1.2, 0.85)),
                   (0.065, synth_tone(0.20, note_freq(83), note_freq(83), "square", 1.3, 0.9))], 0.28))

    # 12. extra_life: classic joyful 1-UP fanfare
    el = [(i * 0.07, synth_tone(0.14, note_freq(m), note_freq(m), "square", 1.3, 0.85))
          for i, m in enumerate([64, 67, 72, 76, 79, 84])]
    write_wav(os.path.join(SFX_DIR, "extra_life.wav"), mix(el, 0.62))

    # 13. stage_clear: upbeat diner jingle
    sc = [
        (0.00, synth_tone(0.12, note_freq(60), note_freq(60), "pulse25", 1.1, 0.85)),
        (0.11, synth_tone(0.12, note_freq(64), note_freq(64), "pulse25", 1.1, 0.85)),
        (0.22, synth_tone(0.12, note_freq(67), note_freq(67), "pulse25", 1.1, 0.85)),
        (0.34, synth_tone(0.18, note_freq(72), note_freq(72), "square", 1.0, 0.95)),
        (0.50, synth_tone(0.11, note_freq(67), note_freq(67), "pulse25", 1.1, 0.8)),
        (0.62, synth_tone(0.34, note_freq(72), note_freq(72), "square", 1.2, 1.0)),
    ]
    write_wav(os.path.join(SFX_DIR, "stage_clear.wav"), mix(sc, 1.0))

    # 14. life_lost: descending trombone-style spinout
    ll = [
        (0.00, synth_tone(0.14, 494, 440, "square", 1.0, 0.85)),
        (0.13, synth_tone(0.14, 440, 392, "square", 1.0, 0.85)),
        (0.26, synth_tone(0.16, 370, 311, "square", 1.0, 0.85)),
        (0.41, synth_tone(0.34, 294, 147, "tri", 1.2, 0.95)),
    ]
    write_wav(os.path.join(SFX_DIR, "life_lost.wav"), mix(ll, 0.78))

    # 15. game_over: somber arcade cadence
    go = [
        (0.00, synth_tone(0.20, note_freq(64), note_freq(63), "square", 1.1, 0.8)),
        (0.20, synth_tone(0.20, note_freq(60), note_freq(59), "square", 1.1, 0.8)),
        (0.40, synth_tone(0.20, note_freq(57), note_freq(56), "square", 1.1, 0.8)),
        (0.60, synth_tone(0.45, note_freq(52), note_freq(48), "tri", 1.2, 0.95)),
    ]
    write_wav(os.path.join(SFX_DIR, "game_over.wav"), mix(go, 1.1))

    # 16. ui_tap: crisp clean click
    write_wav(os.path.join(SFX_DIR, "ui_tap.wav"),
              synth_tone(0.04, 880, 620, "sine", 2.0, 0.8))


def generate_bgm() -> None:
    """Original upbeat 1950s swing-chiptune loop (~25.6 s seamless 12-bar riff at 135 BPM)."""
    bpm = 150.0
    beat = 60.0 / bpm
    # 16 bars x 4 beats = 64 beats = 25.6 s
    total_beats = 64
    total_dur = total_beats * beat
    n_total = int(total_dur * SAMPLE_RATE)
    buf = [0.0] * n_total

    # Walking swing bassline (C - F - C - G turnaround)
    chord_roots = [
        48, 48, 48, 48,  53, 53, 48, 48,
        55, 53, 48, 55,  48, 53, 55, 48,
    ]
    walk_offsets = [0, 4, 7, 9]
    melody = [
        # Bar 1-4
        72, 0, 76, 79,  81, 0, 79, 76,  72, 74, 76, 0,  79, 0, 76, 74,
        # Bar 5-8
        77, 0, 81, 84,  81, 0, 77, 72,  76, 79, 84, 0,  81, 0, 79, 76,
        # Bar 9-12
        79, 0, 83, 86,  84, 0, 81, 77,  76, 79, 81, 79,  74, 0, 79, 0,
        # Bar 13-16
        72, 76, 79, 0,  77, 81, 79, 0,  83, 81, 79, 74,  72, 0, 0, 0,
    ]

    def add_note(start_s: float, dur_s: float, midi: int, kind: str, gain: float) -> None:
        if midi <= 0:
            return
        freq = note_freq(midi)
        start_i = int(start_s * SAMPLE_RATE)
        length = int(dur_s * SAMPLE_RATE)
        phase = 0.0
        for i in range(length):
            idx = (start_i + i) % n_total
            t = i / max(1, length - 1)
            phase += freq / SAMPLE_RATE
            if kind == "tri":
                s = tri(phase)
            elif kind == "pulse":
                s = square(phase, 0.25)
            else:
                s = square(phase, 0.5)
            attack = min(1.0, t * 20.0)
            decay = (1.0 - t) ** 0.7
            buf[idx] += s * attack * decay * gain

    for bar_i in range(16):
        root = chord_roots[bar_i]
        for b in range(4):
            bt = (bar_i * 4 + b) * beat
            add_note(bt, beat * 0.85, root + walk_offsets[b], "tri", 0.42)
            # Subtle swing hi-hat chick on off-beat
            off_bt = bt + beat * 0.62
            hat_start = int(off_bt * SAMPLE_RATE)
            hat_len = int(0.032 * SAMPLE_RATE)
            for j in range(hat_len):
                idx = (hat_start + j) % n_total
                env = (1.0 - j / hat_len) ** 2.2
                buf[idx] += random.uniform(-1.0, 1.0) * env * 0.08
            # Melody
            m = melody[bar_i * 4 + b]
            swing_dt = bt if b % 2 == 0 else bt + beat * 0.08
            add_note(swing_dt, beat * 0.78, m, "pulse", 0.24)

    write_wav(os.path.join(MUSIC_DIR, "bgm_diner_main.wav"), buf, peak_db=-6.0)


def main() -> None:
    os.makedirs(SFX_DIR, exist_ok=True)
    os.makedirs(MUSIC_DIR, exist_ok=True)
    generate_sfx()
    generate_bgm()
    print(f"Generated 16 SFX in {SFX_DIR} and bgm_diner_main.wav in {MUSIC_DIR}")


if __name__ == "__main__":
    main()
