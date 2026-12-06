# Registro de Produção de Assets — Staging

Conforme [guia-assets-google-flow.md](../docs/guia-assets-google-flow.md) §1.7 e §7: registro de arquivo, prompt-fonte, referências usadas, data e classificação (`_final` ou `_rejeitada`).

## 02/12/2026 · Fechamento de Arte de Solvarra (P36 + P28 + P31)

| Ativo final (`drawable-nodpi/`) | Staging (`assets-staging/`) | Prompt / Brief | Referências | Data | Status |
|---|---|---|---|---|---|
| `sprite_sentinela_ancestral_preparo.webp` + `_glow.webp` | `inimigos/raw_p36/sprite_sentinela_ancestral_preparo.png` | E3 de `inimigos/PROMPTS-LOTE-5.md` (`HAMMER WIND-UP`, `#FF00FF`, `facing = +1`) | `inimigos/referencias/sprite_sentinela_ancestral.png` | 02/12/2026 | `_final` |
| `sprite_sentinela_ancestral_golpe.webp` + `_glow.webp` | `inimigos/raw_p36/sprite_sentinela_ancestral_golpe.png` | `HAMMER SLAM STRIKE`, `#FF00FF`, alinhado pelo núcleo do peito via `process_batch_b.py --ancestral` | `inimigos/referencias/sprite_sentinela_ancestral.png` + `preparo` | 02/12/2026 | `_final` |
| `art_golpe_de_forja.jpg` | `cartas/raw_p28/golpe_de_forja_bronze.png` | `entregas/arte-flow-0.7.0/prompts-d3/golpe_de_forja.txt` (`840×1080`, espada contínua, on-model) | `herois/rhen/ref_rhen_{frente,3q,rosto}_final.jpg` | 02/12/2026 | `_final` |
| `art_bigorna_firme.jpg` | `cartas/raw_p28/bigorna_firme.png` | `docs/arte-cartas-anime.md` §6.2 `bigorna_firme` + enquadramento de base calma (`_frame_bigorna_calm_bottom`) | `herois/rhen/ref_rhen_{frente,3q,rosto}_final.jpg` | 02/12/2026 | `_final` |
| `art_runa_da_fissura.jpg` | `cartas/raw_p28/runa_da_fissura.png` | `docs/arte-cartas-anime.md` §6.3 `runa_da_fissura` (`840×1080`, traço dourado abstrato) | `herois/ilsa/ref_ilsa_{frente,3q,rosto}_final.jpg` | 02/12/2026 | `_final` |
| `art_ponte_de_geada.jpg` | `cartas/raw_p28/ponte_de_geada.png` | Ponte da dupla (v3: mão feminina morena da Ilsa à esquerda mais baixa, antebraço do Rhen à direita mais alto, cristal de gelo + fio dourado) | `art_ponte_flamejante.jpg` + `ref_{ilsa,rhen}_frente_final.jpg` | 03/12/2026 | `_final` |
| — | `cartas/raw_p28/rejeitadas/golpe_de_forja_prata_offmodel_bracadeira.png` | Tentativa Prata de `golpe_de_forja` | `herois/rhen/ref_rhen_{frente,3q,rosto}_final.jpg` | 02/12/2026 | `_rejeitada` (braçadeira de aço no braço direito e arco invadindo topo `5%`) |
| — | `cartas/raw_p28/rejeitadas/ponte_de_geada_rejeitada_{1,2}_maos_masculinas.jpg` | Tentativa 1 de `ponte_de_geada` no Flow | — | 02/12/2026 | `_rejeitada` (mãos masculinas e posição anatômica de braços incompatível) |
| — | `cartas/raw_p28/rejeitadas/ponte_de_geada_rejeitada_v2_altura_4dedos.jpg` | Tentativa 2 de `ponte_de_geada` | `art_ponte_flamejante.jpg` + `ref_{ilsa,rhen}_frente_final.jpg` | 03/12/2026 | `_rejeitada` (Ilsa parecia mais alta que Rhen e mão da Ilsa com 4 dedos) |

### Pendentes
- Variantes de nível Prata e Ouro de `golpe_de_forja` (`art_golpe_de_forja_bronze.jpg` + `art_golpe_de_forja_ouro.jpg` quando os 3 tiers estiverem completos; `golpe_de_forja_bronze.png` já está aprovada no staging).
