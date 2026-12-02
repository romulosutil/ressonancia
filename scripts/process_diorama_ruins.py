"""Processa todas as 14 artes-mestras pintadas das Ruinas e compoe o kit modular WebP (Diorama 2.5D v1.0)."""

from __future__ import annotations

from pathlib import Path
from diorama_pipeline import AssetSpec, ROOT, process_biome_kit

RAW_DIR = ROOT / "assets-staging" / "diorama-ruins" / "raw"
CONTACT_PATH = ROOT / "assets-staging" / "diorama-ruins" / "contact_sheet.png"

SPECS = [
    AssetSpec("ruins_sky_vault", "sky", 1080, 960, quality=90),
    AssetSpec("ruins_sky_breach", "sky", 1080, 960, quality=90),
    AssetSpec("ruins_floor_base", "floor", 1080, 1400, quality=90),
    AssetSpec("ruins_decal_crack", "decal", 512, 256, pad=8),
    AssetSpec("ruins_decal_moss_slabs", "decal", 512, 256, pad=8),
    AssetSpec("ruins_decal_rune_ring", "decal_stretch", 640, 214, pad=6),
    AssetSpec("ruins_landmark_arch", "landmark", 760, 720, pad=10),
    AssetSpec("ruins_landmark_sentinel_statue", "landmark", 640, 780, pad=10),
    AssetSpec("ruins_prop_pillar_short", "mid_prop", 320, 440, pad=10),
    AssetSpec("ruins_prop_pillar_tall", "mid_prop", 340, 680, pad=10),
    AssetSpec("ruins_prop_rubble_cluster", "mid_prop", 380, 240, pad=10),
    AssetSpec("ruins_prop_brazier_cold", "mid_prop", 280, 320, pad=10),
    AssetSpec("ruins_fg_left_slab", "near_left", 360, 480, pad=0),
    AssetSpec("ruins_fg_right_stones", "near_right", 360, 440, pad=0),
]


def main() -> None:
    process_biome_kit("Ruinas v1.0", RAW_DIR, CONTACT_PATH, SPECS)


if __name__ == "__main__":
    main()
