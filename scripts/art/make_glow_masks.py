"""Emissive glow masks for the combat enemies (0.4.0, package B1).

For each enemy texture used in combat, extract the ember pixels (saturated orange/yellow, bright) into an alpha mask that the app draws
additively over the sprite with a slowly pulsing alpha. Presentation only: nothing here is read by the engine.

    python -I scripts/art/make_glow_masks.py            # writes res/drawable-nodpi/<name>_glow.png
    python -I scripts/art/make_glow_masks.py --preview DIR   # also writes DIR/<name>_glow_preview.png (sprite, mask, additive result)

Mask format: RGBA, RGB = white, A = ember intensity (0..255), half resolution (the app draws it scaled up), same aspect as the sprite.
Each pose of an enemy (EnemyVisualSpec) has its own mask: add the pose texture to PARAMS when it exists.

Selection per pixel (all thresholds per texture, see PARAMS):
    hue in [hue_lo, hue_hi] degrees   (orange .. yellow; excludes the crimson cloak and cool greens/blues)
    saturation >= sat_lo (soft ramp to sat_lo + sat_ramp)
    value      >= val_lo (soft ramp to val_hi)
    intensity  = hue_gate * sat_ramp * val_ramp
The core mask is blurred by `core_blur` px (full resolution) and a wider halo (`halo_blur`, weight `halo_gain`) is merged with max(),
so the additive pass blooms a little outside the fissures. Everything is restricted to a slightly dilated sprite silhouette.
"""
from __future__ import annotations

import argparse
from pathlib import Path

import numpy as np
from PIL import Image, ImageFilter

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "android/app/src/main/res/drawable-nodpi"

# hue in degrees, sat/val in 0..1. Tuned by eye on the preview sheets (see docs/imersao-inimigos-0.4.md, validation notes).
PARAMS = {
    # Kael: bronze armour is hue ~25-30, S ~.5-.6, V < .6; cloak is hue < 10. Only the hot fissures/sword/eyes pass.
    "enemy_kael_painted": dict(hue_lo=12, hue_hi=62, sat_lo=.58, sat_ramp=.14, val_lo=.60, val_hi=.88, core_blur=1.4, halo_blur=9, halo_gain=.55),
    # Sentinela de Lasca: gilded brass armour reads orange but dimmer than the lava veins.
    "enemy_sentinel_painted": dict(hue_lo=14, hue_hi=60, sat_lo=.60, sat_ramp=.14, val_lo=.64, val_hi=.90, core_blur=1.4, halo_blur=9, halo_gain=.55),
    # Sentinela Ancestral: verdigris armour (hue > 100) is naturally excluded.
    "sprite_sentinela_ancestral": dict(hue_lo=14, hue_hi=62, sat_lo=.58, sat_ramp=.14, val_lo=.64, val_hi=.90, core_blur=1.4, halo_blur=9, halo_gain=.55),
    # Eco-Lobo (whole painting since 0.4.0; the old 7-piece rig and its source texture are retired): ember veins in dark grey fur, glowing eyes.
    "sprite_eco_lobo_v2": dict(hue_lo=10, hue_hi=64, sat_lo=.58, sat_ramp=.15, val_lo=.62, val_hi=.90, core_blur=1.6, halo_blur=10, halo_gain=.55),
    # Lote 5 (scripts/art/key_lote5.py): the poses were painted from the v2 sprites, so since 0.5 Kael and the Lasca rest on the v2 paintings too
    # (same rendering in every pose) and each pose carries its own mask. Same thresholds as the painting family they belong to.
    "sprite_kael_v2": dict(hue_lo=12, hue_hi=62, sat_lo=.58, sat_ramp=.14, val_lo=.60, val_hi=.88, core_blur=1.4, halo_blur=9, halo_gain=.55),
    "sprite_kael_preparo": dict(hue_lo=12, hue_hi=62, sat_lo=.58, sat_ramp=.14, val_lo=.60, val_hi=.88, core_blur=1.4, halo_blur=9, halo_gain=.55),
    "sprite_kael_golpe": dict(hue_lo=12, hue_hi=62, sat_lo=.58, sat_ramp=.14, val_lo=.60, val_hi=.88, core_blur=1.4, halo_blur=9, halo_gain=.55),
    # Phase 2 is mostly fire: a higher value floor keeps the mask on the hottest cracks instead of washing the whole figure.
    "sprite_kael_fase2": dict(hue_lo=12, hue_hi=62, sat_lo=.62, sat_ramp=.14, val_lo=.72, val_hi=.95, core_blur=1.4, halo_blur=9, halo_gain=.45),
    "sprite_kael_fase2_preparo": dict(hue_lo=12, hue_hi=62, sat_lo=.62, sat_ramp=.14, val_lo=.72, val_hi=.95, core_blur=1.4, halo_blur=9, halo_gain=.45),
    "sprite_sentinela_v2": dict(hue_lo=14, hue_hi=60, sat_lo=.60, sat_ramp=.14, val_lo=.64, val_hi=.90, core_blur=1.4, halo_blur=9, halo_gain=.55),
    "sprite_sentinela_golpe": dict(hue_lo=14, hue_hi=60, sat_lo=.60, sat_ramp=.14, val_lo=.64, val_hi=.90, core_blur=1.4, halo_blur=9, halo_gain=.55),
    "sprite_eco_lobo_bote": dict(hue_lo=10, hue_hi=64, sat_lo=.58, sat_ramp=.15, val_lo=.62, val_hi=.90, core_blur=1.6, halo_blur=10, halo_gain=.55),
}


def smooth(x: np.ndarray, lo: float, hi: float) -> np.ndarray:
    t = np.clip((x - lo) / max(hi - lo, 1e-6), 0.0, 1.0)
    return t * t * (3 - 2 * t)


def ember_intensity(rgba: np.ndarray, p: dict) -> np.ndarray:
    rgb = rgba[..., :3]
    alpha = rgba[..., 3]
    mx = rgb.max(-1)
    mn = rgb.min(-1)
    delta = mx - mn
    sat = np.where(mx > 0, delta / np.maximum(mx, 1e-6), 0.0)
    r, g, b = rgb[..., 0], rgb[..., 1], rgb[..., 2]
    hue = np.zeros_like(mx)
    nz = delta > 1e-6
    rmax = nz & (mx == r)
    gmax = nz & (mx == g) & ~rmax
    bmax = nz & ~rmax & ~gmax
    hue[rmax] = (60 * ((g - b)[rmax] / delta[rmax])) % 360
    hue[gmax] = 60 * ((b - r)[gmax] / delta[gmax]) + 120
    hue[bmax] = 60 * ((r - g)[bmax] / delta[bmax]) + 240
    hue_gate = smooth(hue, p["hue_lo"] - 4, p["hue_lo"] + 4) * (1 - smooth(hue, p["hue_hi"] - 4, p["hue_hi"] + 4))
    sat_gate = smooth(sat, p["sat_lo"], p["sat_lo"] + p["sat_ramp"])
    val_gate = smooth(mx, p["val_lo"], p["val_hi"])
    return hue_gate * sat_gate * val_gate * (alpha > 0.5)


def blur(a: np.ndarray, radius: float) -> np.ndarray:
    img = Image.fromarray((np.clip(a, 0, 1) * 255).astype(np.uint8), "L").filter(ImageFilter.GaussianBlur(radius))
    return np.asarray(img).astype(np.float32) / 255


def build_mask(name: str) -> tuple[Image.Image, np.ndarray]:
    p = PARAMS[name]
    src = Image.open(RES / f"{name}.png").convert("RGBA")
    rgba = np.asarray(src).astype(np.float32) / 255
    core = ember_intensity(rgba, p)
    core_b = blur(core, p["core_blur"])
    halo = blur(core, p["halo_blur"]) * p["halo_gain"]
    mask = np.maximum(core_b, halo)
    # Keep the bloom near the figure: a dilated silhouette (MaxFilter) limits it to ~24 px around the sprite.
    sil = Image.fromarray((rgba[..., 3] > .5).astype(np.uint8) * 255, "L").filter(ImageFilter.MaxFilter(25)).filter(ImageFilter.GaussianBlur(6))
    mask = mask * (np.asarray(sil).astype(np.float32) / 255)
    half = Image.fromarray((np.clip(mask, 0, 1) * 255).astype(np.uint8), "L").resize((src.width // 2, src.height // 2), Image.LANCZOS)
    out = Image.new("RGBA", half.size, (255, 255, 255, 0))
    out.putalpha(half)
    return out, core


def preview(name: str, mask: Image.Image, directory: Path) -> None:
    src = Image.open(RES / f"{name}.png").convert("RGBA")
    big = mask.resize(src.size, Image.BILINEAR)
    a = np.asarray(big.getchannel("A")).astype(np.float32) / 255
    base = Image.new("RGBA", src.size, (30, 30, 40, 255))
    base.alpha_composite(src)
    base_f = np.asarray(base).astype(np.float32)[..., :3]
    warm = np.array([255, 150, 60], np.float32)
    panels = [Image.fromarray(np.asarray(base)[..., :3].astype(np.uint8))]
    panels.append(Image.fromarray((a * 255).astype(np.uint8)).convert("RGB"))
    for level in (.5, 1.0):
        lit = np.clip(base_f + warm * (a * level)[..., None], 0, 255)
        panels.append(Image.fromarray(lit.astype(np.uint8)))
    w = sum(max(1, p.width * 420 // p.height) for p in panels)
    sheet = Image.new("RGB", (w, 420))
    x = 0
    for p in panels:
        q = p.resize((max(1, p.width * 420 // p.height), 420), Image.LANCZOS)
        sheet.paste(q, (x, 0))
        x += q.width
    sheet.save(directory / f"{name}_glow_preview.png")


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--preview", type=Path, default=None)
    args = ap.parse_args()
    for name in PARAMS:
        mask, core = build_mask(name)
        target = RES / f"{name}_glow.png"
        mask.save(target, optimize=True)
        covered = (core > .5).mean()
        # Brightest compact blob of the upper half, as fractions of the image (used as the "core" anchor of the Sentinela Ancestral).
        ys, xs = np.nonzero(blur(core, 18)[: core.shape[0] // 2] > 0)
        peak = np.unravel_index(np.argmax(blur(core, 18)[: core.shape[0] // 2]), (core.shape[0] // 2, core.shape[1]))
        print(f"{target.name}: {mask.size}, ember pixels {covered:.2%} of image, {target.stat().st_size // 1024} KiB, "
              f"upper-half peak at x={peak[1] / core.shape[1]:.3f} y={peak[0] / core.shape[0]:.3f}")
        if args.preview:
            args.preview.mkdir(parents=True, exist_ok=True)
            preview(name, mask, args.preview)


if __name__ == "__main__":
    main()
