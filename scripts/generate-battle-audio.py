"""Original, deterministic synthesis for Ressonancia. No samples or network services.

Requires numpy and ffmpeg. Rebuilds the local Ogg music and PCM16 one-shot effects.
The two instrumental themes share a D-minor motif; combat adds strings and drums.
"""
from pathlib import Path
import json
import shutil
import subprocess
import wave
import numpy as np

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / 'android/app/src/main/res/raw'
WORK = ROOT / '.tooling/audio-refino'
RATE = 44100
RNG = np.random.default_rng(20261021)
WORK.mkdir(parents=True, exist_ok=True)
OUT.mkdir(parents=True, exist_ok=True)


def hz(midi):
    return 440 * 2 ** ((midi - 69) / 12)


def tone(midi, seconds, voice='bell'):
    t = np.arange(round(seconds * RATE)) / RATE
    f = hz(midi)
    if voice == 'pad':
        x = sum(np.sin(2 * np.pi * f * k * t + .12 * np.sin(2 * np.pi * .3 * t)) / k ** 1.8 for k in range(1, 7))
        env = np.minimum(t / .3, 1) * np.minimum((seconds - t) / .6, 1)
    elif voice == 'bass':
        x = np.sin(2 * np.pi * f * t) + .22 * np.sin(4 * np.pi * f * t)
        env = (1 - np.exp(-t * 120)) * np.exp(-t * 3.8) * np.minimum((seconds - t) / .03, 1)
    elif voice == 'pluck':
        x = sum(np.sin(2 * np.pi * f * k * t) / k ** 1.5 for k in range(1, 6))
        env = (1 - np.exp(-t * 500)) * np.exp(-t * 8) * np.minimum((seconds - t) / .02, 1)
    else:
        x = np.sin(2 * np.pi * f * t) + .4 * np.sin(2 * np.pi * f * 2.005 * t) + .15 * np.sin(2 * np.pi * f * 3.99 * t)
        env = (1 - np.exp(-t * 350)) * np.exp(-t * 3) * np.minimum((seconds - t) / .06, 1)
    return x * np.clip(env, 0, 1)


def noise(seconds):
    return RNG.uniform(-1, 1, round(seconds * RATE))


def percussion(kind):
    seconds = {'kick': .35, 'snare': .23, 'hat': .1}[kind]
    t = np.arange(round(seconds * RATE)) / RATE
    n = noise(seconds)
    if kind == 'kick':
        return np.sin(2 * np.pi * (48 * t + 7 * (1 - np.exp(-t * 28)))) * np.exp(-t * 16) * np.minimum(t * 2000, 1)
    if kind == 'snare':
        return (.72 * (n - np.roll(n, 1)) + .25 * np.sin(2 * np.pi * 175 * t)) * np.exp(-t * 24) * np.minimum(t * 2000, 1)
    return (n - np.roll(n, 1)) * np.exp(-t * 65) * np.minimum(t * 2000, 1)


def add(buf, at, mono, gain=1, pan=0):
    # Circular placement carries the last reverb/note tail through the loop boundary.
    ix = (round(at * RATE) + np.arange(len(mono))) % len(buf)
    buf[ix, 0] += mono * gain * np.sqrt((1 - pan) / 2)
    buf[ix, 1] += mono * gain * np.sqrt((1 + pan) / 2)


def write_wav(path, data):
    channels = 1 if data.ndim == 1 else data.shape[1]
    with wave.open(str(path), 'wb') as wav:
        wav.setparams((channels, 2, RATE, 0, 'NONE', 'not compressed'))
        wav.writeframes((np.clip(data, -.98, .98) * 32767).astype('<i2').tobytes())


def theme(combat):
    beat = 60 / (108 if combat else 84)
    seconds = beat * 64  # sixteen bars, a complete musical phrase
    buf = np.zeros((round(seconds * RATE), 2), dtype=np.float64)
    chords = [(50, 53, 57), (46, 50, 53), (53, 57, 60), (48, 52, 55),
              (50, 53, 57), (46, 50, 53), (43, 46, 50), (45, 52, 57)]
    motif = [74, 77, 81, 79, 77, 74, 72, 69, 74, 77, 81, 84, 81, 79, 77, 76]
    for bar in range(16):
        chord = chords[bar // 2]
        start = bar * 4 * beat
        for i, note in enumerate(chord):
            add(buf, start - .2, tone(note, 4 * beat + .8, 'pad'), .10 if combat else .14, (i - 1) * .55)
        for b in range(4):
            add(buf, start + b * beat, tone(chord[0] - 12, beat * .85, 'bass'), .22 if combat else .10)
            if combat:
                add(buf, start + b * beat, percussion('kick' if b % 2 == 0 else 'snare'), .22 if b % 2 == 0 else .10)
                for half in range(2):
                    add(buf, start + (b + half / 2) * beat, percussion('hat'), .025 if half else .04, -.35 if half else .35)
            for half in range(2 if combat else 1):
                note = chord[(b * 2 + half) % 3] + 12
                add(buf, start + (b + half / 2) * beat, tone(note, beat * 1.2, 'pluck'), .075 if combat else .04, (-1) ** b * .45)
        if bar >= 4:
            for part in range(2):
                note = motif[(bar * 2 + part) % len(motif)]
                add(buf, start + (part * 2 + .25) * beat, tone(note, beat * 2.8), .11 if combat else .085, .15)
    dry = buf.copy()
    for seconds_delay, gain in [(.137, .16), (.271, .12), (.419, .08), (.613, .055)]:
        buf += np.roll(dry[:, ::-1], round(seconds_delay * RATE), axis=0) * gain
    buf = np.tanh(buf * 1.2)
    buf *= .86 / max(.86, np.abs(buf).max())
    name = 'music_battle_loop' if combat else 'music_solvarra_loop'
    wav = WORK / f'{name}.wav'
    write_wav(wav, buf)
    subprocess.run([shutil.which('ffmpeg'), '-hide_banner', '-loglevel', 'error', '-y', '-i', str(wav),
                    '-c:a', 'libvorbis', '-q:a', '5', '-metadata', 'title=Ressonancia - ' + name,
                    '-metadata', 'artist=Original procedural synthesis', str(OUT / f'{name}.ogg')], check=True)
    return {'file': name + '.ogg', 'seconds': len(buf) / RATE, 'bpm': 108 if combat else 84,
            'peak_dbfs': round(20 * np.log10(np.abs(buf).max()), 2),
            'rms_dbfs': round(20 * np.log10(np.sqrt(np.mean(buf ** 2))), 2),
            'boundary_delta': round(float(np.abs(buf[-1] - buf[0]).max()), 6)}


def effect(name, notes=(), duration=.4, impact=False, airy=False):
    t = np.arange(round(duration * RATE)) / RATE
    x = np.zeros(len(t))
    for note, when, gain in notes:
        v = tone(note, max(.02, duration - when), 'bell')
        offset = round(when * RATE)
        x[offset:offset + len(v)] += v[:len(x) - offset] * gain
    if airy:
        n = noise(duration)
        # filtered paper/air noise, shaped to avoid clicks
        n = np.convolve(n, np.ones(9) / 9, mode='same')
        x += n * .75 * np.sin(np.pi * t / duration) ** 1.7
    if impact:
        x += .65 * np.sin(2 * np.pi * (49 * t + 2.8 * (1 - np.exp(-t * 60)))) * np.exp(-t * 24)
        n = noise(duration)
        x += .32 * (n - np.roll(n, 1)) * np.exp(-t * 55)
    x *= np.minimum(t * 1700, 1) * np.minimum((duration - t) * 100, 1)
    x = np.tanh(x * 1.1)
    x *= .84 / max(.84, np.abs(x).max())
    write_wav(OUT / f'sfx_{name}.wav', x)


if __name__ == '__main__':
    stats = [theme(False), theme(True)]
    effect('select', [(81, 0, .25)], .12, airy=True)
    effect('confirm', [(69, 0, .27), (76, .07, .25)], .25)
    effect('draw', [], .18, airy=True)
    effect('attack', [(62, 0, .19), (86, .016, .11)], .32, impact=True, airy=True)
    effect('enemy_hit', [(38, 0, .22)], .35, impact=True)
    effect('defense', [(74, 0, .30), (81, .035, .22), (86, .08, .12)], .48)
    effect('control', [(93, 0, .22), (100, .05, .14), (105, .12, .10)], .52, airy=True)
    effect('merge', [(74, 0, .23), (77, .08, .20), (81, .16, .24), (86, .22, .18)], .65, airy=True)
    effect('promote', [(77, 0, .24), (81, .07, .21), (89, .15, .14)], .52)
    effect('bridge', [(69, 0, .22), (74, .08, .22), (81, .18, .18)], .5, airy=True)
    effect('ultimate', [(50, 0, .22), (62, 0, .20), (74, .08, .23), (81, .14, .22), (86, .22, .19)], 1.1, impact=True, airy=True)
    effect('phase_2', [(38, 0, .25), (45, .12, .22), (50, .24, .2)], .9, impact=True)
    effect('victory', [(74, 0, .22), (77, .14, .22), (81, .28, .25), (86, .46, .25), (89, .46, .14)], 1.5)
    effect('defeat', [(69, 0, .22), (65, .18, .21), (62, .36, .22), (50, .52, .2)], 1.5)
    (WORK / 'audio-metrics.json').write_text(json.dumps(stats, indent=2), encoding='utf-8')
    print(json.dumps(stats, indent=2))
