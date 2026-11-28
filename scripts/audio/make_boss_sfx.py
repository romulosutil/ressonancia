"""Synthesizes the 0.4.0 boss/enemy sound effects and the boss drone layer (original, procedural, no samples).

Run:  python -I scripts/audio/make_boss_sfx.py   (writes 16-bit mono 22.05 kHz WAVs into android/app/src/main/res/raw)

Every effect is normalized to a fixed peak (never clipping) and has a short fade-in/out so loops and cuts do not click.
Deterministic: all noise comes from seeded generators.
"""
import os
import wave
import numpy as np

SR = 22050
OUT = os.path.join(os.path.dirname(__file__), "..", "..", "android", "app", "src", "main", "res", "raw")


def t_axis(seconds):
    return np.arange(int(SR * seconds)) / SR


def noise(seconds, seed):
    return np.random.default_rng(seed).standard_normal(int(SR * seconds))


def fft_filter(x, lo=None, hi=None, order=4):
    """Zero-phase band filter by FFT with smooth (Butterworth-like) edges. lo/hi in Hz; None = open."""
    n = len(x)
    spec = np.fft.rfft(x)
    f = np.fft.rfftfreq(n, 1 / SR)
    g = np.ones_like(f)
    if hi is not None:
        g *= 1 / np.sqrt(1 + (f / hi) ** (2 * order))
    if lo is not None:
        g *= 1 - 1 / np.sqrt(1 + (f / max(lo, 1e-3)) ** (2 * order))
    return np.fft.irfft(spec * g, n)


def lowpass(x, hi):
    return fft_filter(x, None, hi)


def bandpass(x, lo, hi):
    return fft_filter(x, lo, hi, 2)


def expdecay(t, tau):
    return np.exp(-t / tau)


def fades(x, fade_in=0.004, fade_out=0.03):
    n = len(x)
    a = min(int(SR * fade_in), n // 2)
    b = min(int(SR * fade_out), n // 2)
    x = x.copy()
    if a:
        x[:a] *= np.linspace(0, 1, a)
    if b:
        x[-b:] *= np.linspace(1, 0, b)
    return x


def sweep_sine(t, f0, f1, tau):
    """Sine whose frequency decays exponentially from f0 to f1 (rate tau)."""
    f = f1 + (f0 - f1) * np.exp(-t / tau)
    phase = 2 * np.pi * np.cumsum(f) / SR
    return np.sin(phase)


def audible(x, mix=0.75):
    """Phone speakers barely reproduce < 120 Hz: saturate the low content to grow harmonics at 120-1400 Hz so the weight is heard."""
    m = np.max(np.abs(x)) or 1.0
    return x + mix * m * bandpass(np.tanh(3.0 * x / m), 120, 1400)


def save(name, x, peak=0.85, harmonics=True):
    if harmonics:
        x = audible(x)
    x = x - np.mean(x)
    x = fades(x)
    m = np.max(np.abs(x))
    x = x / m * peak
    data = np.clip(np.round(x * 32767), -32768, 32767).astype("<i2")
    path = os.path.join(OUT, name)
    with wave.open(path, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(data.tobytes())
    print(f"{name}: {len(data) / SR:.2f}s peak={np.max(np.abs(data)) / 32767:.3f} rms={np.sqrt(np.mean((data / 32767.0) ** 2)):.3f}")


def juizo_charge():
    d = 1.55
    t = t_axis(d)
    ramp = (t / d) ** 2
    f = 38 + 95 * (t / d) ** 1.6  # rising rumble 38 -> 133 Hz
    tone = np.sin(2 * np.pi * np.cumsum(f) / SR) + 0.5 * np.sin(2 * np.pi * np.cumsum(f * 2.01) / SR)
    rumble = lowpass(noise(d, 11), 160) * 3.0
    hiss = bandpass(noise(d, 12), 300, 1500) * (0.15 + 1.1 * ramp)
    trem = 0.75 + 0.25 * np.sin(2 * np.pi * (6 + 14 * t / d) * t)
    x = (tone * 0.9 + rumble) * (0.12 + 0.88 * ramp) * trem + hiss * 0.25 * ramp
    x[int(SR * (d - 0.12)):] *= np.linspace(1, 0.0, len(x[int(SR * (d - 0.12)):]))
    return x


def boss_heavy_hit():
    d = 0.75
    t = t_axis(d)
    thud = sweep_sine(t, 130, 36, 0.09) * expdecay(t, 0.2)
    crack = lowpass(noise(d, 21), 2600) * expdecay(t, 0.03)
    clank = sum(np.sin(2 * np.pi * f * t) * a for f, a in ((312, 0.5), (523, 0.35), (811, 0.25), (1190, 0.15))) * expdecay(t, 0.09)
    sub = lowpass(noise(d, 22), 90) * expdecay(t, 0.25) * 2.0
    return thud * 1.2 + crack * 0.9 + clank * 0.16 + sub * 0.5


def boss_intro_boom():
    d = 2.1
    t = t_axis(d)
    swell_len = 0.35
    swell = lowpass(noise(d, 31), 220) * np.clip(t / swell_len, 0, 1) ** 2 * (t < swell_len)
    hit_t = np.clip(t - swell_len, 0, None)
    hit_on = t >= swell_len
    boom = sweep_sine(hit_t, 80, 30, 0.35) * expdecay(hit_t, 0.75) * hit_on
    rumble = lowpass(noise(d, 32), 130) * expdecay(hit_t, 0.9) * hit_on * 2.5
    crack = lowpass(noise(d, 33), 1800) * expdecay(hit_t, 0.04) * hit_on
    return swell * 1.4 + boom * 1.3 + rumble * 0.8 + crack * 0.5


def boss_fall():
    d = 2.2
    t = t_axis(d)
    x = np.zeros_like(t)
    rng = np.random.default_rng(41)
    # Crumbling armour and stone: bursts of band-limited noise, denser early, dying away.
    for k in range(34):
        at = rng.uniform(0.0, 1.5) ** 1.3
        dur = rng.uniform(0.04, 0.16)
        i0 = int(SR * at)
        n = int(SR * dur)
        burst = bandpass(rng.standard_normal(n), rng.uniform(250, 900), rng.uniform(1400, 3200)) * expdecay(np.arange(n) / SR, dur / 3)
        end = min(len(x), i0 + n)
        x[i0:end] += burst[: end - i0] * rng.uniform(0.25, 0.8) * (1 - at / 1.9)
    for at, amp in ((0.0, 1.0), (0.55, 0.55), (1.15, 0.3)):
        tt = np.clip(t - at, 0, None) * (t >= at)
        x += sweep_sine(tt, 100, 33, 0.12) * expdecay(tt, 0.35) * (t >= at) * amp * 1.3
    x += lowpass(noise(d, 42), 110) * expdecay(t, 0.9) * 2.0
    return x


def stone_slam():
    d = 0.55
    t = t_axis(d)
    thud = sweep_sine(t, 110, 48, 0.07) * expdecay(t, 0.12)
    crack = lowpass(noise(d, 51), 3000) * expdecay(t, 0.025)
    grit = bandpass(noise(d, 52), 400, 2200) * expdecay(t, 0.12)
    sub = lowpass(noise(d, 53), 120) * expdecay(t, 0.15) * 2.0
    return thud * 1.1 + crack * 0.8 + grit * 0.35 + sub * 0.4


def wolf_snarl():
    d = 0.6
    t = t_axis(d)
    env = np.clip(t / 0.06, 0, 1) * np.where(t < 0.38, 1.0, np.exp(-(t - 0.38) / 0.08))
    f0 = 78 - 22 * (t / d)  # pitch sags like a growl
    pulse = np.zeros_like(t)
    for h in range(1, 28):  # glottal buzz: harmonics with a soft spectral slope
        pulse += np.sin(2 * np.pi * np.cumsum(f0 * h) / SR) / h ** 1.1
    growl = 0.6 + 0.4 * np.sin(2 * np.pi * 34 * t + 1.3)  # amplitude roughness
    breath = noise(d, 61)
    voiced = bandpass(pulse, 250, 700) * 1.0 + bandpass(pulse, 700, 1500) * 0.55
    air = bandpass(breath, 500, 2600) * 0.35
    return (voiced * growl * 0.7 + air * (0.4 + 0.6 * growl)) * env


def boss_drone():
    d = 8.0  # integer cycles over the loop for every component: the loop point is seamless
    t = t_axis(d)
    parts = 0
    for cycles, amp in ((349, 1.0), (350, 0.8), (523, 0.55), (698, 0.25)):
        parts = parts + np.sin(2 * np.pi * cycles / d * t + cycles) * amp
    circular = lowpass(np.random.default_rng(71).standard_normal(len(t)), 140) * 3.0  # FFT filtering is circular: still loops
    swell = 0.8 + 0.2 * np.sin(2 * np.pi * 1 / d * t)
    x = (parts + circular * 0.6) * swell
    return x


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    save("sfx_juizo_charge.wav", juizo_charge(), 0.80)
    save("sfx_boss_heavy_hit.wav", boss_heavy_hit(), 0.90)
    save("sfx_boss_intro_boom.wav", boss_intro_boom(), 0.90)
    save("sfx_boss_fall.wav", boss_fall(), 0.88)
    save("sfx_stone_slam.wav", stone_slam(), 0.88)
    save("sfx_wolf_snarl.wav", wolf_snarl(), 0.80, harmonics=False)
    # The drone is a loop: no extra fades (save() would dent the seam), so it is written directly.
    x = audible(boss_drone(), 0.9)
    x = (x - np.mean(x)) / np.max(np.abs(x)) * 0.55
    with wave.open(os.path.join(OUT, "music_boss_drone.wav"), "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
        w.writeframes(np.clip(np.round(x * 32767), -32768, 32767).astype("<i2").tobytes())
    print(f"music_boss_drone.wav: {len(x) / SR:.2f}s peak=0.55 (loop)")
