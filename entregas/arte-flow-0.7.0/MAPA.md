# MAPA · Artes do Flow para a D3 (`0.7.0-beta.2`)

**Atualização de 02/12/2026 (Fechamento parcial de arte de Solvarra — pós-auditoria):**
- **Aprovação E1:** o autor aprovou em `02/12/2026` as **13 cartas E1** (`26` arquivos de nível em `SolvarraCardTierArt`) já integradas em [`MAPA-niveis.png`](MAPA-niveis.png), sem necessidade de regeneração.
- **Novas artes base definitivas integradas (`840×1080`, `>= 150 KB`, sem EXIF, em `drawable-nodpi/`):**
  - `Golpe de Forja` (`art_golpe_de_forja.jpg`, gerada a partir de `golpe_de_forja_bronze.png` 100% on-model; removida a tentativa Prata off-model com braçadeira invertida para `rejeitadas/` e mantida fora de `SolvarraCardTierArt` até que Prata e Ouro existam para evitar prévia duplicada);
  - `Bigorna Firme` (`art_bigorna_firme.jpg`, reenquadrada com base calma acima da placa do nome);
  - `Runa da Fissura` (`art_runa_da_fissura.jpg`).
  - Folha de conferência em [`solvarra_cartas_sheet.jpg`](../evidencias-0.7.0/arte-bloco-b/solvarra_cartas_sheet.jpg) e captura real no aparelho em [`cartas-solvarra-reais-360.png`](../evidencias-0.7.0/arte-bloco-b/cartas-solvarra-reais-360.png).
- **Restante em Solvarra (P28, bloqueado por cota HTTP 429 de `~4h52m`):** `Ponte de Geada` (`art_ponte_de_geada.jpg`) e as variantes Prata/Ouro de `Golpe de Forja` (o staging `golpe_de_forja_bronze.png` já está pronto para compor o trio quando Prata e Ouro forem geradas).

> **Aviso sobre as seções abaixo:** as tabelas das seções D3, Inventário e E1 abaixo preservam o **registro histórico de 25–26/11/2026** (quando `Golpe de Forja` usava as variantes antigas arquivadas e `Bigorna Firme`/`Runa da Fissura` ainda eram provisórias). O estado vigente é o bloco de `02/12/2026` acima.

**Revisão histórica de 26/11/2026:** a arte própria do **Golpe de Forja** havia sido retirada da `0.7.0-beta.4` (build 52) a pedido do autor. Os três recortes retirados continuam [arquivados para referência](arquivadas-golpe-de-forja/).

Projeto do Flow `39505b15-…` ("out. 19 - 15:12"), conta do autor, 25/11/2026. Folha de contato: [`MAPA-folha.png`](MAPA-folha.png) (arte final no jogo + variantes escolhidas e recusadas). Dados: [`manifesto.json`](manifesto.json) (inventário das coleções) e [`manifesto-d3.json`](manifesto-d3.json) (geração da D3).

## Resumo

1. **Inventário.** As coleções **Rhen** (18 imagens) e **Ilsa** (15) não tinham arte de nenhuma das 15 cartas provisórias da P28: 21 imagens já estavam no jogo, 8 eram folhas de modelo, 3 eram tentativas recusadas e 1 era ambígua. Isso foi levado ao autor.
2. **Decisão do autor (25/11/2026):** "Construa vc, já que está aí" (gerar as artes no Flow) e **usar a `eeb930e7` ("Man executing sword parry") na Guarda Larga**.
3. **Geração.** As outras 14 cartas foram geradas no mesmo projeto do Flow, com Nano Banana 2.1, proporção 3:4, 3 variantes por carta e as 3 folhas de modelo do herói anexadas (Rhen: frente, três-quartos e rosto; Ilsa: frente, três-quartos com fio de luz e rosto). Os prompts são os v4 do painel de aprovação (§12 de `cartas-base-e-estilos.md`) para as 9 técnicas e prompts novos, no mesmo molde, para as 5 cartas do kit base, que não tinham prompt. Tudo em `prompts-d3/`. Nenhuma imagem veio de fora do Flow.
4. **Escolha** pelos critérios da direção de arte: herói igual à folha de modelo, gesto de técnica com hype nascendo da espada (Rhen) ou das mãos (Ilsa), sem texto nem moldura, mãos e rosto corretos, alvo inteiro no quadro e leitura a 360 dp.

## Cartas resolvidas na D3 (15 de 15)

| Arquivo original (2K) | `CardAbilityId` | Herói | Evidência | Variante escolhida e motivo |
|---|---|---|---|---|
| `Man_executing_sword_parry_…_2K.jpg` (coleção Rhen, `eeb930e7`) | `GUARDA_LARGA` | Rhen | aparo com a espada e contra-ataque em espiral | **aprovada pelo autor** em 25/11/2026; recorte com `y=200` para manter espiral, rosto e mãos |
| `Warrior_strikes_enemy_with_sword_6314766c_2K.jpg` | `GOLPE_DE_FORJA` | Rhen | prompt v4 em `prompts-d3/golpe_de_forja.txt` (conferido no histórico do Flow) | #0 `285d38fa` · rastro do golpe até o escudo, forja ao fundo, alvo inteiro; #1 tem faixa preta no topo (parece moldura), #2 corta o escudo na borda · recusadas: #1 `7f58beba`, #2 `93d0e346` |
| `Warrior_blocks_enemies_with_sword_73fab0ca_2K.jpg` | `MURALHA_RUBRA` | Rhen | prompt v4 em `prompts-d3/muralha_rubra.txt` (conferido no histórico do Flow) | #1 `44cfa418` · muralha de brasas saindo da lâmina e inimigos virando para ele (Provocar legível); #0 e #2 com alvo menos claro · recusadas: #0 `982bb19e`, #2 `bd1b36c8` |
| `Warrior_striking_sword_for_power_2e1317e5_2K.jpg` | `CLAMOR_DA_FORJA` | Rhen | prompt v4 em `prompts-d3/clamor_da_forja.txt` (conferido no histórico do Flow) | #2 `7fde6667` · brasas saem da lâmina na bigorna e chegam à mão do aliado; rosto mais legível que #0 e #1 · recusadas: #0 `5722a033`, #1 `b5763c3b` |
| `Mage_pierces_enemy_with_crystal_852a2eca_2K.jpg` | `AGULHA_DE_CRISTAL` | Ilsa | prompt v4 em `prompts-d3/agulha_de_cristal.txt` (conferido no histórico do Flow) | #1 `413b9ab8` · uma agulha reta até a estrela de gelo no inimigo; #2 corta a mão na borda · recusadas: #0 `5a16e8d3`, #2 `e427fe71` |
| `Mage_casting_light_on_ally_fd006c42_2K.jpg` | `ELO_DE_RESSONANCIA` | Ilsa | prompt v4 em `prompts-d3/elo_de_ressonancia.txt` (conferido no histórico do Flow) | #1 `67eb0877` · anéis de luz saindo das palmas até a mão do aliado; #0 com luva estranha na mão do aliado · recusadas: #0 `fc7bb0f7`, #2 `373a1cd0` |
| `Warrior_sheathing_sword_with_fire_326f533a_2K.jpg` | `CORTE_DO_OGRO` | Rhen | prompt v4 em `prompts-d3/corte_do_ogro.txt` (conferido no histórico do Flow) | #1 `5b20b2e5` · convés de navio, rastro de fogo contínuo até o inimigo atrás, espada indo à bainha; #2 ainda com a espada erguida · recusadas: #0 `8e10a68e`, #2 `b27cb3f9` |
| `Warrior_parries_attack_with_sword_8d800bdf_2K.jpg` | `LAMINA_DE_FERRO_NEGRO` | Rhen | prompt v4 em `prompts-d3/lamina_de_ferro_negro.txt` (conferido no histórico do Flow) | #0 `e3b6ba5f` · lâmina negra com borda em brasa e anel de faíscas no impacto, mais leitura que #1 e #2 · recusadas: #1 `fc497e6f`, #2 `3fed76f8` |
| `Warrior_draws_glowing_X_83bd15f6_2K.jpg` | `CRUZ_DO_AMANHECER` | Rhen | prompt v4 em `prompts-d3/cruz_do_amanhecer.txt` (conferido no histórico do Flow) | #0 `dc96f4bd` · traço dourado sobre o inimigo e a lâmina de luz do aliado entrando pela borda; canto superior esquerdo escuro como pede a zona · recusadas: #1 `b7556a6e`, #2 `0dd881f8` |
| `Mage_summoning_crystal_dragon_blast_4a9bae62_2K.jpg` | `DRAGAO_DO_CREPUSCULO` | Ilsa | prompt v4 em `prompts-d3/dragao_do_crepusculo.txt` (conferido no histórico do Flow) | #1 `e920b7eb` · dragão inteiro, feixe reto e explosão dentro do quadro; #0 corta a asa · recusadas: #0 `c7291f91`, #2 `7cd5b844` |
| `Mage_summoning_crystal_spears_c876898b_2K.jpg` | `TRANSMUTACAO_DE_BATALHA` | Ilsa | prompt v4 em `prompts-d3/transmutacao_de_batalha.txt` (conferido no histórico do Flow) | #0 `e636683e` · círculo só de anéis e linhas (sem símbolos), lanças sob os inimigos; #2 tem estrela no círculo, #1 tira o casaco · recusadas: #1 `db990222`, #2 `762d6b84` |
| `Ruby_guardian_reflects_enemy_attack_e515caf5_2K.jpg` | `GUARDIAO_RUBI` | Ilsa | prompt v4 em `prompts-d3/guardiao_rubi.txt` (conferido no histórico do Flow) | #1 `769dbf7b` · criatura de rubi com escudo espelhado e o golpe voltando pela mesma linha; mais clara que #0 e #2 · recusadas: #0 `cedc1f32`, #2 `c156ffab` |
| `Mage_raising_stone_crystal_wall_ccdd9bb6_2K.jpg` | `MURALHA_ALQUIMICA` | Ilsa | prompt v4 em `prompts-d3/muralha_alquimica.txt` (conferido no histórico do Flow) | #1 `f744d757` · muralha de pedra com veios de cristal, golpes estourando nela e linhas saindo das mãos · recusadas: #0 `de0936f2`, #2 `152cae8a` |
| `Spirit_connecting_to_ally_84f33404_2K.jpg` | `PACTO_ANTIGO` | Ilsa | prompt v4 em `prompts-d3/pacto_antigo.txt` (conferido no histórico do Flow) | #2 `31340dcb` · olhos fechados, pássaro de luz e rastro até a mão do aliado sem quebra · recusadas: #0 `30d02413`, #1 `9dd87f18` |
| `Alchemist_transferring_power_to_…_b26ab81c_2K.jpg` | `TROCA_EQUIVALENTE` | Ilsa | prompt v4 em `prompts-d3/troca_equivalente.txt` (conferido no histórico do Flow) | #2 `5f66cef8` · anel de luz entre as palmas, fluxo dourado e fio de cinza (o preço); #0 e #1 menos legíveis · recusadas: #0 `d185a534`, #1 `1b3151e5` |

Originais das geradas em `originais/geradas-d3/` (2K `1792×2400` + `1k/` `896×1200` + `prompts/`), e as 42 variantes em `originais/geradas-d3/variantes-1k/`. Recorte: largura toda, faixa 7:9 centrada (`y=48`), redução para `840×1080` (LANCZOS), JPEG q≈88 sem metadados.

---

# Inventário das coleções (antes da decisão do autor)

## Resultado do inventário

**Nenhuma das 33 imagens é arte das 15 cartas provisórias da P28.** As duas coleções têm:

- **21** artes que **já estão no jogo** (comparação numérica do recorte 7:9 com o drawable atual: diferença média ≤ 9,6, contra ≥ 33 da segunda carta mais parecida; os 2 retratos conferidos a olho);
- **8** folhas de modelo (4 do Rhen, 4 da Ilsa);
- **1** variante recusada da Lança de Cristal;
- **2** tentativas antigas da Onda do Sol Nascente com o poder saindo das mãos e a espada embainhada, que ferem a decisão D de 05/11/2026 ("toda técnica do Rhen nasce da espada", `cartas-base-e-estilos.md` §12);
- **1** imagem ambígua do Rhen (aparo com contra-ataque em espiral) que pode servir à **Guarda Larga**, mas o prompt não nomeia a carta. Fica para o autor decidir.

O restante do projeto (fora das coleções) só tem sprites de inimigos, fundos, a Ponte Flamejante e referências. Não há arte de Voltéria (P10).

## Download

- Cada imagem foi baixada em **2K** (`*_2K.jpg`, 1536×2752, a maior disponível na conta; 4K está bloqueado no plano) e em **1K "tamanho original"** (`1k/*.jpg`, 768×1376), com o nome que o próprio Flow dá ao arquivo.
- As 8 artes finais da Etapa 1 saíram de originais 1536×2752; o 2K é a fonte equivalente. O 1K não chega aos 840 px de largura do recorte sem upscale.
- O prompt de cada imagem está em `originais/<coleção>/prompts/<nome>.txt`. Vários prompts citam obras e personagens de anime; isso fica só nesses arquivos internos, nunca em nome de arquivo, texto do app ou commit.

## Tabela

| Coleção | Arquivo original (2K) | `CardAbilityId` | Herói | Evidência | Situação |
|---|---|---|---|---|---|
| rhen | `Man_executing_sword_parry_a0682944_2K.jpg` | `GUARDA_LARGA?` | Rhen | título no Flow: "Man executing sword parry" | **ambígua · autor decide**: aparo com a espada e contra-ataque em espiral; prompt não nomeia a carta |
| rhen | `Warrior_firing_energy_beam_9e4d5afa_2K.jpg` | — | Rhen | título no Flow: "Warrior firing energy beam" | recusada: raio azul pelas mãos, espada embainhada (fere a decisão D "toda técnica do Rhen nasce da espada"); tentativa antiga da Onda |
| rhen | `Young_adult_shooting_energy_blast_c3176cef_2K.jpg` | — | Rhen | título no Flow: "Young adult shooting energy blast" | recusada: fogo saindo das mãos, espada embainhada (fere a decisão D); tentativa antiga da Onda |
| ilsa | `Woman_throwing_crystal_spear_c5178a28_2K.jpg` | `LANCA_DE_CRISTAL` | Ilsa | título no Flow: "Woman throwing crystal spear" | variante recusada: variante da lança (escudo à esquerda); a do jogo é a outra |
| ilsa | `Woman_casting_glowing_light_thread_2d961419_2K.jpg` | `ELO_INSPIRACAO` | Ilsa | título no Flow: "Woman casting glowing light thread" | já no jogo: = art_elo_inspiracao.jpg |
| ilsa | `Woman_summons_frost_shield_355bddcf_2K.jpg` | `GEADA_PROTETORA` | Ilsa | título no Flow: "Woman summons frost shield" | já no jogo: = art_geada_protetora.jpg |
| ilsa | `Woman_throwing_ice_crystal_spear_64f57178_2K.jpg` | `LANCA_DE_CRISTAL` | Ilsa | título no Flow: "Woman throwing ice crystal spear" | já no jogo: = art_lanca_cristal.jpg |
| ilsa | `Woman_casting_ice_magic_63c1a46e_2K.jpg` | `NEVASCA_DE_DIAMANTES` | Ilsa | título no Flow: "Woman casting ice magic" | já no jogo: = art_nevasca_de_diamantes.jpg |
| ilsa | `Woman_casting_ice_magic_40c07b47_2K.jpg` | `NEVASCA_FINA` | Ilsa | título no Flow: "Woman casting ice magic" | já no jogo: = art_nevasca_fina.jpg |
| ilsa | `Woman_freezing_wolf_with_ice_c12259a1_2K.jpg` | `PRISAO_CRISTAL` | Ilsa | título no Flow: "Woman freezing wolf with ice" | já no jogo: = art_prisao_cristal.jpg |
| ilsa | `Mage_casting_ice_coffin_stance_a274a9d5_2K.jpg` | `RELICARIO_DE_CRISTAL` | Ilsa | título no Flow: "Mage casting ice coffin stance" | já no jogo: = art_relicario_de_cristal.jpg |
| ilsa | `Mage_casting_freezing_ice_energy_37cdbf6c_2K.jpg` | `SENTENCA_DA_AURORA` | Ilsa | título no Flow: "Mage casting freezing ice energy" | já no jogo: = art_sentenca_da_aurora.jpg |
| ilsa | `Woman_summons_light_barrier_0f046c65_2K.jpg` | `VEU_ESPELHADO` | Ilsa | título no Flow: "Woman summons light barrier" | já no jogo: = art_veu_espelhado.jpg |
| ilsa | `Character_portrait_holding_magic…_52fa5688_2K.jpg` | retrato da Ilsa | Ilsa | título no Flow: "Character portrait holding magic…" | já no jogo: = art_ilsa_retrato.jpg |
| rhen | `Character_raising_flaming_sword_93425f92_2K.jpg` | `BRADO_RUBRO` | Rhen | título no Flow: "Character raising flaming sword" | já no jogo: = art_brado_rubro.jpg |
| rhen | `Character_slashing_with_flaming_…_a939b6a5_2K.jpg` | `CORTE_SOLAR` | Rhen | título no Flow: "Character slashing with flaming …" | já no jogo: = art_corte_solar.jpg |
| rhen | `Warrior_summoning_solar_energy_s…_10a45fd1_2K.jpg` | `FORTALEZA_DA_TERRA` | Rhen | título no Flow: "Warrior summoning solar energy s…" | já no jogo: = art_fortaleza_da_terra.jpg |
| rhen | `Warrior_executing_sword_strike_c…_8bba953b_2K.jpg` | `GATILHO_CONTINUO` | Rhen | título no Flow: "Warrior executing sword strike c…" | já no jogo: = art_gatilho_continuo.jpg |
| rhen | `Man_swinging_flaming_sword_80d8d2ed_2K.jpg` | `IMPACTO_ALVORECER` | Rhen | título no Flow: "Man swinging flaming sword" | já no jogo: = art_impacto_alvorecer.jpg |
| rhen | `Character_charging_forward_with_…_c2a9e4dd_2K.jpg` | `INVESTIDA_RUBRA` | Rhen | título no Flow: "Character charging forward with …" | já no jogo: = art_investida_rubra.jpg |
| rhen | `Character_slashing_with_flaming_…_86e48836_2K.jpg` | `LAMINA_ASCENDENTE` | Rhen | título no Flow: "Character slashing with flaming …" | já no jogo: = art_lamina_ascendente.jpg |
| rhen | `Warrior-blacksmith_slashing_with…_833e6267_2K.jpg` | `ONDA_DO_SOL_NASCENTE` | Rhen | título no Flow: "Warrior-blacksmith slashing with…" | já no jogo: = art_onda_do_sol_nascente.jpg |
| rhen | `Character_in_defensive_guard_stance_e9a691a5_2K.jpg` | `POSTURA_LEAO` | Rhen | título no Flow: "Character in defensive guard stance" | já no jogo: = art_postura_leao.jpg |
| rhen | `Warrior_awakening_supreme_willpo…_314431d8_2K.jpg` | `VONTADE_DO_REI` | Rhen | título no Flow: "Warrior awakening supreme willpo…" | já no jogo: = art_vontade_do_rei.jpg |
| rhen | `Character_portrait_holding_flami…_784bb566_2K.jpg` | retrato do Rhen | Rhen | título no Flow: "Character portrait holding flami…" | já no jogo: = art_rhen_retrato.jpg |
| ilsa | `Mage_character_reference_sheet_d760dad2_2K.jpg` | — | Ilsa | título no Flow: "Mage character reference sheet" | folha de modelo: folha de modelo (frente) |
| ilsa | `Young_mage_casting_light_d76fe1f2_2K.jpg` | — | Ilsa | título no Flow: "Young mage casting light" | folha de modelo: folha de modelo (três-quartos, fio de luz) |
| ilsa | `Character_reference_sheet_back_view_76cd46b7_2K.jpg` | — | Ilsa | título no Flow: "Character reference sheet back view" | folha de modelo: folha de modelo (costas) |
| ilsa | `Character_reference_sheet_illust…_f58dadfc_2K.jpg` | — | Ilsa | título no Flow: "Character reference sheet illust…" | folha de modelo: folha de modelo (rosto) |
| rhen | `Warrior_character_reference_sheet_df8a160b_2K.jpg` | — | Rhen | título no Flow: "Warrior character reference sheet" | folha de modelo: folha de modelo (frente) |
| rhen | `Character_reference_sheet_back_view_5eb5ab32_2K.jpg` | — | Rhen | título no Flow: "Character reference sheet back view" | folha de modelo: folha de modelo (costas) |
| rhen | `Character_face_close-up_expression_692a12ef_2K.jpg` | — | Rhen | título no Flow: "Character face close-up expression" | folha de modelo: folha de modelo (rosto) |
| rhen | `Character_reference_sheet_standi…_40242fb4_2K.jpg` | — | Rhen | título no Flow: "Character reference sheet standi…" | folha de modelo: folha de modelo (três-quartos) |

## As 15 cartas da P28

| `CardAbilityId` | Herói | Arte no Flow | Arte de hoje (provisória) |
|---|---|---|---|
| `GOLPE_DE_FORJA` | Rhen | nenhuma | `art_impacto_alvorecer.jpg` |
| `MURALHA_RUBRA` | Rhen | nenhuma | `art_postura_leao.jpg` |
| `CLAMOR_DA_FORJA` | Rhen | nenhuma | `art_brado_rubro.jpg` |
| `AGULHA_DE_CRISTAL` | Ilsa | nenhuma | `art_prisao_cristal.jpg` |
| `ELO_DE_RESSONANCIA` | Ilsa | nenhuma | `art_elo_inspiracao.jpg` |
| `CORTE_DO_OGRO` | Rhen | nenhuma | `art_impacto_alvorecer.jpg` |
| `GUARDA_LARGA` | Rhen | nenhuma; candidata ambígua `eeb930e7` (Rhen, aparo e contra-ataque) | `art_postura_leao.jpg` |
| `LAMINA_DE_FERRO_NEGRO` | Rhen | nenhuma | `art_postura_leao.jpg` |
| `CRUZ_DO_AMANHECER` | Rhen | nenhuma | `art_brado_rubro.jpg` |
| `DRAGAO_DO_CREPUSCULO` | Ilsa | nenhuma | `art_prisao_cristal.jpg` |
| `TRANSMUTACAO_DE_BATALHA` | Ilsa | nenhuma | `art_prisao_cristal.jpg` |
| `GUARDIAO_RUBI` | Ilsa | nenhuma | `art_veu_espelhado.jpg` |
| `MURALHA_ALQUIMICA` | Ilsa | nenhuma | `art_veu_espelhado.jpg` |
| `PACTO_ANTIGO` | Ilsa | nenhuma | `art_elo_inspiracao.jpg` |
| `TROCA_EQUIVALENTE` | Ilsa | nenhuma | `art_elo_inspiracao.jpg` |

## Casos levados ao autor (resolvidos em 25/11/2026)

1. **As 15 cartas não têm arte no Flow.** As imagens que o autor gerou para elas não estão nessas coleções nem no projeto. Se estão em outro projeto, conta ou pasta, é preciso indicar onde; se ainda não foram geradas, a P28 segue aberta.
2. **`eeb930e7` ("Man executing sword parry") serve à Guarda Larga?** Rhen fiel, golpe nascendo da espada, sem texto. O gesto é um aparo que absorve e devolve energia; a Guarda Larga do prompt v4 pede bloquear com o lado chato da lâmina, como escudo, e girar para o contra-ataque. Não foi integrada sem aprovação.
3. **`2f91a4f9` e `9229db3f`** (poder pelas mãos, espada embainhada) ficam recusadas pela decisão D da espada.

---

# Arte por nível (E1)

26/11/2026 · contrato [`alpha-e1-arte-por-nivel-beta3.md`](../../docs/prompts-0.7.0/alpha-e1-arte-por-nivel-beta3.md), passos 1 a 3. Folha de contato: [`MAPA-niveis.png`](MAPA-niveis.png). Dados: [`manifesto-e1.json`](manifesto-e1.json) (arquivo, origem, caixa de recorte, qualidade, bytes e SHA-256 de cada arte).

**Aprovação:** em `02/12/2026`, o autor aprovou definitivamente as **13 cartas E1** (`26` arquivos de nível em `SolvarraCardTierArt`) já integradas em [`MAPA-niveis.png`](MAPA-niveis.png). Na mesma data, `Golpe de Forja` passou a usar a arte base definitiva `art_golpe_de_forja.jpg` (sem variantes de nível até que Prata e Ouro sejam geradas após o reset da cota IA). A tabela abaixo preserva o registro histórico de 26/11/2026 (`14` cartas na época, antes da retirada de `Golpe de Forja`). Trocar um nível é só apagar o arquivo dele (o nível volta a mostrar a arte base) ou reprocessar outro original com `originais/niveis-e1/recorte-e1.py`.

## Regra dos arquivos

- `art_<id>.jpg` é a **arte de hoje** (aprovada na D3). Não mudou: os 38 `art_*.jpg` que já existiam ficaram byte a byte iguais (SHA-256 conferido antes e depois). É a arte da Coleção e o recuo de qualquer nível sem arquivo próprio.
- Cada nível pode ter arquivo próprio: `art_<id>_bronze.jpg`, `art_<id>_prata.jpg`, `art_<id>_ouro.jpg`. O nível em que a arte de hoje se encaixa **não** tem arquivo: recua para `art_<id>.jpg`.
- Escada: Bronze < Prata < Ouro, do gesto mais contido ao mais espetacular (mais energia, alvo maior, câmera mais próxima).

## Tabela (14 cartas, 28 arquivos novos)

"#n" é a variante da D3 (`originais/geradas-d3/variantes-1k/<id>__n.jpg`); o código de 8 letras é o ID no Flow (o da URL `/edit/<id>`). **hoje** = arte de hoje, sem arquivo de nível.

| Carta | Bronze | Prata | Ouro | Motivo da ordem |
|---|---|---|---|---|
| Golpe de Forja | `_bronze` · #1 `7f58beba` · recorte que tira a faixa preta | **hoje** · #0 `285d38fa` | `_ouro` · #2 `93d0e346` · recorte | o escudo racha → rastro longo e leque de faíscas → o escudo estilhaça em cacos, câmera mais perto (no Ouro a carta remove a Guarda) |
| Muralha Rubra | `_bronze` · #0 `982bb19e` · recorte | `_prata` · #2 `bd1b36c8` · recorte | **hoje** · #1 `44cfa418` | muralha fina e um golpe → torre de brasas fechada com dois inimigos → muralha em arrasto de pincel com três inimigos armados |
| Clamor da Forja | `_bronze` · #0 `5722a033` · recorte | `_prata` · #1 `b5763c3b` · recorte | **hoje** · #2 `7fde6667` | faísca na bigorna e fio fino → anel na bigorna e chama na palma do aliado → anel maior, câmera mais perto |
| Agulha de Cristal | `_bronze` · #0 `5a16e8d3` · recorte | **hoje** · #1 `413b9ab8` | `_ouro` · #2 `e427fe71` · recorte | estrela pequena de gelo → estrela maior com rachaduras → salto com a mão em escorço e estrela enorme (Congelar e Estilhaçar) |
| Elo de Ressonância | `_bronze` · #0 `fc7bb0f7` · recorte | **hoje** · #1 `67eb0877` | `_ouro` · #2 `373a1cd0` · recorte | arcos curtos → anéis em laço até a mão → cadeia de anéis com brasas, câmera mais perto |
| Corte do Ogro | `_bronze` · #2 `b27cb3f9` · recorte | `_prata` · #0 `8e10a68e` · recorte | **hoje** · #1 `5b20b2e5` | Rhen parado com rastro fino → base aberta, anel de rastro e espada indo à bainha → arco grosso de fogo |
| Lâmina de Ferro Negro | `_bronze` · #1 `fc497e6f` · recorte | `_prata` · #2 `3fed76f8` · recorte | **hoje** · #0 `e3b6ba5f` | só faíscas no aparo → anel de choque branco → anel de faíscas douradas e lâmina em primeiro plano |
| Cruz do Amanhecer | `_bronze` · #1 `b7556a6e` · recorte | **hoje** · #0 `dc96f4bd` | `_ouro` · **regerada** `923c8229` (tier Ouro) | meio X e a lâmina do aliado chegando → o X se desenha → o X completo estoura no inimigo |
| Dragão do Crepúsculo | **hoje** · #1 `e920b7eb` | `_prata` · #0 `c7291f91` · recorte | `_ouro` · #2 `7cd5b844` · recorte | o dragão cresce: inteiro no quadro → maior que o quadro → em cima da câmera, com explosão quente |
| Guardião Rubi | `_bronze` · #2 `c156ffab` · recorte | **hoje** · #1 `769dbf7b` | `_ouro` · #0 `cedc1f32` · recorte | reflexo em linha fina → estouro grande no escudo → feixe rubi devolvido até estourar no inimigo (a reflexão cresce: 3 / 5 / 7) |
| Pacto Antigo | `_bronze` · #0 `30d02413` · recorte | **hoje** · #2 `31340dcb` | `_ouro` · #1 `9dd87f18` · recorte | pássaro pequeno e rastro fino → brilho no peito e laço → pássaro maior, rastro grosso, céu estrelado e anel no pulso do aliado |
| Transmutação de Batalha | **hoje** · #0 `e636683e` | `_prata` · **regerada** `df7e9bb9` (tier Prata) | `_ouro` · **regerada** `bdc2aef3` (tier Ouro) | três lanças → lanças mais altas, chão rachando e escudos partindo → círculo em brasa e inimigos arremessados |
| Muralha Alquímica | `_bronze` · #0 `de0936f2` · recorte | **hoje** · #1 `f744d757` | `_ouro` · #2 `152cae8a` · recorte | um golpe na muralha → dois ou três golpes → muralha maior segurando quatro golpes |
| Troca Equivalente | **hoje** · #2 `5f66cef8` | `_prata` · #0 `d185a534` · recorte | `_ouro` · #1 `1b3151e5` · recorte | anel entre as palmas → fluxo em laço até a palma → espiral grande, câmera mais perto |

Arquivos em `android/app/src/main/res/drawable-nodpi/`, com o nome `art_<id><sufixo>.jpg` (`<id>` igual ao do arquivo base).

## Como foi feito

1. **Fonte em 2K.** As 25 variantes recusadas da D3 que entraram em algum nível só existiam em 1K. O 2K ("Aprimorada", `1792×2400`) de cada uma foi baixado do Flow, do mesmo projeto, para `originais/niveis-e1/variantes-2k/<id>__<n>_<ID>_2K.jpg`. Cada download foi conferido contra a variante 1K por diferença de imagem (≤ 3,4 contra ≥ 25 da segunda mais parecida).
2. **Recorte.** Receita da D3: largura toda, faixa 7:9 centrada (`y=48`), redução para `840×1080` (LANCZOS, sem ampliar), JPEG q≈88 sem metadados. A receita reproduz o `art_golpe_de_forja.jpg` da D3 byte a byte. Só o Bronze do Golpe de Forja usa outra caixa (`x=40, y=348, 1596×2052`), para tirar a faixa preta do topo. Trabalhos em `originais/niveis-e1/trabalhos-e1.json`.
3. **Regeração no Flow** (só onde o recorte não resolvia): 3 gerações, 9 imagens, Nano Banana 2.1, 3:4, ×3, com as 3 folhas de modelo do herói anexadas (frente, três-quartos e rosto), como na D3. Prompt = o da D3 + uma linha de nível, em `prompts-e1/`. Uma quarta tentativa falhou sem cobrança ("atividade incomum") e foi repetida. Originais 2K em `originais/niveis-e1/regeradas/`, com o nome que o Flow dá.

| Geração | Por que regerar | Variantes (ID no Flow · mídia) | Escolha |
|---|---|---|---|
| Transmutação · tier Prata | a #1 `db990222` deixa o casaco virar capa | `df7e9bb9` · `97e27a12` / `2412576e` · `3920aa15` / `fad832e6` · `e01f3048` | **`df7e9bb9`**: círculo só de anéis e linhas, lanças mais altas e chão rachando. `2412576e` tem triângulo e bolinhas no círculo; `fad832e6` é mais fraca que a arte de hoje |
| Transmutação · tier Ouro | a #2 `762d6b84` tem estrela no círculo | `29f6931f` · `ee3d9114` / `bdc2aef3` · `4c362362` / `92d592fb` · `d65a2b31` | **`bdc2aef3`**: inimigos arremessados, céu quente e câmera mais perto; círculo sem símbolo |
| Cruz do Amanhecer · tier Ouro | na #2 `0dd881f8` a espada do Rhen sai do quadro | `c72250a3` · `df78db08` / `7fbe3a38` · `247106f7` / `923c8229` · `01c5107d` | **`923c8229`**: espada inteira, X completo, braçal de aço no braço esquerdo. `c72250a3` tem três braços; `7fbe3a38` corta a ponta da espada |

## O que ficou de fora

- **Guarda Larga:** sem níveis. Só existe 1 imagem (`eeb930e7`, aprovada pelo autor na D3); os três níveis mostram a arte base.
- **Lança de Cristal:** sem níveis. A variante `c5178a28` tem desenho bom, mas põe a heroína à direita e o golpe para a esquerda, contra a regra de direção de `docs/arte-cartas-anime.md` §3; espelhar trocaria a trança de ombro. Ficou pronta, fora do jogo, em `originais/niveis-e1/candidatas/art_lanca_cristal_bronze.jpg` (seria o Bronze, com a arte de hoje na Prata e no Ouro). Para usar, basta copiar para `drawable-nodpi`.
- **Onda do Sol Nascente:** as 2 tentativas antigas seguem recusadas (decisão D da espada).
- **Variantes da D3 não usadas:** Cruz #2 `0dd881f8` (espada cortada), Transmutação #1 `db990222` (sem casaco) e #2 `762d6b84` (estrela no círculo).
- **As 6 imagens regeradas não escolhidas** ficam em `originais/niveis-e1/regeradas/` e no projeto do Flow.
- Demais cartas (as 8 técnicas da Etapa 1, o kit `5.0-J.2`, Pontes e Voltéria) não têm variantes: continuam com uma arte só.

## Tamanho

28 arquivos, `5.287.820` bytes (5,04 MiB), todos `840×1080`, entre 151.753 e 234.478 bytes. Quatro saíram com q=89 ou 90 para ficar acima de 150 KB (Agulha Bronze, Elo Bronze, Pacto Bronze e a candidata da Lança). O tamanho do `.aab` não foi medido aqui (é do passo de verificação); a soma fica abaixo do limite de 8 MB.

## Dúvidas para um segundo olhar na folha

- **Muralha Rubra · Prata:** a lâmina em chamas passa na frente de parte do rosto do Rhen.
- **Agulha de Cristal · Ouro:** no salto aparece a calça por baixo do casaco, e a estrela de gelo encosta na borda direita.
- **Elo de Ressonância · Bronze:** o aliado usa luva escura sem dedos e braçal de aço (nas outras duas artes a mão está nua).
- **Dragão do Crepúsculo · Prata e Ouro:** as asas saem do quadro. Foi mantido como parte da escada (o dragão cresce); a D3 tinha anotado isso como defeito.
- **Troca Equivalente:** na Prata o cinto tem fivela; no Ouro há mechas soltas no rosto e a calça aparece.
- **Guardião Rubi · Ouro** e **Corte do Ogro · Bronze:** a ordem é discutível (o Ouro do Guardião é um plano mais aberto; o Bronze do Corte tem a câmera mais perto que a Prata).
- As variantes regeradas da Transmutação mostram o casaco jogado para trás e a calça, como a arte de hoje da carta.
