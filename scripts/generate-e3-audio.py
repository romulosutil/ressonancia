"""Original E3 music and effects. Run with Python 3 and ffmpeg (libvorbis) on PATH."""

from pathlib import Path
from array import array
import math
import random
import subprocess
import tempfile
import wave


RAW = Path(__file__).resolve().parents[1] / "android/app/src/main/res/raw"
RATE = 24_000
TAU = math.tau


def hz(note):
    return 440 * 2 ** ((note - 69) / 12)


def write_wave(path, samples):
    pcm = array("h", (int(max(-1, min(1, sample)) * 32767) for sample in samples))
    with wave.open(str(path), "wb") as output:
        output.setparams((1, 2, RATE, 0, "NONE", "not compressed"))
        output.writeframes(pcm.tobytes())


def add_note(bus, start, length, note, gain, shape):
    freq = hz(note)
    for j in range(round(RATE * length)):
        t = j / RATE
        attack = min(1, t / (.27 if shape == "pad" else .018))
        release = min(1, (length - t) / (.6 if shape == "pad" else .11))
        phase = TAU * freq * t
        if shape == "pad":
            sample = .73 * math.sin(phase) + .17 * math.sin(phase * 2.004) + .10 * math.sin(phase * 3)
        elif shape == "bass":
            sample = (.75 * math.sin(phase) + .25 * math.sin(phase * 2)) * math.exp(-2 * t)
        else:
            sample = (math.sin(phase + .21 * math.sin(phase * 2.01)) + .19 * math.sin(phase * 3.02)) * math.exp(-4 * t)
        bus[(round(start * RATE) + j) % len(bus)] += gain * attack * release * sample


def add_beat(bus, start, length, gain, rng, kick):
    offset = round(start * RATE)
    last_noise = 0.0
    for j in range(round(length * RATE)):
        t = j / RATE
        if kick:
            sample = math.sin(TAU * (44 * t + 2.3 * (1 - math.exp(-28 * t))))
        else:
            noise = rng.uniform(-1, 1)
            sample = (noise - last_noise) * .60
            last_noise = noise
        envelope = min(1, t / .006) * math.exp(-t * (18 if kick else 43)) * min(1, (length - t) / .035)
        bus[(offset + j) % len(bus)] += gain * sample * envelope


CHORDS = ((45, 52, 60, 64), (41, 53, 57, 64), (48, 55, 62, 67), (43, 50, 57, 62))
MELODY = ((76, 72, 71, 69), (69, 72, 76, 77), (79, 74, 72, 67), (74, 71, 69, 64))


def music(mode):
    beat = .5 if mode in ("battle", "pulse") else .75
    bus = [0.0] * round(8 * 4 * beat * RATE)
    rng = random.Random(431)
    for bar in range(8):
        start = bar * 4 * beat
        chord = CHORDS[bar // 2]
        if mode == "pulse":
            for index, position in enumerate((.5, 1.75, 2.5, 3.75)):
                add_note(bus, start + position * beat, .22, chord[0] + 12 + (12 if index == 3 else 0), .24, "bell")
            continue
        for voice, note in enumerate(chord):
            add_note(bus, start - .15 + voice * .035, 4 * beat + .32, note, .072 if mode == "trial" else .106, "pad")
        motif = MELODY[bar // 2]
        if mode == "battle":
            for i in range(8):
                add_note(bus, start + i * beat / 2, .32, motif[(i + bar) % 4] - 12, .125 if i % 2 else .18, "bell")
            for i in (0, 2, 3):
                add_note(bus, start + i * beat, .41, chord[0] - 12, .20, "bass")
                add_beat(bus, start + i * beat, .23, .17, rng, True)
            for i in (.5, 1.5, 2.5, 3.5):
                add_beat(bus, start + i * beat, .12, .055, rng, False)
        else:
            positions = (0, 2.5) if mode == "trial" else (.5, 1.75, 3)
            for i, position in enumerate(positions):
                add_note(bus, start + position * beat, 1.25, motif[(i + bar) % 4], .11 if mode == "trial" else .18, "bell")
    return bus


def effects():
    rng = random.Random(704)
    for name, length in (
        ("rhen_cut", .39), ("ilsa_cut", .48), ("crystal_hit", .18),
        ("coop", .55), ("rank", .47), ("mark", .25),
    ):
        bus = [0.0] * round(RATE * length)
        if name in ("rhen_cut", "ilsa_cut", "crystal_hit"):
            for j in range(len(bus)):
                t = j / RATE
                p = t / length
                sweep = math.sin(TAU * (180 * t + (1700 if name == "rhen_cut" else 3400) * t * t))
                noise = rng.uniform(-1, 1)
                bus[j] = (sweep * .44 + noise * .28) * math.sin(math.pi * p) ** 2 * (1 - p)
            if name != "rhen_cut":
                add_note(bus, .018, length - .028, 91 if name == "ilsa_cut" else 86, .32, "bell")
            else:
                add_note(bus, .09, .26, 47, .27, "bass")
        else:
            notes = {"coop": (62, 69, 76, 81), "rank": (64, 71, 76), "mark": (68, 66)}[name]
            for i, note in enumerate(notes):
                start = i * .061
                add_note(bus, start, length - start - .01, note, .36 / (1 + i * .22), "bell")
        write_wave(RAW / f"sfx_e3_{name}.wav", bus)


def main():
    with tempfile.TemporaryDirectory() as scratch:
        for mode, name in (
            ("explore", "music_volteria_loop"), ("battle", "music_volteria_battle_loop"),
            ("pulse", "music_volteria_pulse"), ("trial", "music_prova_loop"),
        ):
            source = Path(scratch) / f"{mode}.wav"
            write_wave(source, music(mode))
            subprocess.run(
                ["ffmpeg", "-v", "error", "-y", "-i", str(source), "-c:a", "libvorbis", "-q:a", "4", str(RAW / f"{name}.ogg")],
                check=True,
            )
    effects()


if __name__ == "__main__":
    main()
