"""Chroma key + alignment of the lote 5 enemy poses (Google Flow, flat #00FF00) to the resting sprites.

    python -I scripts/art/key_lote5.py                     # writes res/drawable-nodpi/<pose>.png and bg_kael_entrada.jpg
    python -I scripts/art/key_lote5.py --sheet DIR         # also writes DIR/lote5_contact_sheet.png (idle vs pose, dark/light, baseline)
    python -I scripts/art/key_lote5.py --measure           # only prints the measurements used for the alignment

Then run scripts/art/make_glow_masks.py to (re)generate the <pose>_glow.png ember masks (the new poses are in its PARAMS).

Key (per pixel, values 0..1):
    d      = g - max(r, b)                         green dominance; the flat background sits at d_bg ~ .93-.97 (measured on the border)
    alpha  = 1 - smoothstep(.02, .50, d)            soft alpha: fire and smoke blended into the green come out semi-transparent
    colour = (C - (1 - alpha) * G) / alpha         un-mix the background colour G out of the semi-transparent edge
    g      = min(g, max(r, b))                     despill (no figure of this batch has a legitimately green-dominant pixel)
    g      = min(g, .6 r + .2 b) where d > 0          fire despill: green-tinted flame edges become dark orange, not olive
    alpha  = min(alpha, blur(erode(alpha, 1 px)))  kills the 1 px JPEG fringe and feathers the edge
    components of alpha > .25 smaller than SPECK_PX are removed (green-noise specks; real embers are kept)

Alignment (the swap between poses must not jump): every pose is placed on the canvas of its resting sprite (same size, so the app's Fit /
BottomCenter box keeps the same scale), with
    * the feet baseline (lowest row where the figure is at least FEET_MIN_FRAC of the width wide: thin sword tips do not count) on the idle's,
    * the horizontal anchor (alpha centroid of the boot band, FEET_BAND of the body height above the baseline) on the idle's,
    * the scale that makes the body height (baseline -> top of the head) equal to the idle's. The head top is the bbox top unless a raised
      weapon is above it; then it is given per pose (`head_top`, source pixel row, read off the --measure previews) and checked on the sheet.
A pose whose raised weapon or flaring cape would leave the idle canvas gets transparent margin: rows on top and the same number of columns on
each side (printed as fractions of the idle size; the app's PoseArt.extraTop / extraSide carry them so the figure keeps the idle's scale). Presentation only: nothing here is read by the engine.
"""
from __future__ import annotations

import argparse
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from scipy import ndimage

ROOT = Path(__file__).resolve().parents[2]
SRC = ROOT / "assets-staging/inimigos/referencias"
RES = ROOT / "android/app/src/main/res/drawable-nodpi"

SPECK_PX = 40
# Green dominance where the soft alpha starts to fall / reaches 0. A low ALPHA_HI drops the olive glow that the painted flames leave in the
# green (a dark orange outline mixed with green is olive, and no un-mix recovers it); the app draws its own additive ember glow.
ALPHA_LO, ALPHA_HI = .02, .50
FEET_MIN_FRAC = .045
FEET_BAND = .07

# out name -> source, resting sprite, overrides. head_top: source row of the top of the head (only where a raised weapon is the bbox top).
# dx/dy/scale_mul: final hand nudges in idle pixels after looking at the contact sheet (0 / 1 when the automatic measure was right).
POSES: dict[str, dict] = {
    "sprite_kael_preparo": dict(src="k1", idle="sprite_kael_v2", head_top=413, scale_mul=.88),
    "sprite_kael_golpe": dict(src="k2", idle="sprite_kael_v2", head_top=530, scale_mul=.88),
    "sprite_kael_fase2": dict(src="k3", idle="sprite_kael_v2", head_top=60),
    "sprite_kael_fase2_preparo": dict(src="k4", idle="sprite_kael_v2", head_top=430, scale_mul=.88),
    "sprite_eco_lobo_bote": dict(src="e1", idle="sprite_eco_lobo_v2", dx=-80),
    "sprite_sentinela_golpe": dict(src="e2", idle="sprite_sentinela_v2", head_top=465),
}


def smoothstep(x: np.ndarray, lo: float, hi: float) -> np.ndarray:
    t = np.clip((x - lo) / max(hi - lo, 1e-6), 0, 1)
    return t * t * (3 - 2 * t)


def key(path: Path) -> np.ndarray:
    """Green JPG -> float RGBA (straight alpha)."""
    c = np.asarray(Image.open(path).convert("RGB")).astype(np.float32) / 255
    d = c[..., 1] - np.maximum(c[..., 0], c[..., 2])
    border = np.concatenate([c[:8].reshape(-1, 3), c[-8:].reshape(-1, 3), c[:, :8].reshape(-1, 3), c[:, -8:].reshape(-1, 3)])
    bd = border[:, 1] - np.maximum(border[:, 0], border[:, 2])
    bg_mask = bd > .6
    g_col = np.median(border[bg_mask], 0)
    d_bg = float(np.median(bd[bg_mask]))
    alpha = 1 - smoothstep(d, ALPHA_LO, min(ALPHA_HI, d_bg - .08))
    a = np.maximum(alpha, 1e-3)[..., None]
    fg = np.clip((c - (1 - alpha)[..., None] * g_col) / a, 0, 1)
    fg[..., 1] = np.minimum(fg[..., 1], np.maximum(fg[..., 0], fg[..., 2]))
    # Fire despill: flames and sparks blended into the green un-mix to an olive yellow. Wherever the source pixel was green-dominant at all
    # (d > 0: a legit orange has g < r, the blue-grey stone has g < b), pull green down toward a warm orange (g <= .6 r + .2 b).
    warm = np.minimum(fg[..., 1], .6 * fg[..., 0] + .2 * fg[..., 2])
    w_edge = smoothstep(d, -.01, .05)
    fg[..., 1] = fg[..., 1] * (1 - w_edge) + warm * w_edge
    # ...and no lilac haze: a warm edge has no more blue than green.
    fg[..., 2] = fg[..., 2] * (1 - w_edge) + np.minimum(fg[..., 2], fg[..., 1]) * w_edge
    # Erode 1 px, feather, never grow.
    er = ndimage.grey_erosion(alpha, size=(3, 3))
    er = ndimage.gaussian_filter(er, .8)
    alpha = np.minimum(alpha, er)
    alpha[alpha < .02] = 0
    lab, n = ndimage.label(alpha > .25, structure=np.ones((3, 3)))
    if n:
        sizes = ndimage.sum(np.ones_like(alpha), lab, index=np.arange(1, n + 1))
        small = np.isin(lab, np.nonzero(sizes < SPECK_PX)[0] + 1)
        # Remove the speck and its faint halo (pixels whose only solid neighbour was the speck).
        halo = ndimage.binary_dilation(small, iterations=2) & ~ndimage.binary_dilation((alpha > .25) & ~small, iterations=2)
        alpha[small | halo] = 0
    out = np.dstack([fg, alpha])
    out[alpha == 0, :3] = 0
    return out


def load_rgba(path: Path) -> np.ndarray:
    return np.asarray(Image.open(path).convert("RGBA")).astype(np.float32) / 255


def measure(rgba: np.ndarray, head_top: int | None = None) -> dict:
    a = rgba[..., 3] > .5
    h, w = a.shape
    rows = a.sum(1)
    ys = np.nonzero(rows)[0]
    xs = np.nonzero(a.sum(0))[0]
    feet = int(np.nonzero(rows >= FEET_MIN_FRAC * w)[0].max())
    top = int(ys.min()) if head_top is None else head_top
    body = feet - top
    band = a[max(0, feet - int(FEET_BAND * body)): feet + 1]
    bx = np.nonzero(band)[1]
    anchor = float((bx.min() + bx.max()) / 2)
    return dict(feet=feet, top=top, bbox_top=int(ys.min()), bbox=(int(xs.min()), int(ys.min()), int(xs.max()), int(ys.max())), body=body, anchor_x=anchor)


def align(pose: np.ndarray, pm: dict, idle_size: tuple[int, int], im: dict, cfg: dict) -> tuple[Image.Image, int, int, float]:
    """The pose on the idle canvas. When a raised weapon or a flaring cape would leave it, transparent margin is added: `top` rows above and
    `side` columns on BOTH sides (symmetric, so the bottom centre of the canvas, the app's transform origin, stays the idle's). Returns
    (image, top, side, scale)."""
    s = im["body"] / pm["body"] * cfg.get("scale_mul", 1.0)
    w, h = idle_size
    # Pose pixel (x, y) -> idle canvas (anchor_i + (x - anchor_p) * s + dx, feet_i + (y - feet_p) * s + dy)
    tx = im["anchor_x"] - pm["anchor_x"] * s + cfg.get("dx", 0)
    ty = im["feet"] - pm["feet"] * s + cfg.get("dy", 0)
    x0, y0, x1, y1 = pm["bbox"]
    margin = 6
    top = int(np.ceil(max(0.0, margin - (y0 * s + ty))))
    side = int(np.ceil(max(0.0, margin - (x0 * s + tx), (x1 * s + tx) - (w - margin))))
    # Small overflows (a flame tip) are clipped instead of growing the canvas.
    if top <= cfg.get("clip_top", 16):
        top = 0
    if side <= cfg.get("clip_side", 4):
        side = 0
    tx += side
    ty += top
    W, H = w + 2 * side, h + top
    # Premultiplied resampling: no dark/green halo from the transparent pixels.
    pre = pose.copy()
    pre[..., :3] *= pre[..., 3:4]
    chans = []
    for k in range(4):
        ch = Image.fromarray(np.ascontiguousarray(pre[..., k]).astype(np.float32), "F")
        chans.append(np.asarray(ch.transform((W, H), Image.AFFINE, (1 / s, 0, -tx / s, 0, 1 / s, -ty / s), resample=Image.BICUBIC)))
    out = np.dstack(chans)
    out[..., 3] = np.clip(out[..., 3], 0, 1)
    rgb = np.where(out[..., 3:4] > 1e-4, out[..., :3] / np.maximum(out[..., 3:4], 1e-4), 0)
    out = np.dstack([np.clip(rgb, 0, 1), out[..., 3]])
    out[out[..., 3] < 1 / 255] = 0
    return Image.fromarray((out * 255).round().astype(np.uint8), "RGBA"), top, side, s


def save_png(img: Image.Image, path: Path) -> Image.Image:
    """Palette PNG (256 RGBA colours, Floyd-Steinberg): ~0.3 MB instead of ~1.5 MB per pose, no visible banding on the painted figures."""
    q = img.quantize(256, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.FLOYDSTEINBERG)
    q.save(path, optimize=True)
    return Image.open(path).convert("RGBA")


def entrance(out: Path) -> None:
    src = Image.open(SRC / "k5.jpg").convert("RGB")
    # 1536x2752 (~9:16) -> 1080x1920: scale to width, centre-crop the height (the helmet stays in the upper third).
    s = 1080 / src.width
    r = src.resize((1080, round(src.height * s)), Image.LANCZOS)
    top = (r.height - 1920) // 2
    r.crop((0, top, 1080, top + 1920)).save(out, quality=85, optimize=True, progressive=True)


def contact_sheet(results: dict[str, tuple[Image.Image, int, int]], directory: Path) -> Path:
    tiles = []
    H = 560
    for name, (img, extra, side) in results.items():
        idle_name = POSES[name]["idle"]
        idle = Image.open(RES / f"{idle_name}.png").convert("RGBA")
        # Same extra top on the idle so both sit on the same canvas.
        if extra or side:
            pad = Image.new("RGBA", (idle.width + 2 * side, idle.height + extra), (0, 0, 0, 0))
            pad.paste(idle, (side, extra))
            idle = pad
        im = measure(load_rgba(RES / f"{idle_name}.png"))
        feet = im["feet"] + extra
        for bg in ((24, 22, 30), (226, 222, 214)):
            row = []
            for fig in (idle, img):
                base = Image.new("RGBA", fig.size, bg + (255,))
                base.alpha_composite(fig)
                dr = ImageDraw.Draw(base)
                dr.line([(0, feet), (fig.width, feet)], fill=(255, 40, 40, 255), width=3)
                dr.line([(im["anchor_x"] + side, 0), (im["anchor_x"] + side, fig.height)], fill=(40, 160, 255, 255), width=2)
                dr.line([(0, im["top"] + extra), (fig.width, im["top"] + extra)], fill=(255, 200, 0, 255), width=2)
                if extra or side:
                    dr.rectangle([side, extra, side + fig.width - 2 * side - 1, fig.height - 1], outline=(160, 160, 160, 255), width=1)
                row.append(base.convert("RGB"))
            # Onion skin: idle outline over the pose.
            edge = idle.getchannel("A").point(lambda v: 255 if v > 128 else 0).filter(ImageFilter.FIND_EDGES).filter(ImageFilter.MaxFilter(5))
            onion = row[1].copy()
            onion.paste((0, 255, 255), (0, 0), edge)
            row.append(onion)
            tiles.append([t.resize((t.width * H // t.height, H), Image.LANCZOS) for t in row])
    width = max(sum(t.width for t in r) for r in tiles)
    sheet = Image.new("RGB", (width, H * len(tiles)), (0, 0, 0))
    for i, r in enumerate(tiles):
        x = 0
        for t in r:
            sheet.paste(t, (x, i * H))
            x += t.width
    path = directory / "lote5_contact_sheet.jpg"
    sheet.save(path, quality=88)
    # One readable sheet per pose too (dark + light rows).
    for k, name in enumerate(results):
        part = sheet.crop((0, 2 * k * H, width, 2 * k * H + 2 * H))
        part.save(directory / f"lote5_sheet_{name}.jpg", quality=90)
    return path


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--sheet", type=Path, default=None)
    ap.add_argument("--measure", action="store_true")
    ap.add_argument("--only", nargs="*", default=None)
    args = ap.parse_args()
    results = {}
    for name, cfg in POSES.items():
        if args.only and name not in args.only:
            continue
        keyed = key(SRC / f"{cfg['src']}.jpg")
        pm = measure(keyed, cfg.get("head_top"))
        idle = load_rgba(RES / f"{cfg['idle']}.png")
        im = measure(idle, cfg.get("idle_head_top"))
        if args.measure:
            print(f"{name}: pose {pm}  idle {im}")
            if args.sheet:
                args.sheet.mkdir(parents=True, exist_ok=True)
                Image.fromarray((np.clip(keyed, 0, 1) * 255).astype(np.uint8), "RGBA").save(args.sheet / f"keyed_{cfg['src']}.png")
            continue
        img, extra, side, s = align(keyed, pm, (idle.shape[1], idle.shape[0]), im, cfg)
        target = RES / f"{name}.png"
        img = save_png(img, target)
        results[name] = (img, extra, side)
        print(f"{target.name}: {img.size}, scale {s:.3f}, extra top {extra} px = {extra / idle.shape[0]:.4f} of the idle height, "
              f"extra side {side} px = {side / idle.shape[1]:.4f} of the idle width (each side), "
              f"{target.stat().st_size // 1024} KiB")
    if not args.measure and not args.only:
        entrance(RES / "bg_kael_entrada.jpg")
        print(f"bg_kael_entrada.jpg: {(RES / 'bg_kael_entrada.jpg').stat().st_size // 1024} KiB")
    if args.sheet and results:
        args.sheet.mkdir(parents=True, exist_ok=True)
        print("sheet:", contact_sheet(results, args.sheet))


if __name__ == "__main__":
    main()
