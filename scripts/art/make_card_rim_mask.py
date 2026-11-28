"""Outer rim mask of the painted card frame (card faces, 0.5 UI pass).

The approved Solvarra frame (`ui_solvarra_card_frame_approved.png`) carries a near-black ink outline around its whole silhouette. On the
dark app background that outline, plus the backing that showed through the frame's transparent margin, read as a black "mark" around
every card. This script extracts that outer ink line into an alpha mask; the app draws the mask over the frame tinted with the
`GameColorTokens.CardRim` token (GameDesignSystem.kt), so the rim colour is a design token instead of being baked into the painting.

    python -I scripts/art/make_card_rim_mask.py                 # writes res/drawable-nodpi/ui_solvarra_card_frame_rim.png
    python -I scripts/art/make_card_rim_mask.py --preview DIR   # also writes DIR/card_rim_preview.png (before / after on navy)

Selection per pixel:
    exterior = transparent pixels (alpha < 16) connected to the image border
    distance = distance to the exterior (px)
    darkness = 1 at max(R,G,B) <= DARK_FULL, ramping to 0 at DARK_NONE
    reach    = 1 up to RIM_FULL px from the exterior, ramping to 0 at RIM_NONE
    mask A   = source alpha * darkness * reach   (RGB white)
Only the outer outline is touched: the inner ink around the art window and the engraving stay as painted.
"""
from __future__ import annotations

import argparse
from pathlib import Path

import numpy as np
from PIL import Image
from scipy import ndimage as ndi

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "android/app/src/main/res/drawable-nodpi"
SOURCE = RES / "ui_solvarra_card_frame_approved.png"
TARGET = RES / "ui_solvarra_card_frame_rim.png"

DARK_FULL, DARK_NONE = 45.0, 95.0
RIM_FULL, RIM_NONE = 7.0, 10.0


def rim_mask(rgba: np.ndarray) -> np.ndarray:
    alpha = rgba[..., 3].astype(np.float32)
    rgb = rgba[..., :3].astype(np.float32)
    transparent = alpha < 16
    labels, _ = ndi.label(transparent)
    border = set(np.unique(np.concatenate([labels[0], labels[-1], labels[:, 0], labels[:, -1]]).tolist())) - {0}
    exterior = np.isin(labels, list(border))
    distance = ndi.distance_transform_edt(~exterior)
    darkness = np.clip((DARK_NONE - rgb.max(-1)) / (DARK_NONE - DARK_FULL), 0, 1)
    reach = np.clip((RIM_NONE - distance) / (RIM_NONE - RIM_FULL), 0, 1)
    reach[exterior] = 0
    return (alpha * darkness * reach).clip(0, 255).astype(np.uint8)


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--preview", type=Path)
    args = parser.parse_args()
    source = np.array(Image.open(SOURCE).convert("RGBA"))
    mask = rim_mask(source)
    out = np.zeros_like(source)
    out[..., :3] = 255
    out[..., 3] = mask
    Image.fromarray(out, "RGBA").save(TARGET, optimize=True)
    print(f"{TARGET.name}: {int((mask > 0).sum())} rim px")
    if args.preview:
        args.preview.mkdir(parents=True, exist_ok=True)
        frame = Image.fromarray(source, "RGBA")
        rim = np.zeros_like(source)
        rim[..., :3] = (0xB0, 0x8D, 0x57)
        rim[..., 3] = mask
        after = Image.alpha_composite(frame, Image.fromarray(rim, "RGBA"))
        canvas = Image.new("RGBA", (frame.width * 2 + 60, frame.height + 40), (0x10, 0x1A, 0x24, 255))
        canvas.alpha_composite(frame, (20, 20))
        canvas.alpha_composite(after, (frame.width + 40, 20))
        canvas.convert("RGB").resize((canvas.width // 3, canvas.height // 3)).save(args.preview / "card_rim_preview.png")


if __name__ == "__main__":
    main()
