# Casos-limite de Voltéria (B9.11)

Gerado em 2026-11-05 por `SidegradeLimitCasesHarness` (`SIDEGRADE_LIMIT=1`). Ruleset `5.0-J.2`. **Simulação, não partida com pessoas.** O teórico sai da função de dano do motor (`GameEngine.previewCardHitAgainstEnemy`, a mesma da resolução) num estado montado no teste; nenhuma conta de dano foi escrita no harness (regra de ouro 3).

## 1 Números do catálogo (só para leitura)

- Canhão de Forja Ouro: `baseDamage` = 32, `removesGuardBeforeHit` = true.
- Fornalha Azul Ouro: `selfNextAttackBonusFixed` = 8. Fio Condutor Ouro: `rhenNextAttackBonusFixed` = 14.
- Tetos: `fixedBonusCap` = 15, `offensivePctCap` = 100%.
- Estilhaçar: `shatterBonusPct` = 50% (com a bênção `estilhacar_forte`: 60%).
- Brasa Crescente de Rhen: `rhenBrasaPctPerSpark` = 5% por Centelha ganha na luta, até `rhenBrasaMaxPct` = 30%.
- Sobrecarga (`rede_padrao`): +25% no primeiro Ataque de cada herói no turno de Sobrecarga.
- Bênçãos de dano: `dano_rhen` +25% (Brasa Rancorosa, armada quando Rhen perde Vida); `dano_dupla` +20% (Martelo e Bigorna, segundo herói no mesmo alvo no turno); `estilhacar_forte` (Estilhaçar 60%); `dupla_gelo_e_brasa` +10% (Ataque de Rhen num alvo que Ilsa congelou).

**O que é a "Brasa 30%" da §7.1.** Não é uma bênção (não há `JourneyPerkId` com esse nome): é a **Brasa Crescente** de Rhen, a passiva do herói, no máximo (`rhenBrasaMaxPct` = 30%, 6 Centelhas ganhas na luta). Ela entra na mesma soma de % ofensivos (`DamageAndEffectsRules.addAttackerCardSources`). O teórico abaixo a usa.

## 2 (a) Pico teórico de uma ação do Canhão de Forja Ouro (Aurora Perpétua, ato 5, 20 de Guarda)

Escada: cada linha soma um modificador à anterior. Colunas = o que o motor devolveu (`ComputedHit`).

| modificadores | fixo aplicado | % aplicado | bruto | recebido | na Guarda | composição (motor) |
|---|---|---|---|---|---|---|
| nenhum | 0 | 0% | **32** | 32 | 0 | Base 32 |
| Fornalha Ouro | 8 | 0% | **40** | 40 | 0 | Base 32; Fornalha +8 |
| Fornalha Ouro + Fio Ouro | 15 | 0% | **47** | 47 | 0 | Base 32; Elo +14; Fornalha +8 |
| Fornalha Ouro + Fio Ouro + Estilhaçar | 15 | 50% | **70** | 70 | 0 | Base 32; Elo +14; Fornalha +8; Estilhaçar +50% |
| Fornalha Ouro + Fio Ouro + Estilhaçar + Brasa Crescente no máximo | 15 | 80% | **84** | 84 | 0 | Base 32; Elo +14; Fornalha +8; Brasa +30%; Estilhaçar +50% |
| Fornalha Ouro + Fio Ouro + Estilhaçar + Brasa Crescente no máximo + Sobrecarga | 15 | 100% | **94** | 94 | 0 | Base 32; Elo +14; Fornalha +8; Brasa +30%; Estilhaçar +50%; Sobrecarga +25% |
| Fornalha Ouro + Fio Ouro + Estilhaçar + Brasa Crescente no máximo + Sobrecarga + bênção dano_rhen + bênção dano_dupla + bênção estilhacar_forte + bênção dupla_gelo_e_brasa | 15 | 100% | **94** | 94 | 0 | Base 32; Elo +14; Fornalha +8; Brasa +30%; Estilhaçar +60%; Sobrecarga +25%; Gelo e Brasa +10%; Brasa Rancorosa +25%; Martelo e Bigorna +20% |

**Melhor conjunto de bênçãos** (os 16 subconjuntos de `dano_rhen`, `dano_dupla`, `estilhacar_forte`, `dupla_gelo_e_brasa`, todos pela função do motor, com Fornalha, Fio, Estilhaçar e Sobrecarga):

- Com a Brasa Crescente no máximo: o maior bruto é **94**, igual em 16 de 16 conjuntos (inclusive nenhum): Brasa 30% + Estilhaçar 50% + Sobrecarga 25% já passam do teto de 100%, então nenhuma bênção sobe o pico.
- Sem a Brasa: o maior bruto é **94**; o menor conjunto que o alcança é `dano_rhen`. Por subconjunto: {—} 82; {dano_rhen} 94; {dano_dupla} 91; {dano_rhen,dano_dupla} 94; {estilhacar_forte} 86; {dano_rhen,estilhacar_forte} 94; {dano_dupla,estilhacar_forte} 94; {dano_rhen,dano_dupla,estilhacar_forte} 94; {dupla_gelo_e_brasa} 86; {dano_rhen,dupla_gelo_e_brasa} 94; {dano_dupla,dupla_gelo_e_brasa} 94; {dano_rhen,dano_dupla,dupla_gelo_e_brasa} 94; {estilhacar_forte,dupla_gelo_e_brasa} 91; {dano_rhen,estilhacar_forte,dupla_gelo_e_brasa} 94; {dano_dupla,estilhacar_forte,dupla_gelo_e_brasa} 94; {dano_rhen,dano_dupla,estilhacar_forte,dupla_gelo_e_brasa} 94.
- As 4 bênçãos cabem na mesma jornada (uma por nível antes do ato 5, sorteadas de 3 em 3 entre as que faltam). A `dupla_gelo_e_brasa` contra a Aurora depende de Ilsa congelar o chefe; aqui o estado a arma só para o teto teórico.

O documento (§7.1) diz "hoje teórico em `(32+15) × 2 = 94`". Pela função do motor, com o catálogo vigente: **94** de bruto (recebido 94; a Guarda sai antes do golpe).

## 3 Observado em jornadas de Voltéria (deck do combo)

Braço próprio, fora dos pares: Rhen com Canhão de Forja, Fornalha Azul e Investida Rubra; Ilsa com Prisão de Cristal, Fio Condutor e Sentença em Contagem; Ponte = Alvorada Dupla. Coleção = a da rodada principal de Voltéria (sem empréstimos: 0). 3000 jornadas por dupla, sem Provas, Crônica vazia, todas as lutas e tentativas; rótulo de seeds `etapa9/limite/<dupla>`. Total 6000 jornadas em 27 s. Violações de invariante: 0.

### (a) Canhão de Forja Ouro

| dupla | turnos | Canhão Ouro jogado | golpes | pico bruto | pico recebido | pico aplicado (Vida + Guarda) | golpes no teórico (94) | acima do teórico |
|---|---|---|---|---|---|---|---|---|
| nov+nov | 85968 | 5483 | 5483 | 92 | 92 | 92 | 0 | 0 |
| bot+bot | 44076 | 10121 | 10121 | 94 | 94 | 94 | 204 | 0 |

- Distribuição do bruto, nov+nov (dano: golpes): 32: 403, 33: 411, 35: 391, 36: 496, 37: 6, 38: 589, 39: 6, 40: 479, 41: 477, 42: 5, 43: 281, 44: 431, 45: 5, 46: 288, 48: 186, 49: 201, 50: 12, 51: 67, 52: 156, 54: 102, 55: 5, 56: 103, 57: 74, 58: 6, 59: 43, 60: 56, 61: 1, 62: 34, 63: 2, 64: 137, 65: 3, 66: 3, 68: 4, 69: 1, 70: 1, 71: 1, 72: 2, 74: 3, 75: 2, 76: 2, 79: 1, 80: 4, 83: 1, 92: 2.
- Distribuição do bruto, bot+bot (dano: golpes): 33: 448, 35: 478, 36: 398, 37: 7, 38: 415, 39: 8, 40: 307, 41: 194, 43: 36, 44: 139, 45: 3, 46: 287, 47: 1, 48: 381, 49: 268, 50: 212, 51: 159, 52: 567, 53: 1, 54: 523, 55: 169, 56: 430, 57: 438, 58: 25, 59: 181, 60: 201, 61: 16, 62: 124, 63: 57, 64: 819, 65: 91, 66: 38, 67: 15, 68: 183, 69: 60, 70: 107, 71: 82, 72: 183, 73: 90, 74: 84, 75: 116, 76: 79, 77: 149, 78: 83, 79: 210, 80: 211, 81: 41, 82: 98, 83: 49, 84: 233, 85: 31, 86: 33, 87: 22, 88: 137, 89: 73, 91: 43, 92: 84, 94: 204.

### (b) Estilhaçar + Canhão Ouro no mesmo alvo, por fonte do Estilhaçar

O observador acompanha o Estilhaçar pendente de cada inimigo de um turno para o outro (o da Sentença nasce no fim do turno e vale no seguinte) e o confere com o estado do motor no início de cada turno (divergências: nov+nov 0, bot+bot 0; esperado 0). Consumo: todo golpe de carta de Ataque no alvo (a regra do motor).

| dupla | fonte | Estilhaçar aplicados | Canhão Ouro com ele | no mesmo turno | turno seguinte ou depois | pico bruto | recebido | aplicado | distribuição do bruto |
|---|---|---|---|---|---|---|---|---|---|
| nov+nov | Alvorada Dupla Ouro | 10418 | 337 | 270 | 67 | 92 | 92 | 92 | 48: 8, 49: 10, 51: 17, 52: 41, 54: 35, 55: 1, 56: 47, 57: 25, 59: 21, 60: 33, 62: 17, 64: 74, 66: 1, 68: 1, 74: 1, 75: 1, 76: 1, 80: 2, 92: 1 |
| nov+nov | Prisão de Cristal Ouro | 6012 | 168 | 120 | 48 | 92 | 92 | 80 | 48: 4, 49: 3, 51: 9, 52: 16, 54: 15, 55: 1, 56: 17, 57: 11, 59: 15, 60: 14, 61: 1, 62: 11, 64: 42, 68: 1, 70: 1, 74: 1, 76: 1, 79: 1, 80: 2, 83: 1, 92: 1 |
| nov+nov | golpe adiado: Sentença em Contagem (Ouro) | 315 | 16 | 0 | 16 | 64 | 64 | 64 | 49: 1, 51: 1, 54: 1, 56: 1, 57: 2, 59: 3, 60: 2, 62: 2, 64: 3 |
| nov+nov | golpe adiado: Sentença em Contagem (Prata) | 887 | 43 | 0 | 43 | 64 | 64 | 64 | 48: 1, 51: 1, 52: 9, 54: 5, 56: 3, 57: 3, 59: 4, 60: 3, 64: 14 |
| bot+bot | Alvorada Dupla Ouro | 16050 | 2535 | 2173 | 362 | 94 | 94 | 94 | 49: 73, 51: 36, 52: 140, 54: 255, 56: 212, 57: 146, 58: 2, 59: 65, 60: 100, 61: 4, 62: 45, 63: 4, 64: 174, 65: 23, 66: 14, 67: 8, 68: 116, 69: 30, 70: 49, 71: 45, 72: 68, 73: 38, 74: 47, 75: 48, 76: 51, 77: 67, 78: 47, 79: 107, 80: 84, 81: 17, 82: 48, 83: 26, 84: 93, 85: 15, 86: 19, 87: 9, 88: 34, 89: 49, 91: 24, 92: 26, 94: 77 |
| bot+bot | Prisão de Cristal Ouro | 8993 | 1186 | 864 | 322 | 94 | 94 | 94 | 49: 18, 51: 29, 52: 59, 54: 101, 56: 102, 57: 89, 59: 44, 60: 46, 61: 2, 62: 29, 63: 3, 64: 229, 65: 2, 66: 5, 67: 3, 68: 23, 69: 4, 70: 23, 71: 6, 72: 58, 73: 22, 74: 19, 75: 18, 76: 20, 77: 20, 78: 13, 79: 25, 80: 55, 81: 10, 82: 18, 83: 6, 84: 21, 85: 7, 86: 5, 87: 5, 88: 14, 89: 6, 91: 6, 92: 4, 94: 17 |
| bot+bot | golpe adiado: Sentença em Contagem (Ouro) | 6589 | 842 | 0 | 842 | 94 | 94 | 94 | 51: 17, 52: 29, 54: 29, 56: 34, 57: 26, 59: 25, 60: 16, 61: 1, 62: 17, 63: 1, 64: 202, 67: 1, 68: 2, 69: 3, 70: 2, 71: 6, 72: 17, 73: 8, 74: 9, 75: 17, 76: 5, 77: 27, 78: 12, 79: 36, 80: 31, 81: 5, 82: 19, 83: 11, 84: 58, 85: 5, 86: 5, 87: 5, 88: 49, 89: 8, 91: 5, 92: 34, 94: 65 |
| bot+bot | golpe adiado: Sentença em Contagem (Prata) | 9105 | 951 | 0 | 951 | 94 | 94 | 94 | 49: 1, 51: 39, 52: 76, 54: 46, 56: 44, 57: 30, 59: 14, 60: 20, 62: 21, 63: 1, 64: 211, 67: 3, 68: 2, 69: 13, 70: 6, 71: 13, 72: 16, 73: 17, 74: 8, 75: 30, 76: 3, 77: 30, 78: 11, 79: 37, 80: 40, 81: 9, 82: 11, 83: 6, 84: 59, 85: 4, 86: 4, 87: 3, 88: 40, 89: 10, 91: 8, 92: 20, 94: 45 |

Os casos da cura (OP-5), do transbordo (OP-2) e do Enfraquecer (OP-6) não se aplicam: são de Teo e Maia (F nesta versão).
