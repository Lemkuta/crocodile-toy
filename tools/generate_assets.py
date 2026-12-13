#!/usr/bin/env python3
"""Generates the texture palette and all OGG sounds for Crocodile Dentist Toy.
Requires: numpy, Pillow, scipy, ffmpeg (with libvorbis). Run from the project root."""
import os, subprocess, tempfile
import numpy as np
from PIL import Image
from scipy.io import wavfile
from scipy import signal

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "src/main/resources/assets/crocodiledentist")

# ------------------------------------------------------------------ texture
# 8x8 grid of 16x16 flat "pixel" cells (Minecraft look). Index must match CrocodileModel constants.
PALETTE = [
    ("GREEN",         (46, 196, 34)),
    ("GREEN_DARK",    (30, 150, 36)),
    ("GREEN_LIGHT",   (96, 226, 62)),
    ("RED",           (220, 26, 30)),
    ("RED_DARK",      (150, 12, 18)),
    ("TONGUE",        (188, 18, 26)),
    ("TOOTH",         (246, 244, 236)),
    ("TOOTH_HOVER",   (255, 222, 60)),
    ("TOOTH_PRESSED", (190, 150, 150)),
    ("TOOTH_DANGER",  (255, 60, 50)),
    ("EYE_WHITE",     (252, 252, 252)),
    ("PUPIL",         (14, 14, 20)),
    ("EYE_RED",       (210, 24, 24)),
    ("NOSTRIL",       (22, 84, 30)),
    ("CLAW",          (240, 228, 190)),
    ("GRAY",          (120, 130, 130)),
    ("SHADOW",        (0, 0, 0)),          # floor shadow: drawn with a translucent render type + vertex alpha
]
CELL, GRID = 16, 8

def make_cell(base, rng, speckle):
    """Flat colour with a little per-pixel noise, like a vanilla block texture."""
    img = np.zeros((CELL, CELL, 4), dtype=np.float32)
    col = np.array(base, dtype=np.float32) / 255.0
    for py in range(CELL):
        for px in range(CELL):
            c = col.copy()
            if speckle:
                c *= 1 + rng.choice([-0.04, -0.02, 0.0, 0.0, 0.0, 0.02, 0.03])
            img[py, px, :3] = np.clip(c, 0, 1)
            img[py, px, 3] = 1.0
    return (img * 255).astype(np.uint8)

def build_texture():
    rng = np.random.default_rng(7)
    tex = np.zeros((CELL * GRID, CELL * GRID, 4), dtype=np.uint8)
    for i, (name, base) in enumerate(PALETTE):
        cell = make_cell(base, rng, speckle=name.startswith(("GREEN", "RED", "TONGUE", "TOOTH", "CLAW")))
        cx, cy = (i % GRID) * CELL, (i // GRID) * CELL
        tex[cy:cy + CELL, cx:cx + CELL] = cell
    for i in range(len(PALETTE), GRID * GRID):   # unused cells: magenta debug
        cx, cy = (i % GRID) * CELL, (i // GRID) * CELL
        tex[cy:cy + CELL, cx:cx + CELL] = (255, 0, 255, 255)
    out = os.path.join(ASSETS, "textures/entity/crocodile.png")
    Image.fromarray(tex, "RGBA").save(out)
    print("texture ->", out)

# ------------------------------------------------------------------- sounds
SR = 44100
def t_(d): return np.linspace(0, d, int(SR * d), endpoint=False)
def env_exp(n, decay): return np.exp(-np.linspace(0, decay, n))
def noise(n, rng): return rng.uniform(-1, 1, n)
def lp(x, fc): b, a = signal.butter(2, fc / (SR / 2), "low"); return signal.lfilter(b, a, x)
def hp(x, fc): b, a = signal.butter(2, fc / (SR / 2), "high"); return signal.lfilter(b, a, x)
def bp(x, lo, hi): b, a = signal.butter(2, [lo / (SR / 2), hi / (SR / 2)], "band"); return signal.lfilter(b, a, x)
def sweep(f0, f1, d):
    t = t_(d); f = np.linspace(f0, f1, len(t)); return np.sin(2 * np.pi * np.cumsum(f) / SR)
def saw(f, d):
    t = t_(d); ff = f if np.ndim(f) else np.full(len(t), f)
    ph = np.cumsum(ff) / SR; return 2 * (ph % 1) - 1
def norm(x, peak=0.9): return x / (np.max(np.abs(x)) + 1e-9) * peak
def pad(x, n):
    out = np.zeros(n); out[:min(n, len(x))] = x[:n]; return out
def place(buf, x, at):
    i = int(at * SR); n = min(len(x), len(buf) - i)
    if n > 0: buf[i:i + n] += x[:n]

def s_tooth_click(rng):
    n = int(SR * 0.07); x = hp(noise(n, rng), 1800) * env_exp(n, 9) * 0.8
    x += np.sin(2 * np.pi * 2400 * t_(0.07)) * env_exp(n, 12) * 0.5
    return norm(x)

def s_tooth_plastic(rng):
    d = 0.16; n = int(SR * d)
    x = sweep(720, 330, d) * env_exp(n, 7) + bp(noise(n, rng), 800, 3500) * env_exp(n, 14) * 0.5
    x += 0.35 * np.sin(2 * np.pi * 1180 * t_(d)) * env_exp(n, 10)
    return norm(x)

def s_toy_mechanism(rng):
    buf = np.zeros(int(SR * 0.9)); at = 0.0; gap = 0.11
    for k in range(7):
        c = hp(noise(int(SR * 0.025), rng), 2500) * env_exp(int(SR * 0.025), 8)
        place(buf, c * (0.5 + 0.08 * k), at); at += gap; gap *= 0.86
    place(buf, sweep(260, 140, 0.25) * env_exp(int(SR * 0.25), 6) * 0.7, at)
    return norm(buf)

def s_tooth_pop(rng):
    d = 0.13; n = int(SR * d)
    x = sweep(260, 980, d) * env_exp(n, 6) + hp(noise(n, rng), 3000) * env_exp(n, 30) * 0.3
    return norm(x)

def s_mouth_open(rng):
    d = 0.38; n = int(SR * d)
    f = np.linspace(180, 420, n) * (1 + 0.04 * np.sin(2 * np.pi * 38 * t_(d)))
    x = lp(saw(f, d), 1400) * np.hanning(n) * 0.6 + bp(noise(n, rng), 600, 2500) * np.hanning(n) * 0.25
    c = hp(noise(int(SR * 0.04), rng), 1500) * env_exp(int(SR * 0.04), 7)
    buf = np.zeros(int(SR * 0.5)); place(buf, x, 0); place(buf, c * 0.9, d); return norm(buf)

def s_mouth_close(rng):
    d = 0.30; n = int(SR * d)
    f = np.linspace(420, 170, n)
    x = lp(saw(f, d), 1400) * np.hanning(n) * 0.6 + bp(noise(n, rng), 600, 2500) * np.hanning(n) * 0.25
    clack = (hp(noise(int(SR * 0.08), rng), 900) * env_exp(int(SR * 0.08), 8) +
             sweep(500, 200, 0.08) * env_exp(int(SR * 0.08), 8))
    buf = np.zeros(int(SR * 0.5)); place(buf, x, 0); place(buf, clack * 1.3, d); return norm(buf)

def s_croc_bite(rng):
    buf = np.zeros(int(SR * 0.7))
    for at, amp in ((0.0, 1.0), (0.16, 0.75)):
        n = int(SR * 0.18)
        snap = hp(noise(n, rng), 700) * env_exp(n, 10) + sweep(160, 55, 0.18) * env_exp(n, 7) * 1.4
        snap += lp(noise(n, rng), 400) * env_exp(n, 6) * 0.8
        place(buf, snap * amp, at)
    rattle = bp(noise(int(SR * 0.3), rng), 1500, 5000) * env_exp(int(SR * 0.3), 9) * 0.35
    place(buf, rattle, 0.3)
    return norm(buf, 0.95)

def s_scream(rng):
    d = 0.85; n = int(SR * d); t = t_(d)
    f0 = 520 + 700 * np.sin(np.pi * np.clip(t / 0.35, 0, 1)) ** 0.7 - 250 * np.clip((t - 0.35) / 0.5, 0, 1)
    f0 = f0 * (1 + 0.03 * np.sin(2 * np.pi * 9 * t))
    x = saw(f0, d)
    x = bp(x, 500, 3200) + 0.6 * bp(x, 1200, 2800)
    x += 0.15 * bp(noise(n, rng), 1500, 5000)
    e = np.minimum(1, t / 0.03) * np.clip(1 - (t - 0.55) / 0.3, 0, 1)
    return norm(x * e, 0.9)

def s_thunder(rng):
    d = 2.2; n = int(SR * d); t = t_(d)
    crack = hp(noise(int(SR * 0.25), rng), 900) * env_exp(int(SR * 0.25), 6)
    rum = lp(noise(n, rng), 220) * (np.exp(-t * 1.5) * (0.7 + 0.3 * np.sin(2 * np.pi * 6 * t) ** 2))
    rum += lp(noise(n, rng), 90) * np.exp(-t * 1.1) * 1.2
    buf = np.zeros(n); place(buf, crack * 0.9, 0); buf += rum * 1.1
    return norm(buf, 0.95)

def s_electric(rng):
    d = 0.9; n = int(SR * d); t = t_(d)
    am = (np.sign(np.sin(2 * np.pi * 95 * t)) * 0.5 + 0.5) * (0.5 + 0.5 * np.sin(2 * np.pi * 17 * t))
    x = hp(noise(n, rng), 1500) * am
    x += 0.4 * lp(saw(np.full(n, 120.0), d), 900) * np.exp(-t * 1.6)
    x += 0.3 * sweep(3000, 700, d) * np.exp(-t * 2.5)
    x *= np.minimum(1, t / 0.01) * np.clip(1 - (t - 0.6) / 0.3, 0, 1)
    return norm(x, 0.85)

def s_round_start(rng):
    buf = np.zeros(int(SR * 0.9))
    for k, f in enumerate((523.25, 659.25, 783.99)):
        d = 0.5; t = t_(d)
        bell = (np.sin(2 * np.pi * f * t) + 0.4 * np.sin(2 * np.pi * f * 2.76 * t) +
                0.25 * np.sin(2 * np.pi * f * 5.4 * t)) * np.exp(-t * 6)
        place(buf, bell * 0.6, 0.11 * k)
    return norm(buf, 0.85)

SOUNDS = {
    "tooth_click": s_tooth_click, "tooth_plastic": s_tooth_plastic, "toy_mechanism": s_toy_mechanism,
    "tooth_pop": s_tooth_pop, "mouth_open": s_mouth_open, "mouth_close": s_mouth_close,
    "croc_bite": s_croc_bite, "scream": s_scream, "thunder": s_thunder,
    "electric": s_electric, "round_start": s_round_start,
}

def build_sounds():
    rng = np.random.default_rng(1234)
    outdir = os.path.join(ASSETS, "sounds"); os.makedirs(outdir, exist_ok=True)
    for name, fn in SOUNDS.items():
        data = fn(rng)
        data = np.concatenate([data, np.zeros(int(SR * 0.02))])
        with tempfile.TemporaryDirectory() as td:
            wav = os.path.join(td, name + ".wav")
            wavfile.write(wav, SR, (np.clip(data, -1, 1) * 32767).astype(np.int16))
            out = os.path.join(outdir, name + ".ogg")
            subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", wav, "-ac", "1",
                            "-c:a", "libvorbis", "-q:a", "5", out], check=True)
        print("sound   ->", out, f"({len(data) / SR:.2f}s)")

if __name__ == "__main__":
    build_texture()
    build_sounds()
