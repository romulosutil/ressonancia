"""Pipeline compartilhado de processamento Diorama 2.5D (chroma-key magenta, recorte, WebP e contact sheet)."""

from __future__ import annotations

from dataclasses import dataclass
from pathlib import Path
from typing import Iterable
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from scipy import ndimage

ROOT = Path(__file__).resolve().parent.parent
OUT_DIR = ROOT / "android" / "app" / "src" / "main" / "res" / "drawable-nodpi"


@dataclass(frozen=True)
class AssetSpec:
    name: str
    kind: str  # "sky" | "floor" | "decal" | "decal_stretch" | "landmark" | "mid_prop" | "near_left" | "near_right"
    target_w: int
    target_h: int
    pad: int = 8
    quality: int = 92


def smoothstep(x: np.ndarray, lo: float, hi: float) -> np.ndarray:
    t = np.clip((x - lo) / max(hi - lo, 1e-6), 0.0, 1.0)
    return t * t * (3.0 - 2.0 * t)


def key_magenta(path: Path, alpha_lo: float = 0.05, alpha_hi: float = 0.48) -> Image.Image:
    """Chroma-key magenta cirurgico com despill e remocao de halo, preservando traco marrom escuro."""
    c = np.asarray(Image.open(path).convert("RGB"), dtype=np.float32) / 255.0
    d = np.minimum(c[..., 0], c[..., 2]) - c[..., 1]

    border = np.concatenate([
        c[:12].reshape(-1, 3), c[-12:].reshape(-1, 3),
        c[:, :12].reshape(-1, 3), c[:, -12:].reshape(-1, 3),
    ])
    bd = np.minimum(border[:, 0], border[:, 2]) - border[:, 1]
    bg_mask = bd > 0.45
    if np.any(bg_mask):
        bg_col = np.median(border[bg_mask], axis=0)
        d_bg = float(np.median(bd[bg_mask]))
    else:
        bg_col = np.array([1.0, 0.0, 1.0], dtype=np.float32)
        d_bg = 0.90

    alpha = 1.0 - smoothstep(d, alpha_lo, min(alpha_hi, max(alpha_lo + 0.1, d_bg - 0.10)))
    a = np.maximum(alpha, 1e-3)[..., None]
    fg = np.clip((c - (1.0 - alpha)[..., None] * bg_col) / a, 0.0, 1.0)

    edge = (alpha > 0.02) & (alpha < 0.98) & (d > -0.02)
    if np.any(edge):
        despill_r = np.minimum(fg[..., 0], fg[..., 1] + 0.12)
        despill_b = np.minimum(fg[..., 2], fg[..., 1] + 0.16)
        w = smoothstep(d, -0.02, 0.12) * (1.0 - alpha)
        fg[..., 0] = fg[..., 0] * (1.0 - w) + np.minimum(fg[..., 0], despill_r) * w
        fg[..., 2] = fg[..., 2] * (1.0 - w) + np.minimum(fg[..., 2], despill_b) * w

    er = ndimage.grey_erosion(alpha, size=(3, 3))
    er = ndimage.gaussian_filter(er, 0.7)
    alpha = np.minimum(alpha, er)
    alpha[alpha < 0.02] = 0.0

    lab, n = ndimage.label(alpha > 0.20, structure=np.ones((3, 3)))
    if n:
        sizes = np.bincount(lab.ravel())
        keep = sizes >= 60
        keep[0] = False
        mask = ndimage.binary_dilation(keep[lab], iterations=2)
        alpha = np.where(mask, alpha, 0.0)

    rgba = np.dstack([fg, alpha])
    return Image.fromarray((np.clip(rgba, 0.0, 1.0) * 255.0 + 0.5).astype(np.uint8), "RGBA")


def trim_and_fit(
    img: Image.Image,
    target_w: int,
    target_h: int,
    pad: int = 8,
    stretch: bool = False,
    center_y: bool = False,
) -> Image.Image:
    bbox = img.getbbox()
    if bbox:
        img = img.crop(bbox)
    canvas = Image.new("RGBA", (target_w, target_h), (0, 0, 0, 0))
    if stretch:
        inner_w = max(1, target_w - pad * 2)
        inner_h = max(1, target_h - pad * 2)
        resized = img.resize((inner_w, inner_h), Image.Resampling.LANCZOS)
        canvas.paste(resized, (pad, pad), resized)
        return canvas

    avail_w = max(1, target_w - pad * 2)
    avail_h = max(1, target_h - pad * 2)
    scale = min(avail_w / img.width, avail_h / img.height)
    new_w = max(1, int(round(img.width * scale)))
    new_h = max(1, int(round(img.height * scale)))
    resized = img.resize((new_w, new_h), Image.Resampling.LANCZOS)
    x = (target_w - new_w) // 2
    y = (target_h - new_h) // 2 if center_y else (target_h - pad - new_h)
    canvas.paste(resized, (x, y), resized)
    return canvas


def fit_near_frame(img: Image.Image, target_w: int, target_h: int, align_left: bool) -> Image.Image:
    """Encosta o elemento de primeiro plano estritamente na quina inferior esquerda ou direita."""
    bbox = img.getbbox()
    if bbox:
        img = img.crop(bbox)
    scale = min(target_w / img.width, target_h / img.height)
    new_w = max(1, int(round(img.width * scale)))
    new_h = max(1, int(round(img.height * scale)))
    resized = img.resize((new_w, new_h), Image.Resampling.LANCZOS)
    canvas = Image.new("RGBA", (target_w, target_h), (0, 0, 0, 0))
    x = 0 if align_left else (target_w - new_w)
    y = target_h - new_h
    canvas.paste(resized, (x, y), resized)
    return canvas.filter(ImageFilter.GaussianBlur(radius=1.2))


def measure_anchor_foot_y(img: Image.Image) -> float:
    arr = np.asarray(img, dtype=np.uint8)
    alpha = arr[..., 3]
    rows = np.where(np.max(alpha, axis=1) > 89)[0]  # > 0.35 * 255
    if len(rows) == 0:
        rows = np.where(np.max(alpha, axis=1) > 32)[0]
    if len(rows) == 0:
        return 0.94
    last_row = int(rows[-1])
    return round(min(0.995, max(0.50, (last_row - 1) / img.height)), 4)


def process_sky(src: Path, dst: Path, target_w: int = 1080, target_h: int = 960, quality: int = 90) -> None:
    img = Image.open(src).convert("RGB")
    target_ratio = target_w / float(target_h)
    w, h = img.size
    crop_h = min(h, int(round(w / target_ratio)))
    cropped = img.crop((0, 0, w, crop_h)).resize((target_w, target_h), Image.Resampling.LANCZOS)
    cropped.save(dst, "WEBP", quality=quality, method=6)


def process_floor(src: Path, dst: Path, target_w: int = 1080, target_h: int = 1400, quality: int = 90) -> None:
    img = Image.open(src).convert("RGBA").resize((target_w, target_h), Image.Resampling.LANCZOS)
    arr = np.asarray(img, dtype=np.float32)
    fade_rows = int(target_h * 0.14)
    y = np.linspace(0.0, 1.0, fade_rows, dtype=np.float32)[:, None]
    ramp = y * y * (3.0 - 2.0 * y)
    arr[:fade_rows, :, 3] *= ramp
    out = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGBA")
    out.save(dst, "WEBP", quality=quality, method=6)


def make_contact_sheet(outputs: list[tuple[str, Path, float]], contact_path: Path) -> None:
    cols = 4
    rows = (len(outputs) + cols - 1) // cols
    cell_w, cell_h = 340, 320
    sheet = Image.new("RGB", (cols * cell_w, rows * cell_h), (24, 29, 38))
    draw = ImageDraw.Draw(sheet)

    for idx, (name, path, anchor_y) in enumerate(outputs):
        r, c = divmod(idx, cols)
        x0, y0 = c * cell_w, r * cell_h
        draw.rectangle([x0 + 8, y0 + 8, x0 + cell_w // 2, y0 + cell_h - 34], fill=(28, 34, 44))
        draw.rectangle([x0 + cell_w // 2, y0 + 8, x0 + cell_w - 8, y0 + cell_h - 34], fill=(208, 212, 216))

        im = Image.open(path).convert("RGBA")
        box_w, box_h = cell_w - 24, cell_h - 52
        scale = min(box_w / im.width, box_h / im.height)
        nw, nh = max(1, int(im.width * scale)), max(1, int(im.height * scale))
        resized = im.resize((nw, nh), Image.Resampling.LANCZOS)
        px = x0 + (cell_w - nw) // 2
        py = y0 + 12 + (box_h - nh) // 2
        sheet.paste(resized, (px, py), resized)

        if anchor_y > 0:
            line_y = py + int(nh * anchor_y)
            draw.line([(x0 + 14, line_y), (x0 + cell_w - 14, line_y)], fill=(90, 230, 140), width=2)

        draw.text((x0 + 12, y0 + cell_h - 26), f"{name} ({im.width}x{im.height} y={anchor_y:.2f})", fill=(244, 231, 201))

    contact_path.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(contact_path, "PNG")


def find_raw_file(raw_dir: Path, name: str) -> Path:
    for ext in (".jpg", ".jpeg", ".png", ".webp"):
        cand = raw_dir / f"{name}{ext}"
        if cand.exists():
            return cand
    raise FileNotFoundError(f"Arte-mestra ausente para '{name}' em {raw_dir}")


def process_biome_kit(
    biome_label: str,
    raw_dir: Path,
    contact_path: Path,
    specs: Iterable[AssetSpec],
    out_dir: Path = OUT_DIR,
) -> list[tuple[str, Path, float]]:
    out_dir.mkdir(parents=True, exist_ok=True)
    outputs: list[tuple[str, Path, float]] = []

    for spec in specs:
        src = find_raw_file(raw_dir, spec.name)
        dst = out_dir / f"{spec.name}.webp"
        if spec.kind == "sky":
            process_sky(src, dst, spec.target_w, spec.target_h, quality=spec.quality)
            outputs.append((spec.name, dst, 0.0))
        elif spec.kind == "floor":
            process_floor(src, dst, spec.target_w, spec.target_h, quality=spec.quality)
            outputs.append((spec.name, dst, 0.0))
        else:
            rgba = key_magenta(src)
            if spec.kind == "decal_stretch":
                out_img = trim_and_fit(rgba, spec.target_w, spec.target_h, pad=spec.pad, stretch=True)
                anchor = 0.50
            elif spec.kind == "decal":
                out_img = trim_and_fit(rgba, spec.target_w, spec.target_h, pad=spec.pad, center_y=True)
                anchor = 0.50
            elif spec.kind in ("near_left", "near_right"):
                out_img = fit_near_frame(rgba, spec.target_w, spec.target_h, align_left=(spec.kind == "near_left"))
                anchor = 1.0
            else:
                out_img = trim_and_fit(rgba, spec.target_w, spec.target_h, pad=spec.pad)
                anchor = measure_anchor_foot_y(out_img)
            out_img.save(dst, "WEBP", quality=spec.quality, method=6)
            outputs.append((spec.name, dst, anchor))

    make_contact_sheet(outputs, contact_path)
    print(f"Kit {biome_label} processado com sucesso ({len(outputs)} pecas):")
    for name, dst, anchor in outputs:
        print(f"  - {name:34s} -> {dst.name:38s} ({dst.stat().st_size:7d} B) anchorFootY={anchor:.4f}")
    print(f"Folha de inspecao: {contact_path}")
    return outputs
