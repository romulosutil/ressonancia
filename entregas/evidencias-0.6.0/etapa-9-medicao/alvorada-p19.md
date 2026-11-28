# P19 — Alvorada Dupla × Ponte Flamejante nas configurações do bot (B9.10)

Gerado em 2026-11-05 por `SidegradeParityHarness` (`SIDEGRADE_P19=1`). Simulação, não partida com pessoas. Jornadas de Voltéria sem Provas, Crônica vazia; as configurações saem pareadas (o mesmo rótulo de seeds). (ii) é um bot sem valor PRÓPRIO para o foco e a Sincronia: ainda concentra golpes quando (a) e (b) mandam e na chave de desempate do quase-empate; não é "um bot que espalha golpes".

| config | (1) bot+bot | (2) bot+bot | (3) nov+nov | veredito completo (nov+nov e bot+bot) | Δ Sincronia vs (i), bot+bot, pp [IC95] | Δ Sincronia vs (i), nov+bot (R / I) |
|---|---|---|---|---|---|---|
| (i) catálogo de produção (`catalogo-2`) | PASSA | PASSA | FALHA | FALHA — pior Δ mediana -0.27 t [-0.31; -0.23] (matilha, nov+nov); pior Δ derrota -5.6 pp [-7.4; -3.8] (chefe, nov+nov); fora: derrota chefe/nov+nov | 0.0 [0.0; 0.0] | 0.0 [0.0; 0.0] / 0.0 [0.0; 0.0] |
| (ii) (g) = (h) = 0 | PASSA | PASSA | FALHA | FALHA — pior Δ mediana -0.27 t [-0.31; -0.23] (matilha, nov+nov); pior Δ derrota -5.6 pp [-7.4; -3.8] (chefe, nov+nov); fora: derrota chefe/nov+nov | -4.7 [-5.1; -4.4] | 0.1 [-0.0; 0.3] / -0.5 [-0.7; -0.3] |
| (iii) (g) = (h) = 0 e margem de histerese 0 (diagnóstico) | PASSA | PASSA | FALHA | FALHA — pior Δ mediana -0.27 t [-0.31; -0.23] (matilha, nov+nov); pior Δ derrota -5.6 pp [-7.4; -3.8] (chefe, nov+nov); fora: derrota chefe/nov+nov | -4.7 [-5.0; -4.4] | -0.0 [-0.2; 0.2] / -0.5 [-0.7; -0.3] |
| (iv) bridge-7 (referência) | PASSA | PASSA | FALHA | FALHA — pior Δ mediana -0.27 t [-0.31; -0.23] (matilha, nov+nov); pior Δ derrota -5.6 pp [-7.4; -3.8] (chefe, nov+nov); fora: derrota chefe/nov+nov | 8.3 [7.9; 8.8] | 1.1 [0.7; 1.5] / 9.9 [9.6; 10.3] |

**PS-3 A (calculado):** FALHA: (i) FALHA; ii FALHA.

Tempos: nov+nov 14 s; i 63 s; ii 57 s; iii 57 s; iv 23 s. Por célula: `alvorada-p19.csv`.
