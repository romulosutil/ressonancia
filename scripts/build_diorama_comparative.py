"""Monta um comparativo 3-seeds.webp horizontal a partir de 3 capturas PNG de tela."""

from __future__ import annotations

import sys
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent


def build_comparative(entries: list[tuple[str, Path]], out_path: Path) -> None:
    imgs = [Image.open(p).convert("RGB") for _, p in entries]
    target_h = 1100
    resized = []
    for im in imgs:
        scale = target_h / im.height
        nw = max(1, int(round(im.width * scale)))
        resized.append(im.resize((nw, target_h), Image.Resampling.LANCZOS))

    gap = 18
    header_h = 44
    pad = 18
    total_w = pad * 2 + sum(im.width for im in resized) + gap * (len(resized) - 1)
    total_h = pad * 2 + header_h + target_h
    canvas = Image.new("RGB", (total_w, total_h), (18, 22, 30))
    draw = ImageDraw.Draw(canvas)

    x = pad
    for (title, _), im in zip(entries, resized):
        draw.text((x, pad + 10), title, fill=(224, 232, 240))
        canvas.paste(im, (x, pad + header_h))
        x += im.width + gap

    out_path.parent.mkdir(parents=True, exist_ok=True)
    canvas.save(out_path, "WEBP", quality=92, method=6)
    print(f"Comparativo salvo em {out_path} ({out_path.stat().st_size} B)")


if __name__ == "__main__":
    # Uso: python scripts/build_diorama_comparative.py <out_webp> <label1> <png1> <label2> <png2> <label3> <png3>
    out = Path(sys.argv[1])
    args = sys.argv[2:]
    pairs = [(args[i], Path(args[i + 1])) for i in range(0, len(args), 2)]
    build_comparative(pairs, out)
