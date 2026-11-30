"""Processa as 8 artes-mestras pintadas das Ruínas e compõe o kit modular de 13 WebPs (Diorama 2.5D)."""

from __future__ import annotations

import shutil
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from scipy import ndimage

ROOT = Path(__file__).resolve().parent.parent
ARTIFACT_DIR = Path(r"C:\Users\sutil\.gemini\antigravity\brain\be7d3a71-76ee-4da2-951a-2674d84e0bca")
RAW_DIR = ROOT / "assets-staging" / "diorama-ruins" / "raw"
OUT_DIR = ROOT / "android" / "app" / "src" / "main" / "res" / "drawable-nodpi"
CONTACT_PATH = ROOT / "assets-staging" / "diorama-ruins" / "contact_sheet.png"

RAW_SOURCES = {
    "ruins_sky_vault": "ruins_sky_vault_1796009352969.jpg",
    "ruins_sky_breach": "ruins_sky_breach_v2_1796009371002.jpg",
    "ruins_floor_base": "ruins_floor_base_1796009355269.jpg",
    "ruins_decal_crack": "ruins_decal_crack_1796009417877.jpg",
    "ruins_decal_rune_ring": "ruins_decal_rune_ring_1796009416830.jpg",
    "ruins_decal_moss_slabs": "ruins_decal_moss_slabs_1796009435017.jpg",
    "ruins_landmark_arch": "ruins_landmark_arch_1796009416584.jpg",
    "ruins_landmark_sentinel_statue": "ruins_landmark_sentinel_statue_1796009460861.jpg",
}


def ensure_raw_copies() -> dict[str, Path]:
    RAW_DIR.mkdir(parents=True, exist_ok=True)
    paths: dict[str, Path] = {}
    for key, filename in RAW_SOURCES.items():
        dst = RAW_DIR / f"{key}.jpg"
        src = ARTIFACT_DIR / filename
        if src.exists():
            if not dst.exists() or src.stat().st_mtime > dst.stat().st_mtime:
                shutil.copy2(src, dst)
        elif not dst.exists():
            raise FileNotFoundError(f"Master ausente: {src} nem {dst}")
        paths[key] = dst
    return paths


def smoothstep(x: np.ndarray, lo: float, hi: float) -> np.ndarray:
    t = np.clip((x - lo) / max(hi - lo, 1e-6), 0.0, 1.0)
    return t * t * (3.0 - 2.0 * t)


def key_magenta(path: Path, alpha_lo: float = 0.05, alpha_hi: float = 0.48) -> Image.Image:
    """Chroma-key magenta cirúrgico com despill e remoção de halo, preservando traço marrom escuro."""
    c = np.asarray(Image.open(path).convert("RGB"), dtype=np.float32) / 255.0
    # Dominância magenta: min(R, B) - G
    d = np.minimum(c[..., 0], c[..., 2]) - c[..., 1]

    # Medir fundo pelas bordas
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

    # Despill nas bordas onde R e B ainda têm resquício magenta acima do tom neutro/pedra
    edge = (alpha > 0.02) & (alpha < 0.98) & (d > -0.02)
    if np.any(edge):
        max_rb = np.maximum(fg[..., 0], fg[..., 2])
        despill_r = np.minimum(fg[..., 0], fg[..., 1] + 0.12)
        despill_b = np.minimum(fg[..., 2], fg[..., 1] + 0.16)
        w = smoothstep(d, -0.02, 0.12) * (1.0 - alpha)
        fg[..., 0] = fg[..., 0] * (1.0 - w) + np.minimum(fg[..., 0], despill_r) * w
        fg[..., 2] = fg[..., 2] * (1.0 - w) + np.minimum(fg[..., 2], despill_b) * w

    # Erosão leve + feather para eliminar franja JPEG de 1 px
    er = ndimage.grey_erosion(alpha, size=(3, 3))
    er = ndimage.gaussian_filter(er, 0.7)
    alpha = np.minimum(alpha, er)
    alpha[alpha < 0.02] = 0.0

    # Limpar pontos isolados minúsculos
    lab, n = ndimage.label(alpha > 0.20, structure=np.ones((3, 3)))
    if n:
        sizes = np.bincount(lab.ravel())
        keep = sizes >= 60
        keep[0] = False
        mask = ndimage.binary_dilation(keep[lab], iterations=2)
        alpha = np.where(mask, alpha, 0.0)

    rgba = np.dstack([fg, alpha])
    return Image.fromarray((np.clip(rgba, 0.0, 1.0) * 255.0 + 0.5).astype(np.uint8), "RGBA")


def trim_and_fit(img: Image.Image, target_w: int, target_h: int, pad: int = 8, stretch: bool = False) -> Image.Image:
    bbox = img.getbbox()
    if bbox:
        img = img.crop(bbox)
    if stretch:
        canvas = Image.new("RGBA", (target_w, target_h), (0, 0, 0, 0))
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
    canvas = Image.new("RGBA", (target_w, target_h), (0, 0, 0, 0))
    # Ancorar na base inferior (respeitando pad) e centralizado horizontalmente
    x = (target_w - new_w) // 2
    y = target_h - pad - new_h
    canvas.paste(resized, (x, y), resized)
    return canvas


def measure_anchor_foot_y(img: Image.Image) -> float:
    arr = np.asarray(img, dtype=np.uint8)
    alpha = arr[..., 3]
    rows = np.where(np.max(alpha, axis=1) > 32)[0]
    if len(rows) == 0:
        return 0.94
    last_row = int(rows[-1])
    # Âncora no centro da banda inferior de contato (95% da altura visível do objeto)
    return round((last_row - 2) / img.height, 4)


def process_sky(src: Path, dst: Path) -> None:
    img = Image.open(src).convert("RGB")
    # Crop central 9:8 (1080x960) preservando o topo calmo
    target_ratio = 1080.0 / 960.0
    w, h = img.size
    crop_h = min(h, int(round(w / target_ratio)))
    cropped = img.crop((0, 0, w, crop_h)).resize((1080, 960), Image.Resampling.LANCZOS)
    cropped.save(dst, "WEBP", quality=90, method=6)


def process_floor(src: Path, dst: Path) -> None:
    img = Image.open(src).convert("RGBA").resize((1080, 1400), Image.Resampling.LANCZOS)
    arr = np.asarray(img, dtype=np.float32)
    # Fade suave nos 14% superiores para unir com o skyplate sem costura reta
    fade_rows = int(1400 * 0.14)
    y = np.linspace(0.0, 1.0, fade_rows, dtype=np.float32)[:, None]
    ramp = y * y * (3.0 - 2.0 * y)
    arr[:fade_rows, :, 3] *= ramp
    out = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGBA")
    out.save(dst, "WEBP", quality=90, method=6)


def build_kitbashed_pillars_and_rubble(
    arch_rgba: Image.Image,
    moss_rgba: Image.Image,
    crack_rgba: Image.Image,
) -> dict[str, Image.Image]:
    """Extrai pilares, escombros e cantos 100% pintados seguindo contornos naturais de pedra (zero cortes retos)."""
    arch_bbox = arch_rgba.getbbox()
    arch_crop = arch_rgba.crop(arch_bbox)
    aw, ah = arch_crop.size

    def clip_poly(img: Image.Image, keep_poly: list[tuple[int, int]]) -> Image.Image:
        m = Image.new("L", img.size, 0)
        ImageDraw.Draw(m).polygon(keep_poly, fill=255)
        arr = np.asarray(img, dtype=np.uint8).copy()
        arr[..., 3] = np.minimum(arr[..., 3], np.asarray(m, dtype=np.uint8))
        return Image.fromarray(arr, "RGBA")

    # Pedaço de pedra quebrada pura (topo direito do arco, sem arco curvo) para coroar quebras
    stone_chunk_raw = clip_poly(
        arch_crop.crop((int(aw * 0.34), 0, int(aw * 0.50), int(ah * 0.22))),
        [(int(aw * 0.02), 0), (int(aw * 0.16), 0), (int(aw * 0.15), int(ah * 0.19)), (0, int(ah * 0.16))],
    )

    # --- 1) ruins_prop_pillar_tall: coluna direita limpa, cortando o piso central exatamente na junta do plinto ---
    rx0 = int(aw * 0.54)
    right_col = arch_crop.crop((rx0, int(ah * 0.05), aw, ah)).copy()
    rw, rh = right_col.size
    # Polígono acompanha a borda interna do pedestal direito e corta a ponta curva esquerda do arco
    tall_poly = [
        (int(rw * 0.30), int(rh * 0.16)),
        (int(rw * 0.62), 0),
        (rw, 0),
        (rw, rh),
        (int(rw * 0.18), rh),
        (int(rw * 0.04), int(rh * 0.90)),
        (int(rw * 0.04), int(rh * 0.80)),
        (int(rw * 0.16), int(rh * 0.78)),
        (int(rw * 0.22), int(rh * 0.42)),
        (int(rw * 0.16), int(rh * 0.32)),
    ]
    pillar_tall_raw = clip_poly(right_col, tall_poly)
    # Tampo de pedra quebrada encaixado na fratura superior esquerda
    cap_tall = stone_chunk_raw.resize((int(rw * 0.34), int(rh * 0.14)), Image.Resampling.LANCZOS).rotate(18, expand=True)
    pillar_tall_comp = pillar_tall_raw.copy()
    pillar_tall_comp.alpha_composite(cap_tall, (int(rw * 0.18), int(rh * 0.10)))
    pillar_tall = trim_and_fit(pillar_tall_comp, 340, 680, pad=10)

    # --- 2) ruins_prop_pillar_short: coluna esquerda limpa até a cornija, parando exatamente na linha escura interna ---
    lx1 = int(aw * 0.38)
    left_col = arch_crop.crop((0, int(ah * 0.42), lx1, ah)).copy()
    lw, lh = left_col.size
    short_poly = [
        (0, int(lh * 0.18)),
        (int(lw * 0.28), int(lh * 0.08)),
        (int(lw * 0.72), int(lh * 0.04)),
        (lw, int(lh * 0.14)),
        (lw, int(lh * 0.85)),
        (int(lw * 0.96), lh),
        (0, lh),
    ]
    left_clean = clip_poly(left_col, short_poly)
    # Tampo horizontal quebrado (bloco do topo rotacionado para parecer topo partido do pilar)
    cap_short = stone_chunk_raw.rotate(72, expand=True).resize((int(lw * 0.54), int(lh * 0.20)), Image.Resampling.LANCZOS)
    short_comp = Image.new("RGBA", (lw, lh + 30), (0, 0, 0, 0))
    short_comp.alpha_composite(left_clean, (0, 30))
    short_comp.alpha_composite(cap_short, (int(lw * 0.22), int(lh * 0.02)))
    pillar_short = trim_and_fit(short_comp, 320, 440, pad=10)

    # --- 3) ruins_prop_rubble_cluster: apenas peças com borda externa natural (zero recorte interno reto) ---
    moss_crop = moss_rgba.crop(moss_rgba.getbbox())
    mw, mh = moss_crop.size
    crack_crop = crack_rgba.crop(crack_rgba.getbbox())
    cw, ch = crack_crop.size

    # Recorta apenas um bloco inteiro da parte de trás do arco e o bloco da coroa, sem nenhuma aresta reta
    block_top = stone_chunk_raw.rotate(-42, expand=True).resize((185, 130), Image.Resampling.LANCZOS)
    block_side = stone_chunk_raw.transpose(Image.Transpose.FLIP_LEFT_RIGHT).rotate(55, expand=True).resize((155, 110), Image.Resampling.LANCZOS)
    # Base natural completa de moss_slabs achatada em escombro largo
    moss_base = moss_crop.resize((360, 128), Image.Resampling.LANCZOS)

    rubble_canvas = Image.new("RGBA", (440, 260), (0, 0, 0, 0))
    rubble_canvas.alpha_composite(moss_base, (40, 120))
    rubble_canvas.alpha_composite(block_top, (95, 58))
    rubble_canvas.alpha_composite(block_side, (210, 82))
    rubble = trim_and_fit(rubble_canvas, 380, 240, pad=10)

    # --- 4) & 5) ruins_fg_left_slab & ruins_fg_right_stones: contorno externo natural (sem corte reto!) ---
    def make_near_corner(source: Image.Image, target_w: int, target_h: int, align_left: bool) -> Image.Image:
        c = Image.new("RGBA", (target_w, target_h), (0, 0, 0, 0))
        block = source.resize((int(target_w * 1.45), int(target_h * 0.82)), Image.Resampling.LANCZOS)
        arr = np.asarray(block, dtype=np.float32)
        arr[..., 0] = arr[..., 0] * 0.34 + 14.0
        arr[..., 1] = arr[..., 1] * 0.36 + 18.0
        arr[..., 2] = arr[..., 2] * 0.42 + 25.0
        dark_block = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGBA")
        px = -int(target_w * 0.56) if align_left else int(target_w * 0.11)
        py = target_h - int(dark_block.height * 0.86)
        c.alpha_composite(dark_block, (px, py))
        return c.filter(ImageFilter.GaussianBlur(radius=2.6))

    fg_left = make_near_corner(moss_crop.rotate(-16, expand=True), 360, 480, align_left=True)
    fg_right = make_near_corner(crack_crop.rotate(14, expand=True), 360, 440, align_left=False)

    return {
        "ruins_prop_pillar_tall": pillar_tall,
        "ruins_prop_pillar_short": pillar_short,
        "ruins_prop_rubble_cluster": rubble,
        "ruins_fg_left_slab": fg_left,
        "ruins_fg_right_stones": fg_right,
    }


def make_contact_sheet(outputs: list[tuple[str, Path, float]]) -> None:
    cols = 4
    rows = (len(outputs) + cols - 1) // cols
    cell_w, cell_h = 340, 320
    sheet = Image.new("RGB", (cols * cell_w, rows * cell_h), (24, 29, 38))
    draw = ImageDraw.Draw(sheet)

    for idx, (name, path, anchor_y) in enumerate(outputs):
        r, c = divmod(idx, cols)
        x0, y0 = c * cell_w, r * cell_h
        # Metade esquerda escura, metade direita clara para checar halos/bordas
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

        # Linha guia verde de anchorFootY
        if anchor_y > 0:
            line_y = py + int(nh * anchor_y)
            draw.line([(x0 + 14, line_y), (x0 + cell_w - 14, line_y)], fill=(90, 230, 140), width=2)

        draw.text((x0 + 12, y0 + cell_h - 26), f"{name} ({im.width}x{im.height} y={anchor_y:.2f})", fill=(244, 231, 201))

    CONTACT_PATH.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(CONTACT_PATH, "PNG")


def main() -> None:
    raw = ensure_raw_copies()
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    outputs: list[tuple[str, Path, float]] = []

    # 1. Skyplates
    for name in ("ruins_sky_vault", "ruins_sky_breach"):
        dst = OUT_DIR / f"{name}.webp"
        process_sky(raw[name], dst)
        outputs.append((name, dst, 0.0))

    # 2. Floor base contínuo
    floor_dst = OUT_DIR / "ruins_floor_base.webp"
    process_floor(raw["ruins_floor_base"], floor_dst)
    outputs.append(("ruins_floor_base", floor_dst, 0.0))

    # 3. Decals e Landmarks via chroma-key
    crack_rgba = key_magenta(raw["ruins_decal_crack"])
    moss_rgba = key_magenta(raw["ruins_decal_moss_slabs"])
    rune_rgba = key_magenta(raw["ruins_decal_rune_ring"])
    arch_rgba = key_magenta(raw["ruins_landmark_arch"])
    statue_rgba = key_magenta(raw["ruins_landmark_sentinel_statue"])

    # Decals (rune ring achatado exatamente para 3:1 -> 640x214)
    decal_specs = [
        ("ruins_decal_crack", trim_and_fit(crack_rgba, 512, 256, pad=8), 0.50),
        ("ruins_decal_moss_slabs", trim_and_fit(moss_rgba, 512, 256, pad=8), 0.50),
        ("ruins_decal_rune_ring", trim_and_fit(rune_rgba, 640, 214, pad=6, stretch=True), 0.50),
    ]
    for name, img, default_anchor in decal_specs:
        dst = OUT_DIR / f"{name}.webp"
        img.save(dst, "WEBP", quality=92, method=6)
        outputs.append((name, dst, default_anchor))

    # Landmarks
    for name, raw_img, (tw, th) in (
        ("ruins_landmark_arch", arch_rgba, (760, 720)),
        ("ruins_landmark_sentinel_statue", statue_rgba, (640, 780)),
    ):
        fitted = trim_and_fit(raw_img, tw, th, pad=10)
        dst = OUT_DIR / f"{name}.webp"
        fitted.save(dst, "WEBP", quality=92, method=6)
        anchor = measure_anchor_foot_y(fitted)
        outputs.append((name, dst, anchor))

    # 4. Props e nearFrames (100% pintados a partir das artes-mestras)
    kit = build_kitbashed_pillars_and_rubble(arch_rgba, moss_rgba, crack_rgba)
    for name, img in kit.items():
        dst = OUT_DIR / f"{name}.webp"
        img.save(dst, "WEBP", quality=92, method=6)
        anchor = 1.0 if name.startswith("ruins_fg_") else measure_anchor_foot_y(img)
        outputs.append((name, dst, anchor))

    make_contact_sheet(outputs)
    print("Kit das Ruínas processado com sucesso:")
    for name, dst, anchor in outputs:
        print(f"  - {name:32s} -> {dst.name:36s} ({dst.stat().st_size:7d} B) anchorFootY={anchor:.4f}")
    print(f"Folha de inspeção: {CONTACT_PATH}")


if __name__ == "__main__":
    main()
