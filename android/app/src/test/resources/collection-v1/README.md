# Fixtures de coleção v1 (0.6.0, etapa 3)

Gerados em 02/11/2026 rodando o código da 0.6.0 ANTES da coleção v2 (gerador em
`.work-backups/pre-etapa3-colecao-v2-20261102/fixture-generator/CollectionV1FixtureGenerator.kt`, `WRITE_V1_FIXTURES=1`).
Cada arquivo foi escrito por `CollectionRepository.saveAtomic` (via `ProfileEconomy`), não à mão. Não edite: os testes de migração
comparam saldo, cartas, compras, Ponte e livro-razão com estes bytes.

| Arquivo | SHA-256 | Conteúdo |
|---|---|---|
| `perfil-novo.json` | `f07678a6f1e21bd2e2a9ed4c5741ac6507827caa621c662c95c278d46f2aa626` | Primeira gravação de um perfil novo: `saveDeckChoice` com os decks base sobre `CollectionProfile()`. 0 Diamantes. |
| `perfil-compras-geada.json` | `65f5a1bef4c25e81c8d7520548432f63dc7e7511bb0861fc18c0b1a16e721baa` | Uma jornada local jogada pelo bot (vila, caravana, mercador, sentinela, Kael; seed 20261102), Corte Solar no mercador (20, primeira compra), Lança de Cristal na loja (40), os dois `oneoff:`. A Ponte de Geada saiu da venda na etapa 2; foi desbloqueada com `PlayerCollection.unlock` e escolhida com `ProfileEconomy.saveDeckChoice`. 35 Diamantes. |
| `perfil-jornadas-repetidas.json` | `911b40a46bbdb2b259b484720a27cea93bd2044debf9d272c9182bd18b75a092` | Três jornadas locais jogadas pelo bot (seeds 101 e 202 pela mesma rota vila/caravana/sentinela/Kael; seed 303 por rastros/pântano/ravinas/Kael) e uma remota (J.1, ids sem seed, pagas por `RessonanciaViewModel.applyRemoteJourneyRewards`). Três compras, os dois `oneoff:`. 22 `rewardedVictoryIds`, 200 Diamantes. |

Nenhum fixture tem id da aventura clássica (`{combatId}:{attemptId}`): no código v1 ela não paga Diamantes, então esse id nunca chega a
`rewardedVictoryIds`. O caso `legacyRedeemedIds` é coberto por um documento sintético no teste de migração.
