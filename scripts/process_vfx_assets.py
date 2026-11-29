"""Processa sprites 2D pintados de VFX e gera ícones em relevo escuro-fantasia (Solvarra) em WebP RGBA."""

from pathlib import Path
import shutil
import sys
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parent.parent
ARTIFACT_DIR = Path(r"C:\Users\sutil\.gemini\antigravity\brain\067b8176-28fe-459e-b2cb-d740eaff4861")
RAW_DIR = ROOT / "assets-staging" / "vfx-painted" / "raw"
OUT_DIR = ROOT / "android" / "app" / "src" / "main" / "res" / "drawable-nodpi"
CONTACT_PATH = ARTIFACT_DIR / "scratch" / "vfx_contact_sheet.png"

VFX_SPECS = [
    ("vfx_flame_slash", "black", 0.04),
    ("vfx_ember_burst", "black", 0.04),
    ("vfx_ice_shatter", "black", 0.04),
    ("vfx_boss_cleave", "black", 0.08),
    ("vfx_beast_claw", "black", 0.04),
    ("vfx_seismic_impact", "white", 0.06),
    ("vfx_hit_sparks", "black", 0.04),
    ("vfx_arcane_aura", "black", 0.08),
]

ICON_NAMES = [
    "ic_role_attack_painted",
    "ic_role_defense_painted",
    "ic_role_control_painted",
    "ic_role_inspiration_painted",
    "ic_role_bridge_painted",
]


def find_latest_source(prefix: str) -> Path:
    candidates = sorted(
        list(RAW_DIR.glob(f"{prefix}.*")) + list(ARTIFACT_DIR.glob(f"{prefix}_*.*")),
        key=lambda p: p.stat().st_mtime,
        reverse=True,
    )
    if not candidates:
        raise FileNotFoundError(f"Asset nao encontrado para prefixo: {prefix}")
    src = candidates[0]
    RAW_DIR.mkdir(parents=True, exist_ok=True)
    raw_copy = RAW_DIR / f"{prefix}{src.suffix.lower()}"
    if src.resolve() != raw_copy.resolve():
        shutil.copy2(src, raw_copy)
    return raw_copy


def _pad_image(img: Image.Image, pad_ratio: float, fill: tuple[int, int, int]) -> Image.Image:
    if pad_ratio <= 0.0:
        return img
    w, h = img.size
    pad = max(4, int(max(w, h) * pad_ratio))
    canvas = Image.new("RGB", (w + pad * 2, h + pad * 2), fill)
    canvas.paste(img, (pad, pad))
    return canvas


def extract_black_bg_vfx(src_path: Path, dst_path: Path, pad_ratio: float = 0.04, size: int = 512) -> None:
    img = Image.open(src_path).convert("RGB")
    img = _pad_image(img, pad_ratio, (0, 0, 0)).resize((size, size), Image.Resampling.LANCZOS)
    rgb = np.asarray(img, dtype=np.float32) / 255.0

    # Luminância máxima com corte suave de fundo preto e un-premultiply para evitar halo cinza.
    luma = np.max(rgb, axis=2)
    alpha = np.clip((luma - 0.045) / 0.955, 0.0, 1.0) ** 0.85

    # Máscara suave nas bordas (últimos 4% das margens) garantindo zero costura retangular.
    yy, xx = np.mgrid[0:size, 0:size]
    nx = np.minimum(xx, size - 1 - xx) / (size * 0.04)
    ny = np.minimum(yy, size - 1 - yy) / (size * 0.04)
    edge_mask = np.clip(np.minimum(nx, ny), 0.0, 1.0)
    edge_mask = edge_mask * edge_mask * (3.0 - 2.0 * edge_mask)
    alpha = alpha * edge_mask

    safe_a = np.maximum(alpha[..., None], 0.004)
    unpremul = np.clip(rgb / safe_a, 0.0, 1.0)
    unpremul[alpha < 0.015] = 0.0
    alpha[alpha < 0.015] = 0.0

    rgba = np.dstack([unpremul, alpha])
    out_img = Image.fromarray((np.clip(rgba, 0.0, 1.0) * 255.0 + 0.5).astype(np.uint8), "RGBA")
    dst_path.parent.mkdir(parents=True, exist_ok=True)
    out_img.save(dst_path, "WEBP", quality=92, method=6)


def _dilate_mask(mask: np.ndarray, radius: int) -> np.ndarray:
    cur = mask.copy()
    for _ in range(radius):
        nxt = cur.copy()
        nxt[1:, :] |= cur[:-1, :]
        nxt[:-1, :] |= cur[1:, :]
        nxt[:, 1:] |= cur[:, :-1]
        nxt[:, :-1] |= cur[:, 1:]
        cur = nxt
    return cur


def extract_white_bg_vfx(src_path: Path, dst_path: Path, pad_ratio: float = 0.06, size: int = 512) -> None:
    img = Image.open(src_path).convert("RGB")
    img = _pad_image(img, pad_ratio, (255, 255, 255)).resize((size, size), Image.Resampling.LANCZOS)
    rgb = np.asarray(img, dtype=np.float32) / 255.0
    h, w, _ = rgb.shape

    white_dist = np.linalg.norm(1.0 - rgb, axis=2) / np.sqrt(3.0)
    sat = np.max(rgb, axis=2) - np.min(rgb, axis=2)

    # Flood-fill BFS a partir das bordas pelo branco limpo conectado.
    is_pure_white = (white_dist < 0.14) & (sat < 0.10)
    visited = np.zeros((h, w), dtype=bool)
    queue: list[tuple[int, int]] = []
    for x in range(w):
        for y in (0, h - 1):
            if is_pure_white[y, x] and not visited[y, x]:
                visited[y, x] = True
                queue.append((y, x))
    for y in range(h):
        for x in (0, w - 1):
            if is_pure_white[y, x] and not visited[y, x]:
                visited[y, x] = True
                queue.append((y, x))

    idx = 0
    while idx < len(queue):
        cy, cx = queue[idx]
        idx += 1
        for dy, dx in ((-1, 0), (1, 0), (0, -1), (0, 1)):
            ny, nx = cy + dy, cx + dx
            if 0 <= ny < h and 0 <= nx < w and not visited[ny, nx] and is_pure_white[ny, nx]:
                visited[ny, nx] = True
                queue.append((ny, nx))

    # Faixa externa (até 18px do fundo branco): poeira e bordas claras ganham alfa translúcido + un-premultiply de branco.
    outer_dust_zone = _dilate_mask(visited, 18) & (~visited)
    dust_alpha = np.clip((white_dist - 0.06) / 0.30 + sat * 1.4, 0.0, 1.0)
    dust_alpha = dust_alpha * dust_alpha * (3.0 - 2.0 * dust_alpha)

    alpha = (~visited).astype(np.float32)
    alpha = np.where(outer_dust_zone, np.minimum(alpha, dust_alpha), alpha)

    # Un-premultiply sobre fundo branco (1.0) apenas na faixa translúcida para zerar o halo branco.
    unpremul = rgb.copy()
    translucent = (alpha > 0.015) & (alpha < 0.995)
    safe_a = np.maximum(alpha[..., None], 0.04)
    recovered = np.clip((rgb - (1.0 - alpha[..., None])) / safe_a, 0.0, 1.0)
    unpremul = np.where(translucent[..., None], recovered, unpremul)

    # Anti-halo extra na borda externa imediata (desaturação quente leve) e limpeza abaixo do limiar.
    yy, xx = np.mgrid[0:size, 0:size]
    nx = np.minimum(xx, size - 1 - xx) / (size * 0.04)
    ny = np.minimum(yy, size - 1 - yy) / (size * 0.04)
    edge_mask = np.clip(np.minimum(nx, ny), 0.0, 1.0)
    alpha *= edge_mask
    unpremul[alpha < 0.02] = 0.0
    alpha[alpha < 0.02] = 0.0

    rgba = np.dstack([unpremul, alpha])
    out_img = Image.fromarray((np.clip(rgba, 0.0, 1.0) * 255.0 + 0.5).astype(np.uint8), "RGBA")
    dst_path.parent.mkdir(parents=True, exist_ok=True)
    out_img.save(dst_path, "WEBP", quality=92, method=6)


# ---- Gerador procedural em relevo 512->128 para os ícones pintados de função ----

def _sd_box(px: np.ndarray, py: np.ndarray, bx: float, by: float) -> np.ndarray:
    dx = np.abs(px) - bx
    dy = np.abs(py) - by
    return np.hypot(np.maximum(dx, 0.0), np.maximum(dy, 0.0)) + np.minimum(np.maximum(dx, dy), 0.0)


def _sd_circle(px: np.ndarray, py: np.ndarray, r: float) -> np.ndarray:
    return np.hypot(px, py) - r


def _sd_segment(px: np.ndarray, py: np.ndarray, ax: float, ay: float, bx: float, by: float) -> np.ndarray:
    pax, pay = px - ax, py - ay
    bax, bay = bx - ax, by - ay
    h = np.clip((pax * bax + pay * bay) / (bax * bax + bay * bay + 1e-8), 0.0, 1.0)
    return np.hypot(pax - bax * h, pay - bay * h)


def _rotate(px: np.ndarray, py: np.ndarray, angle_rad: float) -> tuple[np.ndarray, np.ndarray]:
    c, s = np.cos(angle_rad), np.sin(angle_rad)
    return px * c - py * s, px * s + py * c


def _shade_relief(
    parts: list[tuple[np.ndarray, np.ndarray, np.ndarray, float, float, float]],
    size: int = 512,
    outline_px: float = 0.024,
) -> Image.Image:
    """Compõe partes com campo de distância, relevo chanfrado, luz chave + rim e contorno #2A1A12."""
    # parts: [(sd, base_rgb_grid (H,W,3), spec_strength, metalness, bevel_width)]
    h_buf = np.zeros((size, size), dtype=np.float32)
    col_buf = np.zeros((size, size, 3), dtype=np.float32)
    spec_buf = np.zeros((size, size), dtype=np.float32)
    metal_buf = np.zeros((size, size), dtype=np.float32)

    union_sd = np.full((size, size), 1.0, dtype=np.float32)
    for sd, _, _, _, _ in parts:
        union_sd = np.minimum(union_sd, sd)

    # Gradiente de textura pictórica sutil determinística.
    rng = np.random.default_rng(42)
    brush = Image.fromarray((rng.normal(0.0, 1.0, (size // 4, size // 4)) * 24 + 128).clip(0, 255).astype(np.uint8), "L")
    brush = brush.resize((size, size), Image.Resampling.BICUBIC)
    grain = (np.asarray(brush, dtype=np.float32) / 255.0 - 0.5) * 0.07

    aa = 2.0 / size
    for sd, base_col, spec_s, metal, bevel in parts:
        cov = np.clip(0.5 - sd / aa, 0.0, 1.0)
        # Altura chanfrada: sobe rápido na borda até topo abaulado.
        t = np.clip(-sd / bevel, 0.0, 1.0)
        height = np.sin(t * np.pi * 0.5) * 0.85 + t * 0.15
        col_buf = col_buf * (1.0 - cov[..., None]) + base_col * cov[..., None]
        h_buf = h_buf * (1.0 - cov) + height * cov
        spec_buf = spec_buf * (1.0 - cov) + spec_s * cov
        metal_buf = metal_buf * (1.0 - cov) + metal * cov

    # Normal map a partir do heightfield.
    gy, gx = np.gradient(h_buf)
    nz = np.full_like(h_buf, 0.10)
    norm_len = np.sqrt(gx * gx + gy * gy + nz * nz) + 1e-6
    nx_v, ny_v, nz_v = -gx / norm_len, -gy / norm_len, nz / norm_len

    # Luz chave quente (topo-esquerda) + rim frio (baixo-direita).
    lx, ly, lz = -0.52, -0.68, 0.52
    ndotl = np.clip(nx_v * lx + ny_v * ly + nz_v * lz, 0.0, 1.0)
    hx, hy, hz = lx, ly, lz + 1.0
    hl = np.sqrt(hx * hx + hy * hy + hz * hz)
    spec = np.clip(nx_v * (hx / hl) + ny_v * (hy / hl) + nz_v * (hz / hl), 0.0, 1.0) ** 22

    rx, ry, rz = 0.65, 0.60, 0.45
    rim = np.clip(nx_v * rx + ny_v * ry + nz_v * rz, 0.0, 1.0) ** 2.2

    lit = col_buf * (0.48 + 0.68 * ndotl[..., None] + grain[..., None])
    warm_spec = np.array([1.0, 0.94, 0.80], dtype=np.float32)
    cool_rim = np.array([0.48, 0.68, 0.85], dtype=np.float32)
    spec_tint = warm_spec * (1.0 - metal_buf[..., None] * 0.25) + col_buf * (metal_buf[..., None] * 0.45)
    lit += spec_tint * (spec * spec_buf)[..., None] * 0.85
    lit += cool_rim * (rim * 0.16)[..., None]

    # Escurecimento de cavidade nas junções e contorno Solvarra #2A1A12.
    ink = np.array([0x2A / 255.0, 0x1A / 255.0, 0x12 / 255.0], dtype=np.float32)
    inner_mask = np.clip(0.5 - union_sd / aa, 0.0, 1.0)
    outer_mask = np.clip(0.5 - (union_sd - outline_px) / aa, 0.0, 1.0)

    # Mistura suave entre contorno externo escuro e interior iluminado.
    rgb = ink * (1.0 - inner_mask[..., None]) + np.clip(lit, 0.0, 1.0) * inner_mask[..., None]
    alpha = outer_mask
    rgb[alpha < 0.01] = 0.0
    rgba = np.dstack([rgb, alpha])
    return Image.fromarray((np.clip(rgba, 0.0, 1.0) * 255.0 + 0.5).astype(np.uint8), "RGBA")


def _grid(size: int = 512) -> tuple[np.ndarray, np.ndarray]:
    lin = np.linspace(-1.0, 1.0, size, dtype=np.float32)
    yy, xx = np.meshgrid(lin, lin, indexing="ij")
    return xx, yy


def _solid(xx: np.ndarray, c: tuple[float, float, float]) -> np.ndarray:
    out = np.empty(xx.shape + (3,), dtype=np.float32)
    out[..., 0], out[..., 1], out[..., 2] = c
    return out


def _sword_part(xx: np.ndarray, yy: np.ndarray, angle_deg: float) -> list:
    rx, ry = _rotate(xx, yy, np.deg2rad(angle_deg))
    # Lâmina afilada + sulco central
    taper = np.clip((0.35 - ry) / 1.05, 0.0, 1.0)
    half_w = 0.095 * (1.0 - 0.55 * np.maximum(0.0, (-0.15 - ry) / 0.65) ** 1.3)
    blade_sd = np.maximum(np.abs(rx) - np.maximum(0.015, half_w), np.maximum(-ry - 0.78, ry - 0.34))
    # Chanfro médio da lâmina
    blade_col = np.where(
        (rx < 0)[..., None],
        _solid(xx, (0.86, 0.90, 0.96)),
        _solid(xx, (0.62, 0.68, 0.78)),
    )
    # Brilho de brasa sutil perto da ponta
    ember = np.clip((-0.30 - ry) / 0.50, 0.0, 1.0)[..., None] * 0.28
    blade_col = blade_col * (1.0 - ember) + _solid(xx, (0.95, 0.54, 0.22)) * ember

    # Guarda em bronze/ouro
    guard_sd = _sd_box(rx, ry - 0.35, 0.22, 0.055) - 0.02
    guard_col = _solid(xx, (0.85, 0.62, 0.26))
    # Cabo + pomo rubi
    grip_sd = _sd_box(rx, ry - 0.55, 0.05, 0.17) - 0.012
    grip_col = _solid(xx, (0.58, 0.20, 0.16))
    pommel_sd = _sd_circle(rx, ry - 0.74, 0.085)
    pommel_col = _solid(xx, (0.88, 0.66, 0.28))
    return [
        (blade_sd, blade_col, 0.95, 0.85, 0.07),
        (grip_sd, grip_col, 0.30, 0.10, 0.04),
        (guard_sd, guard_col, 0.85, 0.80, 0.05),
        (pommel_sd, pommel_col, 0.90, 0.85, 0.06),
    ]


def generate_icon_attack(dst_path: Path) -> None:
    xx, yy = _grid(512)
    parts = _sword_part(xx, yy - 0.02, -40.0) + _sword_part(xx, yy - 0.02, 40.0)
    # Medalhão central com gema rubi no cruzamento
    ring_sd = _sd_circle(xx, yy + 0.05, 0.17)
    gem_sd = _sd_circle(xx, yy + 0.05, 0.105)
    parts.append((ring_sd, _solid(xx, (0.88, 0.66, 0.28)), 0.9, 0.85, 0.05))
    parts.append((gem_sd, _solid(xx, (0.88, 0.22, 0.18)), 1.0, 0.20, 0.08))
    img = _shade_relief(parts, 512, outline_px=0.036).resize((128, 128), Image.Resampling.LANCZOS)
    img.save(dst_path, "WEBP", lossless=True, quality=100, method=6)


def generate_icon_defense(dst_path: Path) -> None:
    xx, yy = _grid(512)
    # Escudo medieval robusto com ponta ogival inferior e aba superior arqueada.
    top_arch = -0.72 + 0.08 * (xx * xx)
    side_curve = np.abs(xx) - (0.64 - 0.36 * np.clip((yy + 0.05) / 0.90, 0.0, 1.0) ** 1.35)
    bottom_tip = (yy + np.abs(xx) * 0.62) - 0.84
    shield_sd = np.maximum(np.maximum(top_arch - yy, side_curve), bottom_tip) - 0.02
    inner_sd = shield_sd + 0.11

    # Esmalte heráldico em 4 quadrantes texturizados (azul aço escuro e ciano glaciar)
    q_mask = ((xx * (yy + 0.04)) >= 0)[..., None]
    inner_col = np.where(q_mask, _solid(xx, (0.24, 0.50, 0.68)), _solid(xx, (0.48, 0.78, 0.90)))
    # Cruz dourada central + bossa em ouro
    cross_v = _sd_box(xx, yy - 0.02, 0.048, 0.62)
    cross_h = _sd_box(xx, yy + 0.04, 0.46, 0.048)
    cross_sd = np.maximum(np.minimum(cross_v, cross_h), inner_sd + 0.02)
    boss_sd = _sd_circle(xx, yy + 0.04, 0.14)

    parts = [
        (shield_sd, _solid(xx, (0.58, 0.64, 0.72)), 0.85, 0.85, 0.08),  # aro de aço forjado
        (inner_sd, inner_col, 0.55, 0.30, 0.06),
        (cross_sd, _solid(xx, (0.88, 0.68, 0.28)), 0.90, 0.85, 0.04),
        (boss_sd, _solid(xx, (0.95, 0.76, 0.36)), 1.00, 0.90, 0.09),
    ]
    img = _shade_relief(parts, 512, outline_px=0.040).resize((128, 128), Image.Resampling.LANCZOS)
    img.save(dst_path, "WEBP", lossless=True, quality=100, method=6)


def generate_icon_control(dst_path: Path) -> None:
    xx, yy = _grid(512)
    # Cristal hexagonal multifacetado em âmbar-violeta com garras de ouro.
    ax, ay = np.abs(xx), np.abs(yy)
    hex_sd = np.maximum(ax - 0.40, (ax * 0.56 + ay * 0.83) - 0.66) - 0.01
    # Facetas internas de refração
    facet_col = np.where((xx < 0)[..., None], _solid(xx, (0.64, 0.42, 0.92)), _solid(xx, (0.45, 0.24, 0.74)))
    core_highlight = np.exp(-((xx + 0.08) ** 2 + (yy + 0.12) ** 2) * 8.0)[..., None]
    facet_col = np.clip(facet_col + _solid(xx, (0.30, 0.28, 0.38)) * core_highlight, 0.0, 1.0)

    # Garras/anel de bronze nos cantos superior e inferior
    claw_top = _sd_box(xx, yy + 0.54, 0.24, 0.11) - 0.02
    claw_bot = _sd_box(xx, yy - 0.54, 0.24, 0.11) - 0.02
    halo_ring = np.abs(_sd_circle(xx, yy, 0.64)) - 0.045
    parts = [
        (halo_ring, _solid(xx, (0.78, 0.56, 0.24)), 0.85, 0.80, 0.04),
        (hex_sd, facet_col, 1.00, 0.25, 0.16),
        (claw_top, _solid(xx, (0.88, 0.66, 0.28)), 0.90, 0.85, 0.05),
        (claw_bot, _solid(xx, (0.88, 0.66, 0.28)), 0.90, 0.85, 0.05),
    ]
    img = _shade_relief(parts, 512, outline_px=0.038).resize((128, 128), Image.Resampling.LANCZOS)
    img.save(dst_path, "WEBP", lossless=True, quality=100, method=6)


def generate_icon_inspiration(dst_path: Path) -> None:
    xx, yy = _grid(512)
    # Estrela solar de 4 pontas + raios diagonais menores + núcleo radiante.
    ax, ay = np.abs(xx), np.abs(yy)
    star4 = np.maximum(ax + ay - 0.78, np.sqrt(ax) + np.sqrt(ay) - 1.15)
    star4_sd = (np.power(ax + 1e-4, 0.62) + np.power(ay + 1e-4, 0.62) - 0.86) * 0.75
    rx, ry = _rotate(xx, yy, np.pi / 4.0)
    arx, ary = np.abs(rx), np.abs(ry)
    diag_sd = (np.power(arx + 1e-4, 0.68) + np.power(ary + 1e-4, 0.68) - 0.66) * 0.75
    core_sd = _sd_circle(xx, yy, 0.20)

    parts = [
        (diag_sd, _solid(xx, (0.82, 0.54, 0.18)), 0.85, 0.80, 0.07),
        (star4_sd, _solid(xx, (0.96, 0.76, 0.30)), 0.95, 0.85, 0.10),
        (core_sd, _solid(xx, (1.00, 0.94, 0.68)), 1.00, 0.30, 0.10),
    ]
    img = _shade_relief(parts, 512, outline_px=0.038).resize((128, 128), Image.Resampling.LANCZOS)
    img.save(dst_path, "WEBP", lossless=True, quality=100, method=6)


def generate_icon_bridge(dst_path: Path) -> None:
    xx, yy = _grid(512)
    # Dois elos entrelaçados (ouro solar à esquerda + glaciar ciano à direita) + centelha central.
    left_ring = np.abs(_sd_circle(xx + 0.24, yy, 0.36)) - 0.095
    right_ring = np.abs(_sd_circle(xx - 0.24, yy, 0.36)) - 0.095
    spark_sd = _sd_circle(xx, yy, 0.13)

    # Intercala profundidade para parecer realmente entrelaçado no centro.
    top_half = yy < 0.0
    right_top = np.where(top_half, right_ring, 1.0)
    right_bot = np.where(~top_half, right_ring, 1.0)

    parts = [
        (right_bot, _solid(xx, (0.36, 0.80, 0.92)), 0.95, 0.75, 0.07),
        (left_ring, _solid(xx, (0.94, 0.68, 0.26)), 0.95, 0.85, 0.07),
        (right_top, _solid(xx, (0.42, 0.84, 0.94)), 0.95, 0.75, 0.07),
        (spark_sd, _solid(xx, (1.00, 0.95, 0.78)), 1.00, 0.25, 0.08),
    ]
    img = _shade_relief(parts, 512, outline_px=0.038).resize((128, 128), Image.Resampling.LANCZOS)
    img.save(dst_path, "WEBP", lossless=True, quality=100, method=6)


ICON_GENERATORS = {
    "ic_role_attack_painted": generate_icon_attack,
    "ic_role_defense_painted": generate_icon_defense,
    "ic_role_control_painted": generate_icon_control,
    "ic_role_inspiration_painted": generate_icon_inspiration,
    "ic_role_bridge_painted": generate_icon_bridge,
}


def build_contact_sheet() -> None:
    cols = 5
    cell = 200
    rows = 3
    sheet = Image.new("RGBA", (cols * cell, rows * cell), (22, 27, 36, 255))
    draw = ImageDraw.Draw(sheet)

    all_items = [(n, True) for n, _, _ in VFX_SPECS] + [(n, False) for n in ICON_NAMES]
    for i, (name, is_vfx) in enumerate(all_items):
        r, c = divmod(i, cols)
        x0, y0 = c * cell, r * cell
        p = OUT_DIR / f"{name}.webp"
        sprite = Image.open(p).convert("RGBA")
        if is_vfx:
            thumb = sprite.resize((164, 164), Image.Resampling.LANCZOS)
            sheet.alpha_composite(thumb, (x0 + 18, y0 + 24))
        else:
            thumb_lg = sprite.resize((120, 120), Image.Resampling.LANCZOS)
            thumb_sm = sprite.resize((24, 24), Image.Resampling.LANCZOS)
            sheet.alpha_composite(thumb_lg, (x0 + 16, y0 + 44))
            sheet.alpha_composite(thumb_sm, (x0 + 150, y0 + 92))
        draw.text((x0 + 8, y0 + 4), name, fill=(240, 224, 188, 255))

    CONTACT_PATH.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(CONTACT_PATH, "PNG")


def main() -> int:
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    for name, bg_mode, pad in VFX_SPECS:
        src = find_latest_source(name)
        dst = OUT_DIR / f"{name}.webp"
        if bg_mode == "white":
            extract_white_bg_vfx(src, dst, pad_ratio=pad)
        else:
            extract_black_bg_vfx(src, dst, pad_ratio=pad)
        print(f"VFX OK ({bg_mode}): {src.name} -> {dst.name} ({dst.stat().st_size} bytes)")
    for name in ICON_NAMES:
        dst = OUT_DIR / f"{name}.webp"
        ICON_GENERATORS[name](dst)
        print(f"ICON OK (relief): {dst.name} ({dst.stat().st_size} bytes)")
    build_contact_sheet()
    print(f"Contact sheet: {CONTACT_PATH}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
