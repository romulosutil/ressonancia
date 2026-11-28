# D1 — veredictos das duas eras pelas opções D1-A…D1-E

Gerado em 2026-11-05 por `SidegradeD1Harness` (`SIDEGRADE_D1=1`) a partir das linhas de célula já gravadas pelo harness (nenhuma luta nova): presente = `entregas/evidencias-0.6.0/etapa-9-medicao/presente-bridge7/sidegrade-paridade.csv`; volteria = `entregas/evidencias-0.6.0/etapa-9-medicao/sidegrade-volteria-paridade.csv`. Presente com o `bridge-7`, Voltéria com o `bridge-8` (PB-6 A). Veredito oficial = D1-A; as outras são só para o autor (a loja não muda).

- **D1-A**: vigente: estimativa pontual, bilateral, em todas as células de nov+nov e bot+bot.
- **D1-B**: mesmos limites, decididos pelo IC95 pareado inteiro além do limite (nos três critérios).
- **D1-C**: (2) só em bot+bot; nov+nov responde só ao (3); (1) igual.
- **D1-C/PS-2 C**: D1-C com nov+bot (as duas orientações) no lugar de nov+nov: (1) em bot+bot e nas duas de nov+bot; (2) só em bot+bot; (3) no chefe de cada orientação de nov+bot.
- **D1-D**: só reprova no (2) a carta melhor além da tolerância; pior além dela vira o aviso "troca desfavorável"; (1) e (3) iguais.
- **D1-E**: (2) na média simples dos Δ das 4 células de cada dupla (turnos e derrota); (1) e (3) iguais.

Marcas (só relatório, pela D1-A, B9.9): "pouco uso" = média dos 4 perfis de (jogadas de C no ALT ÷ jogadas de A no BASE) < 0.5 numa dupla do veredito; "condicionado ao bot" = as células que decidem (fora do limite, ou dentro por ≤ 0.1 t / ≤ 1 pp) são todas de bot+bot e a carta é tocada por sentenca_em_contagem (P18), ignicao_compartilhada (P16), fio_condutor (P16), alvorada_dupla (P19); "frágil" = numa célula que decide, o IC95 cruza o limite.

## Presente (regressão do Passo 1, bridge-7)

| carta | D1-A | D1-B | D1-C | D1-C/PS-2 C | D1-D | D1-E | marcas (D1-A) |
|---|---|---|---|---|---|---|---|
| Corte Solar | PASSA | PASSA | PASSA | — | PASSA | PASSA | frágil (IC cruza): chefe/nov+nov |
| Lâmina Ascendente | FALHA | FALHA | FALHA | — | FALHA (troca desfavorável) | FALHA | frágil (IC cruza): chefe/nov+nov |
| Brado Rubro | FALHA | PASSA | PASSA | — | PASSA (troca desfavorável) | PASSA | frágil (IC cruza): chefe/nov+nov |
| Lança de Cristal | FALHA | FALHA | FALHA | — | FALHA (troca desfavorável) | FALHA | — |
| Nevasca Fina | FALHA | FALHA | FALHA | — | FALHA (troca desfavorável) | FALHA | — |
| Geada Protetora | FALHA | PASSA | FALHA | — | FALHA (troca desfavorável) | FALHA | frágil (IC cruza): chefe/nov+nov |
| Bigorna Firme | PASSA | PASSA | PASSA | — | PASSA | PASSA | — |
| Runa da Fissura | FALHA | FALHA | FALHA | — | FALHA (troca desfavorável) | FALHA | — |
| Ponte de Geada | FALHA | FALHA | FALHA | — | FALHA (troca desfavorável) | PASSA | — |

Por que falha (cada opção):

- Lâmina Ascendente, D1-A: (2) fora em chefe/nov+nov; (3) Δ derrota chefe nov+nov 13.5 pp
- Lâmina Ascendente, D1-B: (2) IC inteiro fora em chefe/nov+nov; (3) IC inteiro do chefe nov+nov além de 5 pp [11.2; 15.8]
- Lâmina Ascendente, D1-C: (3) Δ derrota chefe nov+nov 13.5 pp
- Lâmina Ascendente, D1-D: (3) Δ derrota chefe nov+nov 13.5 pp; troca desfavorável: pior além da tolerância em chefe/nov+nov
- Lâmina Ascendente, D1-E: (2) média fora em nov+nov (média Δt 0.23, Δd 3.4 pp); (3) Δ derrota chefe nov+nov 13.5 pp
- Brado Rubro, D1-A: (2) fora em chefe/nov+nov
- Brado Rubro, D1-D: —; troca desfavorável: pior além da tolerância em chefe/nov+nov
- Lança de Cristal, D1-A: (2) fora em chefe/nov+nov; (3) Δ derrota chefe nov+nov 27.2 pp
- Lança de Cristal, D1-B: (2) IC inteiro fora em chefe/nov+nov; (3) IC inteiro do chefe nov+nov além de 5 pp [24.4; 30.1]
- Lança de Cristal, D1-C: (3) Δ derrota chefe nov+nov 27.2 pp
- Lança de Cristal, D1-D: (3) Δ derrota chefe nov+nov 27.2 pp; troca desfavorável: pior além da tolerância em chefe/nov+nov
- Lança de Cristal, D1-E: (2) média fora em nov+nov (média Δt 0.02, Δd 6.9 pp); (3) Δ derrota chefe nov+nov 27.2 pp
- Nevasca Fina, D1-A: (2) fora em chefe/nov+nov; (3) Δ derrota chefe nov+nov 14.1 pp
- Nevasca Fina, D1-B: (2) IC inteiro fora em chefe/nov+nov; (3) IC inteiro do chefe nov+nov além de 5 pp [11.8; 16.5]
- Nevasca Fina, D1-C: (3) Δ derrota chefe nov+nov 14.1 pp
- Nevasca Fina, D1-D: (3) Δ derrota chefe nov+nov 14.1 pp; troca desfavorável: pior além da tolerância em chefe/nov+nov
- Nevasca Fina, D1-E: (2) média fora em nov+nov (média Δt -0.07, Δd 3.5 pp); (3) Δ derrota chefe nov+nov 14.1 pp
- Geada Protetora, D1-A: (2) fora em chefe/nov+nov; (3) Δ derrota chefe nov+nov 5.1 pp
- Geada Protetora, D1-C: (3) Δ derrota chefe nov+nov 5.1 pp
- Geada Protetora, D1-D: (3) Δ derrota chefe nov+nov 5.1 pp; troca desfavorável: pior além da tolerância em chefe/nov+nov
- Geada Protetora, D1-E: (3) Δ derrota chefe nov+nov 5.1 pp
- Runa da Fissura, D1-A: (2) fora em chefe/nov+nov; (3) Δ derrota chefe nov+nov 9.8 pp
- Runa da Fissura, D1-B: (2) IC inteiro fora em chefe/nov+nov; (3) IC inteiro do chefe nov+nov além de 5 pp [7.5; 12.1]
- Runa da Fissura, D1-C: (3) Δ derrota chefe nov+nov 9.8 pp
- Runa da Fissura, D1-D: (3) Δ derrota chefe nov+nov 9.8 pp; troca desfavorável: pior além da tolerância em chefe/nov+nov
- Runa da Fissura, D1-E: (3) Δ derrota chefe nov+nov 9.8 pp
- Ponte de Geada, D1-A: (2) fora em chefe/nov+nov, chefe/bot+bot
- Ponte de Geada, D1-B: (2) IC inteiro fora em chefe/nov+nov, chefe/bot+bot
- Ponte de Geada, D1-C: (2) fora em chefe/bot+bot
- Ponte de Geada, D1-D: (2) C melhor além da tolerância em chefe/nov+nov; troca desfavorável: pior além da tolerância em chefe/nov+nov, chefe/bot+bot

Cartas que mudam de veredito em relação à D1-A, e C e r de cada opção:

- **D1-A**: aptas 2 (corte_solar, bigorna_firme); mudam: nenhuma. loja mantida (já vendidas não saem) + as que voltam: 7 cartas, C = 260, r = 90/260 = 0.346; estrita (eras §2.3, só as que passam): 2, C = 60, r = 1.500.
- **D1-B**: aptas 4 (corte_solar, brado_rubro, geada_protetora, bigorna_firme); mudam: brado_rubro → PASSA, geada_protetora → PASSA. loja mantida (já vendidas não saem) + as que voltam: 7 cartas, C = 260, r = 90/260 = 0.346; estrita (eras §2.3, só as que passam): 4, C = 140, r = 0.643.
- **D1-C**: aptas 3 (corte_solar, brado_rubro, bigorna_firme); mudam: brado_rubro → PASSA. loja mantida (já vendidas não saem) + as que voltam: 7 cartas, C = 260, r = 90/260 = 0.346; estrita (eras §2.3, só as que passam): 3, C = 100, r = 0.900.
- **D1-C/PS-2 C**: não medido nesta era (sem nov+bot).
- **D1-D**: aptas 3 (corte_solar, brado_rubro, bigorna_firme); mudam: brado_rubro → PASSA. loja mantida (já vendidas não saem) + as que voltam: 7 cartas, C = 260, r = 90/260 = 0.346; estrita (eras §2.3, só as que passam): 3, C = 100, r = 0.900.
- **D1-E**: aptas 4 (corte_solar, brado_rubro, bigorna_firme, ponte_de_geada); mudam: brado_rubro → PASSA, ponte_de_geada → PASSA. loja mantida (já vendidas não saem) + as que voltam: 8 cartas, C = 300, r = 90/300 = 0.300; estrita (eras §2.3, só as que passam): 4, C = 140, r = 0.643.

Uso (C no ALT ÷ A no BASE, média dos 4 perfis): corte_solar nov+nov 1.00 / bot+bot 1.01; lamina_ascendente nov+nov 0.92 / bot+bot 0.98; brado_rubro nov+nov 0.70 / bot+bot 0.86; lanca_de_cristal nov+nov 1.00 / bot+bot 0.98; nevasca_fina nov+nov 0.92 / bot+bot 0.94; geada_protetora nov+nov 1.50 / bot+bot 2.79; bigorna_firme nov+nov 1.01 / bot+bot 1.00; runa_da_fissura nov+nov 7.49 / bot+bot 1.22; ponte_de_geada nov+nov 0.82 / bot+bot 1.00

## Voltéria (rodada principal, bridge-8)

| carta | D1-A | D1-B | D1-C | D1-C/PS-2 C | D1-D | D1-E | marcas (D1-A) |
|---|---|---|---|---|---|---|---|
| Canhão de Forja | FALHA | FALHA | FALHA | PASSA | FALHA (troca desfavorável) | FALHA | — |
| Núcleo Giratório | FALHA | FALHA | FALHA | PASSA | FALHA (troca desfavorável) | FALHA | — |
| Queda da Bigorna | FALHA | FALHA | PASSA | PASSA | FALHA | PASSA | — |
| Martelo do Colosso | FALHA | FALHA | FALHA | PASSA | FALHA (troca desfavorável) | FALHA | frágil (IC cruza): chefe/nov+nov |
| Fornalha Azul | PASSA | PASSA | PASSA | PASSA | PASSA | PASSA | pouco uso (bot+bot 0.34) |
| Último Compasso | PASSA | PASSA | PASSA | PASSA | PASSA | PASSA | — |
| Gaiola de Prismas | FALHA | FALHA | FALHA | PASSA | FALHA (troca desfavorável) | FALHA | — |
| Fio Condutor | PASSA | PASSA | PASSA | PASSA | PASSA | PASSA | — |
| Ignição Compartilhada | PASSA | PASSA | PASSA | PASSA | PASSA | PASSA | — |
| Colmeia de Luz | FALHA | FALHA | FALHA | PASSA | FALHA | FALHA | frágil (IC cruza): chefe/nov+nov |
| Espelho Reverso | FALHA | FALHA | FALHA | PASSA | FALHA (troca desfavorável) | FALHA | — |
| Alvorada Dupla | FALHA | FALHA | FALHA | PASSA | FALHA | FALHA | frágil (IC cruza): chefe/nov+nov |
| Sentença em Contagem | FALHA | FALHA | FALHA | FALHA | FALHA (troca desfavorável) | FALHA | pouco uso (nov+nov 0.04) |

Por que falha (cada opção):

- Canhão de Forja, D1-A: (2) fora em chefe/nov+nov; (3) Δ derrota chefe nov+nov 12.1 pp
- Canhão de Forja, D1-B: (2) IC inteiro fora em chefe/nov+nov; (3) IC inteiro do chefe nov+nov além de 5 pp [10.2; 14.1]
- Canhão de Forja, D1-C: (3) Δ derrota chefe nov+nov 12.1 pp
- Canhão de Forja, D1-D: (3) Δ derrota chefe nov+nov 12.1 pp; troca desfavorável: pior além da tolerância em chefe/nov+nov
- Canhão de Forja, D1-E: (2) média fora em nov+nov (média Δt 0.32, Δd 3.3 pp); (3) Δ derrota chefe nov+nov 12.1 pp
- Núcleo Giratório, D1-A: (2) fora em chefe/nov+nov; (3) Δ derrota chefe nov+nov 15.2 pp
- Núcleo Giratório, D1-B: (2) IC inteiro fora em chefe/nov+nov; (3) IC inteiro do chefe nov+nov além de 5 pp [13.3; 17.1]
- Núcleo Giratório, D1-C: (3) Δ derrota chefe nov+nov 15.2 pp
- Núcleo Giratório, D1-D: (3) Δ derrota chefe nov+nov 15.2 pp; troca desfavorável: pior além da tolerância em chefe/nov+nov
- Núcleo Giratório, D1-E: (2) média fora em nov+nov (média Δt 0.30, Δd 4.0 pp); (3) Δ derrota chefe nov+nov 15.2 pp
- Queda da Bigorna, D1-A: (2) fora em chefe/nov+nov
- Queda da Bigorna, D1-B: (2) IC inteiro fora em chefe/nov+nov
- Queda da Bigorna, D1-D: (2) C melhor além da tolerância em chefe/nov+nov
- Martelo do Colosso, D1-A: (2) fora em chefe/nov+nov; (3) Δ derrota chefe nov+nov 5.1 pp
- Martelo do Colosso, D1-B: (2) IC inteiro fora em chefe/nov+nov
- Martelo do Colosso, D1-C: (3) Δ derrota chefe nov+nov 5.1 pp
- Martelo do Colosso, D1-D: (3) Δ derrota chefe nov+nov 5.1 pp; troca desfavorável: pior além da tolerância em chefe/nov+nov
- Martelo do Colosso, D1-E: (3) Δ derrota chefe nov+nov 5.1 pp
- Gaiola de Prismas, D1-A: (2) fora em chefe/nov+nov; (3) Δ derrota chefe nov+nov -19.5 pp
- Gaiola de Prismas, D1-B: (2) IC inteiro fora em chefe/nov+nov; (3) IC inteiro do chefe nov+nov além de 5 pp [-21.1; -17.9]
- Gaiola de Prismas, D1-C: (3) Δ derrota chefe nov+nov -19.5 pp
- Gaiola de Prismas, D1-D: (2) C melhor além da tolerância em chefe/nov+nov; (3) Δ derrota chefe nov+nov -19.5 pp; troca desfavorável: pior além da tolerância em chefe/nov+nov
- Gaiola de Prismas, D1-E: (2) média fora em nov+nov (média Δt 0.37, Δd -4.9 pp); (3) Δ derrota chefe nov+nov -19.5 pp
- Colmeia de Luz, D1-A: (2) fora em chefe/nov+nov; (3) Δ derrota chefe nov+nov -5.5 pp
- Colmeia de Luz, D1-B: (2) IC inteiro fora em chefe/nov+nov
- Colmeia de Luz, D1-C: (3) Δ derrota chefe nov+nov -5.5 pp
- Colmeia de Luz, D1-D: (2) C melhor além da tolerância em chefe/nov+nov; (3) Δ derrota chefe nov+nov -5.5 pp
- Colmeia de Luz, D1-E: (3) Δ derrota chefe nov+nov -5.5 pp
- Espelho Reverso, D1-A: (2) fora em chefe/nov+nov; (3) Δ derrota chefe nov+nov 8.4 pp
- Espelho Reverso, D1-B: (2) IC inteiro fora em chefe/nov+nov; (3) IC inteiro do chefe nov+nov além de 5 pp [7.1; 9.6]
- Espelho Reverso, D1-C: (3) Δ derrota chefe nov+nov 8.4 pp
- Espelho Reverso, D1-D: (3) Δ derrota chefe nov+nov 8.4 pp; troca desfavorável: pior além da tolerância em chefe/nov+nov
- Espelho Reverso, D1-E: (3) Δ derrota chefe nov+nov 8.4 pp
- Alvorada Dupla, D1-A: (2) fora em chefe/nov+nov; (3) Δ derrota chefe nov+nov -5.6 pp
- Alvorada Dupla, D1-B: (2) IC inteiro fora em chefe/nov+nov
- Alvorada Dupla, D1-C: (3) Δ derrota chefe nov+nov -5.6 pp
- Alvorada Dupla, D1-D: (2) C melhor além da tolerância em chefe/nov+nov; (3) Δ derrota chefe nov+nov -5.6 pp
- Alvorada Dupla, D1-E: (3) Δ derrota chefe nov+nov -5.6 pp
- Sentença em Contagem, D1-A: (2) fora em elite/nov+nov, chefe/nov+nov; (3) Δ derrota chefe nov+nov 40.4 pp
- Sentença em Contagem, D1-B: (2) IC inteiro fora em elite/nov+nov, chefe/nov+nov; (3) IC inteiro do chefe nov+nov além de 5 pp [38.2; 42.6]
- Sentença em Contagem, D1-C: (3) Δ derrota chefe nov+nov 40.4 pp
- Sentença em Contagem, D1-C/PS-2 C: (3) Δ derrota chefe nov(R)+bot(I) 17.5 pp
- Sentença em Contagem, D1-D: (3) Δ derrota chefe nov+nov 40.4 pp; troca desfavorável: pior além da tolerância em elite/nov+nov, chefe/nov+nov
- Sentença em Contagem, D1-E: (2) média fora em nov+nov (média Δt 0.38, Δd 11.6 pp); (3) Δ derrota chefe nov+nov 40.4 pp

Cartas que mudam de veredito em relação à D1-A, e C e r de cada opção:

- **D1-A**: aptas 4 (fornalha_azul, ultimo_compasso, fio_condutor, ignicao_compartilhada); mudam: nenhuma. 4 aptas: C = 160, r = 155/160 = 0.969; com a 1ª compra a 20: C = 140, r = 1.107.
- **D1-B**: aptas 4 (fornalha_azul, ultimo_compasso, fio_condutor, ignicao_compartilhada); mudam: nenhuma. 4 aptas: C = 160, r = 155/160 = 0.969; com a 1ª compra a 20: C = 140, r = 1.107.
- **D1-C**: aptas 5 (queda_da_bigorna, fornalha_azul, ultimo_compasso, fio_condutor, ignicao_compartilhada); mudam: queda_da_bigorna → PASSA. 5 aptas: C = 200, r = 155/200 = 0.775; com a 1ª compra a 20: C = 180, r = 0.861.
- **D1-C/PS-2 C**: aptas 12 (canhao_de_forja, nucleo_giratorio, queda_da_bigorna, martelo_do_colosso, fornalha_azul, ultimo_compasso, gaiola_de_prismas, fio_condutor, ignicao_compartilhada, colmeia_de_luz, espelho_reverso, alvorada_dupla); mudam: canhao_de_forja → PASSA, nucleo_giratorio → PASSA, queda_da_bigorna → PASSA, martelo_do_colosso → PASSA, gaiola_de_prismas → PASSA, colmeia_de_luz → PASSA, espelho_reverso → PASSA, alvorada_dupla → PASSA. 12 aptas: C = 480, r = 155/480 = 0.323; com a 1ª compra a 20: C = 460, r = 0.337.
- **D1-D**: aptas 4 (fornalha_azul, ultimo_compasso, fio_condutor, ignicao_compartilhada); mudam: nenhuma. 4 aptas: C = 160, r = 155/160 = 0.969; com a 1ª compra a 20: C = 140, r = 1.107.
- **D1-E**: aptas 5 (queda_da_bigorna, fornalha_azul, ultimo_compasso, fio_condutor, ignicao_compartilhada); mudam: queda_da_bigorna → PASSA. 5 aptas: C = 200, r = 155/200 = 0.775; com a 1ª compra a 20: C = 180, r = 0.861.

Uso (C no ALT ÷ A no BASE, média dos 4 perfis): canhao_de_forja nov+nov 0.58 / bot+bot 0.81; nucleo_giratorio nov+nov 0.72 / bot+bot 0.91; queda_da_bigorna nov+nov 1.41 / bot+bot 1.04; martelo_do_colosso nov+nov 0.82 / bot+bot 0.92; fornalha_azul nov+nov 1.00 / bot+bot 0.34; ultimo_compasso nov+nov 0.99 / bot+bot 1.09; gaiola_de_prismas nov+nov 0.98 / bot+bot 1.06; fio_condutor nov+nov 1.01 / bot+bot 1.21; ignicao_compartilhada nov+nov 1.01 / bot+bot 1.14; colmeia_de_luz nov+nov 1.00 / bot+bot 0.87; espelho_reverso nov+nov 0.99 / bot+bot 1.70; alvorada_dupla nov+nov 0.76 / bot+bot 0.94; sentenca_em_contagem nov+nov 0.04 / bot+bot 1.00

