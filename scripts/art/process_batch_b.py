"""Pipeline compartilhado do Bloco B (P36 Sentinela Ancestral, P28 Golpe de Forja e P10 Voltéria).

Subcomandos:
    python -I scripts/art/process_batch_b.py --ancestral
    python -I scripts/art/process_batch_b.py --golpe-de-forja
    python -I scripts/art/process_batch_b.py --solvarra-provisorias
    python -I scripts/art/process_batch_b.py --volteria-bgs
    python -I scripts/art/process_batch_b.py --volteria-enemies
    python -I scripts/art/process_batch_b.py --volteria-cards
"""
from __future__ import annotations

import argparse
from pathlib import Path
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont, ImageOps
from scipy import ndimage

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "android" / "app" / "src" / "main" / "res" / "drawable-nodpi"
STAGING = ROOT / "assets-staging"

sys.path.insert(0, str(ROOT / "scripts"))
from diorama_pipeline import key_magenta  # noqa: E402


def _smoothstep(x: np.ndarray, lo: float, hi: float) -> np.ndarray:
    t = np.clip((x - lo) / max(hi - lo, 1e-6), 0.0, 1.0)
    return t * t * (3.0 - 2.0 * t)


def _load_rgba(path: Path) -> np.ndarray:
    return np.asarray(Image.open(path).convert("RGBA"), dtype=np.float32) / 255.0


def _blur(a: np.ndarray, radius: float) -> np.ndarray:
    img = Image.fromarray((np.clip(a, 0.0, 1.0) * 255.0).astype(np.uint8), "L").filter(
        ImageFilter.GaussianBlur(radius)
    )
    return np.asarray(img, dtype=np.float32) / 255.0


def _rgb_to_hsv_arrays(rgb: np.ndarray) -> tuple[np.ndarray, np.ndarray, np.ndarray]:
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
    hue[rmax] = (60.0 * ((g - b)[rmax] / delta[rmax])) % 360.0
    hue[gmax] = 60.0 * ((b - r)[gmax] / delta[gmax]) + 120.0
    hue[bmax] = 60.0 * ((r - g)[bmax] / delta[bmax]) + 240.0
    return hue, sat, mx


def _build_glow_mask(
    img: Image.Image,
    hue_ranges: list[tuple[float, float]],
    sat_lo: float,
    sat_ramp: float,
    val_lo: float,
    val_hi: float,
    core_blur: float = 1.4,
    halo_blur: float = 9.0,
    halo_gain: float = 0.55,
) -> Image.Image:
    rgba = np.asarray(img.convert("RGBA"), dtype=np.float32) / 255.0
    rgb = rgba[..., :3]
    alpha = rgba[..., 3]
    hue, sat, mx = _rgb_to_hsv_arrays(rgb)
    hue_gate = np.zeros_like(mx)
    for lo, hi in hue_ranges:
        g = _smoothstep(hue, lo - 4.0, lo + 4.0) * (1.0 - _smoothstep(hue, hi - 4.0, hi + 4.0))
        hue_gate = np.maximum(hue_gate, g)
    sat_gate = _smoothstep(sat, sat_lo, sat_lo + sat_ramp)
    val_gate = _smoothstep(mx, val_lo, val_hi)
    ember_core = hue_gate * sat_gate * val_gate * (alpha > 0.5)
    # Miolo branco-amarelado incandescente (baixa saturacao HSV no centro do nucleo e das brasas).
    warm_hood = (
        np.asarray(
            Image.fromarray((ember_core > 0.15).astype(np.uint8) * 255, "L").filter(ImageFilter.MaxFilter(15)),
            dtype=np.float32,
        )
        / 255.0
    )
    white_hot = (
        _smoothstep(mx, 0.80, 0.94)
        * _smoothstep(rgb[..., 0], 0.86, 0.96)
        * _smoothstep(rgb[..., 1], 0.70, 0.88)
        * (rgb[..., 0] >= rgb[..., 1] - 0.04)
        * (rgb[..., 1] >= rgb[..., 2] + 0.04)
        * (alpha > 0.5)
        * warm_hood
    )
    core = np.maximum(ember_core, white_hot)
    core_b = _blur(core, core_blur)
    halo = _blur(core, halo_blur) * halo_gain
    mask = np.maximum(core_b, halo)
    # Silhueta justa ao sprite opaco: evita vazamento fora do recorte.
    sil = _blur((alpha > 0.35).astype(np.float32), 1.5) * (alpha > 0.08)
    mask = mask * sil
    half = Image.fromarray((np.clip(mask, 0.0, 1.0) * 255.0).astype(np.uint8), "L").resize(
        (max(1, img.width // 2), max(1, img.height // 2)), Image.Resampling.LANCZOS
    )
    out = Image.new("RGBA", half.size, (255, 255, 255, 0))
    out.putalpha(half)
    return out


def _key_green_volteria(path: Path, alpha_lo: float = 0.04, alpha_hi: float = 0.48) -> np.ndarray:
    """Chroma-key verde (#00FF00) preservando ciano (#3FD6E0), magenta (#D9479A) e cromo."""
    c = np.asarray(Image.open(path).convert("RGB"), dtype=np.float32) / 255.0
    d = c[..., 1] - np.maximum(c[..., 0], c[..., 2])
    border = np.concatenate([
        c[:12].reshape(-1, 3), c[-12:].reshape(-1, 3),
        c[:, :12].reshape(-1, 3), c[:, -12:].reshape(-1, 3),
    ])
    bd = border[:, 1] - np.maximum(border[:, 0], border[:, 2])
    bg_mask = bd > 0.50
    if np.any(bg_mask):
        g_col = np.median(border[bg_mask], axis=0)
        d_bg = float(np.median(bd[bg_mask]))
    else:
        g_col = np.array([0.0, 1.0, 0.0], dtype=np.float32)
        d_bg = 0.92
    alpha = 1.0 - _smoothstep(d, alpha_lo, min(alpha_hi, max(alpha_lo + 0.1, d_bg - 0.08)))
    a = np.maximum(alpha, 1e-3)[..., None]
    fg = np.clip((c - (1.0 - alpha)[..., None] * g_col) / a, 0.0, 1.0)
    # Despill apenas onde havia dominancia verde (nao toca em ciano puro onde B >= G nem magenta onde R >= G).
    despill = _smoothstep(d, 0.02, 0.14) * (1.0 - alpha)
    target_g = np.maximum(fg[..., 0], fg[..., 2])
    fg[..., 1] = fg[..., 1] * (1.0 - despill) + np.minimum(fg[..., 1], target_g) * despill

    er = ndimage.grey_erosion(alpha, size=(3, 3))
    er = ndimage.gaussian_filter(er, 0.7)
    alpha = np.minimum(alpha, er)
    alpha[alpha < 0.02] = 0.0
    lab, n = ndimage.label(alpha > 0.25, structure=np.ones((3, 3)))
    if n:
        sizes = ndimage.sum(np.ones_like(alpha), lab, index=np.arange(1, n + 1))
        small = np.isin(lab, np.nonzero(sizes < 50)[0] + 1)
        halo = ndimage.binary_dilation(small, iterations=2) & ~ndimage.binary_dilation(
            (alpha > 0.25) & ~small, iterations=2
        )
        alpha[small | halo] = 0.0
    out = np.dstack([fg, alpha])
    out[alpha == 0, :3] = 0.0
    return out


def _measure_pose(rgba: np.ndarray, feet_min_frac: float = 0.045, feet_band: float = 0.07) -> dict:
    a = rgba[..., 3] > 0.5
    h, w = a.shape
    rows = a.sum(1)
    ys = np.nonzero(rows)[0]
    xs = np.nonzero(a.sum(0))[0]
    feet = int(np.nonzero(rows >= feet_min_frac * w)[0].max())
    top = int(ys.min())
    body = max(1, feet - top)
    band = a[max(0, feet - int(feet_band * body)): feet + 1]
    bx = np.nonzero(band)[1]
    anchor = float((bx.min() + bx.max()) / 2.0) if len(bx) else float((xs.min() + xs.max()) / 2.0)
    return dict(
        feet=feet,
        top=top,
        bbox=(int(xs.min()), int(ys.min()), int(xs.max()), int(ys.max())),
        body=body,
        anchor_x=anchor,
        foot_padding=round(max(0.0, (h - 1 - feet) / h), 4),
        contact_x=round(anchor / w, 4),
    )


def _measure_chest_core(rgba: np.ndarray) -> tuple[float, float] | None:
    a = rgba[..., 3] > 0.5
    h, w = a.shape
    ys = np.nonzero(a.sum(1))[0]
    if not len(ys):
        return None
    top, bot = int(ys.min()), int(ys.max())
    body = max(1, bot - top)
    rgb = rgba[..., :3]
    row_y = np.arange(h)[:, None]
    mask = (
        a
        & (row_y > top + int(0.18 * body))
        & (row_y < top + int(0.55 * body))
        & (rgb[..., 0] > 0.92)
        & (rgb[..., 1] > 0.78)
        & (rgb[..., 2] < 0.55)
    )
    cys, cxs = np.nonzero(mask)
    if not len(cxs):
        return None
    return float(cxs.mean()), float(cys.mean())


def _align_pose_to_idle(
    pose_rgba: np.ndarray,
    pm: dict,
    idle_size: tuple[int, int],
    im: dict,
    clip_top: int = 12,
    clip_side: int = 6,
    override_scale: float | None = None,
    override_tx: float | None = None,
) -> tuple[Image.Image, int, int, float]:
    s = override_scale if override_scale is not None else im["body"] / max(1, pm["body"])
    w, h = idle_size
    tx = override_tx if override_tx is not None else im["anchor_x"] - pm["anchor_x"] * s
    ty = im["feet"] - pm["feet"] * s
    x0, y0, x1, y1 = pm["bbox"]
    margin = 6
    top = int(np.ceil(max(0.0, margin - (y0 * s + ty))))
    side = int(np.ceil(max(0.0, margin - (x0 * s + tx), (x1 * s + tx) - (w - margin))))
    if top <= clip_top:
        top = 0
    if side <= clip_side:
        side = 0
    tx += side
    ty += top
    W, H = w + 2 * side, h + top
    pre = pose_rgba.copy()
    pre[..., :3] *= pre[..., 3:4]
    chans = []
    for k in range(4):
        ch = Image.fromarray(np.ascontiguousarray(pre[..., k]).astype(np.float32), "F")
        chans.append(
            np.asarray(
                ch.transform((W, H), Image.Transform.AFFINE, (1 / s, 0, -tx / s, 0, 1 / s, -ty / s), resample=Image.Resampling.BICUBIC)
            )
        )
    out = np.dstack(chans)
    out[..., 3] = np.clip(out[..., 3], 0.0, 1.0)
    rgb = np.where(out[..., 3:4] > 1e-4, out[..., :3] / np.maximum(out[..., 3:4], 1e-4), 0.0)
    out = np.dstack([np.clip(rgb, 0.0, 1.0), out[..., 3]])
    out[out[..., 3] < 1.0 / 255.0] = 0.0
    img = Image.fromarray((out * 255.0).round().astype(np.uint8), "RGBA")
    return img, top, side, s


def _save_webp_lossless(img: Image.Image, path: Path) -> None:
    img.save(path, "WEBP", lossless=True, method=6)


def _crop_card_7_9_jpeg(src: Path, dst: Path, min_bytes: int = 150_000) -> tuple[int, int]:
    """Receita D3/E1: largura toda, faixa 7:9 centrada verticalmente, 840x1080 LANCZOS, JPEG >= 150 KB sem metadados."""
    im = Image.open(src).convert("RGB")
    w, h = im.size
    target_ratio = 840.0 / 1080.0
    cur_ratio = w / float(h)
    if cur_ratio > target_ratio:
        crop_w = int(round(h * target_ratio))
        x0 = (w - crop_w) // 2
        cropped = im.crop((x0, 0, x0 + crop_w, h))
    else:
        crop_h = int(round(w / target_ratio))
        y0 = max(0, (h - crop_h) // 2)
        cropped = im.crop((0, y0, w, y0 + crop_h))
    out = cropped.resize((840, 1080), Image.Resampling.LANCZOS)
    for q in (88, 90, 92, 94):
        out.save(dst, "JPEG", quality=q, optimize=True)
        if dst.stat().st_size >= min_bytes:
            return out.size[0], dst.stat().st_size
    return out.size[0], dst.stat().st_size


def _font(size: int, bold: bool = False) -> ImageFont.FreeTypeFont | ImageFont.ImageFont:
    try:
        path = r"C:\Windows\Fonts\segoeuib.ttf" if bold else r"C:\Windows\Fonts\segoeui.ttf"
        return ImageFont.truetype(path, size)
    except Exception:
        return ImageFont.load_default()


def _pose_contact_sheet(
    idle_img: Image.Image,
    im: dict,
    poses: list[tuple[str, Image.Image, int, int]],
    out_path: Path,
) -> None:
    H = 520
    rows = []
    for name, img, extra_top, extra_side in poses:
        pad_idle = Image.new("RGBA", (idle_img.width + 2 * extra_side, idle_img.height + extra_top), (0, 0, 0, 0))
        pad_idle.paste(idle_img, (extra_side, extra_top))
        feet = im["feet"] + extra_top
        for bg in ((24, 22, 30), (226, 222, 214)):
            row = []
            for fig in (pad_idle, img):
                base = Image.new("RGBA", fig.size, bg + (255,))
                base.alpha_composite(fig)
                dr = ImageDraw.Draw(base)
                dr.line([(0, feet), (fig.width, feet)], fill=(255, 40, 40, 255), width=3)
                dr.line([(im["anchor_x"] + extra_side, 0), (im["anchor_x"] + extra_side, fig.height)], fill=(40, 160, 255, 255), width=2)
                dr.line([(0, im["top"] + extra_top), (fig.width, im["top"] + extra_top)], fill=(255, 200, 0, 255), width=2)
                row.append(base.convert("RGB"))
            edge = pad_idle.getchannel("A").point(lambda v: 255 if v > 128 else 0).filter(ImageFilter.FIND_EDGES).filter(ImageFilter.MaxFilter(5))
            onion = row[1].copy()
            onion.paste((0, 255, 255), (0, 0), edge)
            row.append(onion)
            tiles = [t.resize((max(1, t.width * H // t.height), H), Image.Resampling.LANCZOS) for t in row]
            rows.append((name, tiles))
    max_w = max(sum(t.width for t in tiles) for _, tiles in rows)
    sheet = Image.new("RGB", (max_w, H * len(rows)), (14, 15, 18))
    dr = ImageDraw.Draw(sheet)
    for i, (name, tiles) in enumerate(rows):
        x = 0
        for t in tiles:
            sheet.paste(t, (x, i * H))
            x += t.width
        dr.text((10, i * H + 8), name, font=_font(20, True), fill=(255, 240, 180))
    out_path.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(out_path, quality=90)


def cmd_ancestral() -> None:
    raw_dir = STAGING / "inimigos" / "raw_p36"
    idle_path = RES / "sprite_sentinela_ancestral.webp"
    idle_img = Image.open(idle_path).convert("RGBA")
    idle_rgba = _load_rgba(idle_path)
    im = _measure_pose(idle_rgba)
    idle_core = _measure_chest_core(idle_rgba)
    idle_core_norm = (round(idle_core[0] / idle_img.width, 4), round(idle_core[1] / idle_img.height, 4)) if idle_core else None
    print(f"IDLE sprite_sentinela_ancestral.webp: size={idle_img.size}, {im}, core={idle_core_norm}")

    pose_specs = [
        ("sprite_sentinela_ancestral_preparo", raw_dir / "sprite_sentinela_ancestral_preparo.png"),
        ("sprite_sentinela_ancestral_golpe", raw_dir / "sprite_sentinela_ancestral_golpe.png"),
    ]
    sheet_items = []
    for name, src in pose_specs:
        if not src.is_file():
            print(f"MISSING {src}")
            continue
        keyed_img = key_magenta(src)
        keyed_rgba = np.asarray(keyed_img, dtype=np.float32) / 255.0
        pm = _measure_pose(keyed_rgba)
        override_scale = None
        override_tx = None
        if name.endswith("_golpe") and idle_core is not None:
            pose_core = _measure_chest_core(keyed_rgba)
            if pose_core is not None:
                # Alinha o golpe pelo eixo do nucleo do peito (+24 px para frente no facing=+1) sem deixar o martelo puxar o tronco.
                x0, _, x1, _ = pm["bbox"]
                max_fit_scale = (idle_img.width - 14) / max(1, x1 - x0)
                override_scale = min(im["body"] / max(1, pm["body"]), max_fit_scale)
                target_core_x = idle_core[0] + 24.0
                tx = target_core_x - pose_core[0] * override_scale
                # Mantem folga minima nas duas bordas dentro de 952 px (extraSide=0).
                tx = max(7.0 - x0 * override_scale, min(idle_img.width - 7.0 - x1 * override_scale, tx))
                override_tx = tx
        aligned, extra_top, extra_side, scale = _align_pose_to_idle(
            keyed_rgba, pm, idle_img.size, im, override_scale=override_scale, override_tx=override_tx
        )
        out_webp = RES / f"{name}.webp"
        _save_webp_lossless(aligned, out_webp)
        glow = _build_glow_mask(aligned, [(14, 62)], sat_lo=0.58, sat_ramp=0.14, val_lo=0.64, val_hi=0.90)
        glow_webp = RES / f"{name}_glow.webp"
        _save_webp_lossless(glow, glow_webp)
        aligned_rgba = np.asarray(aligned, dtype=np.float32) / 255.0
        am = _measure_pose(aligned_rgba)
        ac = _measure_chest_core(aligned_rgba)
        ac_norm = (round(ac[0] / aligned.width, 4), round(ac[1] / aligned.height, 4)) if ac else None
        extra_top_frac = extra_top / idle_img.height
        extra_side_frac = extra_side / idle_img.width
        print(
            f"{name}: out={aligned.size}, scale={scale:.3f}, "
            f"extraTop={extra_top_frac:.4f}f ({extra_top}px), "
            f"extraSide={extra_side_frac:.4f}f ({extra_side}px), "
            f"footPadding={am['foot_padding']:.4f}f, contactX={am['contact_x']:.4f}f, "
            f"core={ac_norm}, webp={out_webp.stat().st_size}B, glow={glow_webp.stat().st_size}B"
        )
        sheet_items.append((name, aligned, extra_top, extra_side))
    if sheet_items:
        sheet_out = raw_dir / "ancestral_poses_sheet.jpg"
        _pose_contact_sheet(idle_img, im, sheet_items, sheet_out)
        evidence_out = ROOT / "entregas" / "evidencias-0.7.0" / "arte-bloco-b" / "ancestral_poses_sheet.jpg"
        evidence_out.parent.mkdir(parents=True, exist_ok=True)
        evidence_out.write_bytes(sheet_out.read_bytes())
        print(f"Contact sheet saved: {sheet_out} & {evidence_out}")


def _save_solvarra_cartas_sheet() -> None:
    has_bronze = (RES / "art_golpe_de_forja_bronze.jpg").is_file()
    items = [
        ("golpe_de_forja (Bronze)", RES / "art_golpe_de_forja_bronze.jpg"),
        ("golpe_de_forja (Prata/base)" if has_bronze else "golpe_de_forja (base)", RES / "art_golpe_de_forja.jpg"),
        ("golpe_de_forja (Ouro)", RES / "art_golpe_de_forja_ouro.jpg"),
        ("bigorna_firme", RES / "art_bigorna_firme.jpg"),
        ("runa_da_fissura", RES / "art_runa_da_fissura.jpg"),
        ("ponte_de_geada", RES / "art_ponte_de_geada.jpg"),
    ]
    present = [(label, p) for label, p in items if p.is_file()]
    if not present:
        return
    cols = 3
    rows_n = (len(present) + cols - 1) // cols
    cw, ch = 280, 360
    pad = 20
    sheet = Image.new("RGB", (pad * 2 + cols * cw + (cols - 1) * 16, 80 + rows_n * (ch + 44)), (14, 15, 18))
    dr = ImageDraw.Draw(sheet)
    dr.text((pad, 20), "P28 · Cartas Definitivas de Solvarra (840×1080)", font=_font(26, True), fill=(255, 224, 150))
    for i, (label, p) in enumerate(present):
        r, c = divmod(i, cols)
        x = pad + c * (cw + 16)
        y = 76 + r * (ch + 44)
        im = Image.open(p).convert("RGB").resize((cw, ch), Image.Resampling.LANCZOS)
        sheet.paste(im, (x, y))
        dr.text((x, y + ch + 8), label, font=_font(16, True), fill=(242, 180, 100))
    out = ROOT / "entregas" / "evidencias-0.7.0" / "arte-bloco-b" / "solvarra_cartas_sheet.jpg"
    out.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(out, quality=92, optimize=True)
    print(f"Solvarra cards sheet saved: {out}")


def _frame_bigorna_calm_bottom(src: Path, dst: Path, min_bytes: int = 150_000) -> tuple[int, int]:
    """Enquadra Bigorna Firme em 840x1080 mantendo ponta da espada/rachaduras acima de 82% e base calma com nevoa."""
    im = Image.open(src).convert("RGB")
    # Remove excesso de nevoa superior (y0=48) e reduz ligeiramente para liberar os 18% inferiores da placa do nome.
    cropped = im.crop((0, 48, im.width, im.height))
    cw, ch = cropped.size  # 896 x 1152 (7:9 exato)
    scale = 0.87
    sw, sh = int(round(cw * scale)), int(round(ch * scale))
    inner = cropped.resize((sw, sh), Image.Resampling.LANCZOS)

    # Fundo continuo extraido das proprias faixas de borda (topo frio escuro, laterais pedra escura, base piso escuro).
    arr = np.asarray(cropped, dtype=np.float32)
    top_col = np.median(arr[:24, :, :], axis=(0, 1))
    bot_col = np.median(arr[-28:, :, :], axis=(0, 1))
    canvas = np.zeros((ch, cw, 3), dtype=np.float32)
    t_y = np.linspace(0.0, 1.0, ch)[:, None, None]
    canvas[:] = top_col * (1.0 - t_y) + bot_col * t_y

    # Estende lateralmente com a cor media das bordas esquerda/direita por linha e aplica blur suave.
    left_strip = np.median(arr[:, :18, :], axis=1)
    right_strip = np.median(arr[:, -18:, :], axis=1)
    ix0 = (cw - sw) // 2
    iy0 = int(round(ch * 0.065))  # cupula comeca ~11% e rachaduras terminam ~82%

    inner_arr = np.asarray(inner, dtype=np.float32)
    bg_img = Image.fromarray(np.clip(canvas, 0, 255).astype(np.uint8), "RGB")
    # Preenche laterais na altura da imagem interna com gradiente horizontal das bordas
    bg_arr = np.asarray(bg_img, dtype=np.float32)
    for dy in range(sh):
        sy = min(ch - 1, int(round(dy / scale)))
        lcol = left_strip[sy]
        rcol = right_strip[sy]
        y_dst = iy0 + dy
        if 0 <= y_dst < ch:
            bg_arr[y_dst, :ix0 + 14] = lcol
            bg_arr[y_dst, ix0 + sw - 14:] = rcol
    bg_blurred = np.asarray(
        Image.fromarray(np.clip(bg_arr, 0, 255).astype(np.uint8), "RGB").filter(ImageFilter.GaussianBlur(18)),
        dtype=np.float32,
    )

    # Mascara de blend suave nas 4 bordas da arte interna para transicao sem emenda.
    mx = np.ones((sh, sw), dtype=np.float32)
    fx, fy_top, fy_bot = 36, 36, 44
    mx[:, :fx] *= np.linspace(0.0, 1.0, fx)[None, :]
    mx[:, -fx:] *= np.linspace(1.0, 0.0, fx)[None, :]
    mx[:fy_top, :] *= np.linspace(0.0, 1.0, fy_top)[:, None]
    mx[-fy_bot:, :] *= np.linspace(1.0, 0.0, fy_bot)[:, None]
    mx = mx[..., None]

    roi = bg_blurred[iy0:iy0 + sh, ix0:ix0 + sw]
    bg_blurred[iy0:iy0 + sh, ix0:ix0 + sw] = inner_arr * mx + roi * (1.0 - mx)

    out = Image.fromarray(np.clip(bg_blurred, 0, 255).astype(np.uint8), "RGB").resize(
        (840, 1080), Image.Resampling.LANCZOS
    )
    for q in (88, 90, 92, 94):
        out.save(dst, "JPEG", quality=q, optimize=True)
        if dst.stat().st_size >= min_bytes:
            return out.size[0], dst.stat().st_size
    return out.size[0], dst.stat().st_size


def cmd_golpe_de_forja() -> None:
    raw_dir = STAGING / "cartas" / "raw_p28"
    bronze = raw_dir / "golpe_de_forja_bronze.png"
    prata = raw_dir / "golpe_de_forja_prata.png"
    ouro = raw_dir / "golpe_de_forja_ouro.png"
    if bronze.is_file() and prata.is_file() and ouro.is_file():
        mapping = [
            (bronze, "art_golpe_de_forja_bronze.jpg"),
            (prata, "art_golpe_de_forja.jpg"),
            (ouro, "art_golpe_de_forja_ouro.jpg"),
        ]
        for src, dst_name in mapping:
            dst = RES / dst_name
            _, size_b = _crop_card_7_9_jpeg(src, dst)
            print(f"{dst_name}: 840x1080, {size_b} bytes")
    elif bronze.is_file():
        dst = RES / "art_golpe_de_forja.jpg"
        _, size_b = _crop_card_7_9_jpeg(bronze, dst)
        print(f"art_golpe_de_forja.jpg (base on-model): 840x1080, {size_b} bytes")
        if not prata.is_file():
            print(f"MISSING {prata}")
        if not ouro.is_file():
            print(f"MISSING {ouro}")
    else:
        print(f"MISSING {bronze}")


def cmd_solvarra_provisorias() -> None:
    raw_dir = STAGING / "cartas" / "raw_p28"
    bigorna = raw_dir / "bigorna_firme.png"
    if bigorna.is_file():
        _, size_b = _frame_bigorna_calm_bottom(bigorna, RES / "art_bigorna_firme.jpg")
        print(f"art_bigorna_firme.jpg: 840x1080, {size_b} bytes")
    else:
        print(f"MISSING {bigorna}")
    for src_name, dst_name in [
        ("runa_da_fissura.png", "art_runa_da_fissura.jpg"),
        ("ponte_de_geada.png", "art_ponte_de_geada.jpg"),
    ]:
        src = raw_dir / src_name
        if not src.is_file():
            print(f"MISSING {src}")
            continue
        dst = RES / dst_name
        _, size_b = _crop_card_7_9_jpeg(src, dst)
        print(f"{dst_name}: 840x1080, {size_b} bytes")


def cmd_volteria_bgs() -> None:
    raw_dir = STAGING / "fundos" / "raw_volteria_1080"
    names = [
        "arena_volteria_estacao",
        "arena_volteria_avenida_neon",
        "arena_volteria_oficina_maia",
        "arena_volteria_torre_transmissao",
        "arena_volteria_coracao_rede",
    ]
    thumbs = []
    for name in names:
        src = raw_dir / f"{name}.png"
        if not src.is_file():
            src = raw_dir / f"{name}.jpg"
        if not src.is_file():
            print(f"MISSING {name}")
            continue
        im = Image.open(src).convert("RGB")
        fitted = ImageOps.fit(im, (1080, 1920), method=Image.Resampling.LANCZOS)
        dst = RES / f"{name}.webp"
        fitted.save(dst, "WEBP", quality=90, method=6)
        print(f"{dst.name}: {fitted.size}, {dst.stat().st_size} bytes")
        thumbs.append((name, fitted.resize((270, 480), Image.Resampling.LANCZOS)))
    if thumbs:
        sheet = Image.new("RGB", (270 * len(thumbs) + 16 * (len(thumbs) + 1), 540), (14, 15, 18))
        dr = ImageDraw.Draw(sheet)
        for i, (n, th) in enumerate(thumbs):
            x = 16 + i * (270 + 16)
            sheet.paste(th, (x, 12))
            dr.text((x, 500), n.replace("arena_volteria_", ""), font=_font(16, True), fill=(220, 235, 245))
        sheet_out = raw_dir / "volteria_bgs_sheet.jpg"
        sheet.save(sheet_out, quality=90)
        print(f"Contact sheet saved: {sheet_out}")


def cmd_volteria_enemies() -> None:
    raw_dir = STAGING / "inimigos" / "raw_volteria"
    specs = [
        ("sprite_drone_varredura", "arena_volteria_estacao.webp", "enemy_drone_varredura.jpg", (900, 900)),
        ("sprite_seguranca_cromado", "arena_volteria_avenida_neon.webp", "enemy_seguranca_cromado.jpg", (900, 1200)),
        ("sprite_executor_cromo", "arena_volteria_torre_transmissao.webp", "enemy_executor_cromo.jpg", (952, 1536)),
        ("sprite_aurora_perpetua", "arena_volteria_coracao_rede.webp", "enemy_aurora_perpetua_portrait.jpg", (952, 1536)),
    ]
    aurora_poses = [
        "sprite_aurora_perpetua_preparo",
        "sprite_aurora_perpetua_golpe",
        "sprite_aurora_perpetua_fase2",
        "sprite_aurora_perpetua_fase2_preparo",
    ]
    sheet_tiles = []
    aurora_idle_img = None
    aurora_im = None

    for name, bg_name, portrait_name, canvas_size in specs:
        src = raw_dir / f"{name}.png"
        if not src.is_file():
            print(f"MISSING {src}")
            continue
        rgba = _key_green_volteria(src)
        pm = _measure_pose(rgba)
        # Fit cleanly inside canvas_size with ~5% padding.
        x0, y0, x1, y1 = pm["bbox"]
        cw, ch = canvas_size
        fg_img = Image.fromarray((np.clip(rgba, 0.0, 1.0) * 255.0).round().astype(np.uint8), "RGBA").crop((x0, y0, x1 + 1, y1 + 1))
        scale = min((cw * 0.90) / fg_img.width, (ch * 0.92) / fg_img.height)
        nw, nh = max(1, int(round(fg_img.width * scale))), max(1, int(round(fg_img.height * scale)))
        resized = fg_img.resize((nw, nh), Image.Resampling.LANCZOS)
        canvas = Image.new("RGBA", (cw, ch), (0, 0, 0, 0))
        px = (cw - nw) // 2
        py = ch - max(8, int(round(ch * 0.015))) - nh
        canvas.paste(resized, (px, py), resized)
        out_webp = RES / f"{name}.webp"
        _save_webp_lossless(canvas, out_webp)
        glow = _build_glow_mask(canvas, [(165, 225), (285, 350)], sat_lo=0.45, sat_ramp=0.18, val_lo=0.58, val_hi=0.88)
        glow_webp = RES / f"{name}_glow.webp"
        _save_webp_lossless(glow, glow_webp)
        fm = _measure_pose(np.asarray(canvas, dtype=np.float32) / 255.0)
        print(f"{name}: out={canvas.size}, footPadding={fm['foot_padding']:.4f}f, contactX={fm['contact_x']:.4f}f, webp={out_webp.stat().st_size}B")
        sheet_tiles.append((name, canvas))
        if name == "sprite_aurora_perpetua":
            aurora_idle_img = canvas
            aurora_im = fm

        # Portrait 512x512 over dimmed act backdrop.
        bg_path = RES / bg_name
        if bg_path.is_file():
            bg = Image.open(bg_path).convert("RGB")
            bg = ImageOps.fit(bg, (512, 512), method=Image.Resampling.LANCZOS)
            bg = Image.blend(bg, Image.new("RGB", (512, 512), (18, 22, 42)), 0.35).convert("RGBA")
        else:
            bg = Image.new("RGBA", (512, 512), (27, 31, 59, 255))
        head_crop_h = int(canvas.height * (0.78 if "drone" in name else 0.56))
        head_crop = canvas.crop((0, 0, canvas.width, max(1, head_crop_h)))
        pscale = max(512.0 / head_crop.width, 512.0 / head_crop.height) * 0.92
        pw, ph = int(round(head_crop.width * pscale)), int(round(head_crop.height * pscale))
        p_res = head_crop.resize((pw, ph), Image.Resampling.LANCZOS)
        bg.alpha_composite(p_res, ((512 - pw) // 2, max(0, (512 - ph) // 3)))
        bg.convert("RGB").save(RES / portrait_name, "JPEG", quality=88, optimize=True)
        print(f"Portrait saved: {portrait_name}")

    if aurora_idle_img is not None and aurora_im is not None:
        aurora_sheet = []
        for pname in aurora_poses:
            src = raw_dir / f"{pname}.png"
            if not src.is_file():
                print(f"MISSING {src}")
                continue
            rgba = _key_green_volteria(src)
            pm = _measure_pose(rgba)
            aligned, extra_top, extra_side, scale = _align_pose_to_idle(rgba, pm, aurora_idle_img.size, aurora_im)
            out_webp = RES / f"{pname}.webp"
            _save_webp_lossless(aligned, out_webp)
            glow = _build_glow_mask(aligned, [(165, 225), (285, 350)], sat_lo=0.45, sat_ramp=0.18, val_lo=0.58, val_hi=0.88)
            _save_webp_lossless(glow, RES / f"{pname}_glow.webp")
            am = _measure_pose(np.asarray(aligned, dtype=np.float32) / 255.0)
            print(
                f"{pname}: out={aligned.size}, scale={scale:.3f}, "
                f"extraTop={extra_top / aurora_idle_img.height:.4f}f, "
                f"extraSide={extra_side / aurora_idle_img.width:.4f}f, "
                f"footPadding={am['foot_padding']:.4f}f, contactX={am['contact_x']:.4f}f"
            )
            aurora_sheet.append((pname, aligned, extra_top, extra_side))
            sheet_tiles.append((pname, aligned))
        if aurora_sheet:
            _pose_contact_sheet(aurora_idle_img, aurora_im, aurora_sheet, raw_dir / "aurora_poses_sheet.jpg")

    if sheet_tiles:
        cols = 4
        rows_n = (len(sheet_tiles) + cols - 1) // cols
        cw, ch = 300, 440
        sheet = Image.new("RGB", (cols * cw, rows_n * ch), (20, 22, 34))
        dr = ImageDraw.Draw(sheet)
        for i, (n, im) in enumerate(sheet_tiles):
            r, c = divmod(i, cols)
            bg = Image.new("RGBA", (cw, ch), (24, 28, 48, 255))
            sc = min((cw - 16) / im.width, (ch - 48) / im.height)
            nw, nh = max(1, int(im.width * sc)), max(1, int(im.height * sc))
            res_im = im.resize((nw, nh), Image.Resampling.LANCZOS)
            bg.alpha_composite(res_im, ((cw - nw) // 2, ch - 38 - nh))
            sheet.paste(bg.convert("RGB"), (c * cw, r * ch))
            dr.text((c * cw + 8, r * ch + ch - 30), n.replace("sprite_", ""), font=_font(15, True), fill=(220, 240, 250))
        sheet_out = raw_dir / "volteria_enemies_sheet.jpg"
        sheet.save(sheet_out, quality=90)
        print(f"Contact sheet saved: {sheet_out}")


def cmd_volteria_cards() -> None:
    raw_dir = STAGING / "cartas" / "raw_volteria"
    card_ids = [
        "canhao_de_forja",
        "nucleo_giratorio",
        "queda_da_bigorna",
        "martelo_do_colosso",
        "fornalha_azul",
        "ultimo_compasso",
        "gaiola_de_prismas",
        "sentenca_em_contagem",
        "fio_condutor",
        "ignicao_compartilhada",
        "colmeia_de_luz",
        "espelho_reverso",
        "alvorada_dupla",
    ]
    done = []
    for cid in card_ids:
        src = raw_dir / f"{cid}.png"
        if not src.is_file():
            src = raw_dir / f"{cid}.jpg"
        if not src.is_file():
            print(f"MISSING {cid}")
            continue
        dst = RES / f"art_{cid}.jpg"
        _, size_b = _crop_card_7_9_jpeg(src, dst)
        print(f"{dst.name}: 840x1080, {size_b} bytes")
        done.append((cid, dst))
    if done:
        cols = 4
        rows_n = (len(done) + cols - 1) // cols
        cw, ch = 280, 360
        pad = 20
        sheet = Image.new("RGB", (pad * 2 + cols * cw + (cols - 1) * 16, 80 + rows_n * (ch + 44)), (14, 15, 18))
        dr = ImageDraw.Draw(sheet)
        dr.text((pad, 20), "P10 · Cartas de Voltéria (840×1080)", font=_font(28, True), fill=(230, 242, 248))
        for i, (cid, p) in enumerate(done):
            r, c = divmod(i, cols)
            x = pad + c * (cw + 16)
            y = 76 + r * (ch + 44)
            im = Image.open(p).convert("RGB").resize((cw, ch), Image.Resampling.LANCZOS)
            sheet.paste(im, (x, y))
            dr.text((x, y + ch + 8), cid, font=_font(16, True), fill=(110, 220, 235))
        mapa_out = ROOT / "entregas" / "arte-flow-0.7.0" / "MAPA-volteria.png"
        sheet.save(mapa_out, optimize=True)
        print(f"MAPA-volteria saved: {mapa_out}")


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--ancestral", action="store_true")
    ap.add_argument("--golpe-de-forja", action="store_true")
    ap.add_argument("--solvarra-provisorias", action="store_true")
    ap.add_argument("--volteria-bgs", action="store_true")
    ap.add_argument("--volteria-enemies", action="store_true")
    ap.add_argument("--volteria-cards", action="store_true")
    args = ap.parse_args()
    if args.ancestral:
        cmd_ancestral()
    if args.golpe_de_forja:
        cmd_golpe_de_forja()
    if args.solvarra_provisorias:
        cmd_solvarra_provisorias()
    if args.golpe_de_forja or args.solvarra_provisorias:
        _save_solvarra_cartas_sheet()
    if args.volteria_bgs:
        cmd_volteria_bgs()
    if args.volteria_enemies:
        cmd_volteria_enemies()
    if args.volteria_cards:
        cmd_volteria_cards()


if __name__ == "__main__":
    main()
