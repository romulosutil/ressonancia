# Etapa de cartas — arquitetura e fases (0.6 → 0.8)

30/10/2026. Complementa o design criativo em [cartas-mundos-0.6.md](cartas-mundos-0.6.md) (Voltéria, Teo, Maia, 27 cartas, Super Narrador, loja). Feito com o skill `gamedev:card-game` e as irmãs `save-systems`, `ai-behavior-trees-utility-ai`, `game-ui-ux` e `rpg`. É plano: nada foi compilado nem jogado. Marcas D/B/T/F como no GDD 5.0.

> **Aprovado pelo autor em 30/10/2026, com mudanças em [eras-e-economia-0.6.md](eras-e-economia-0.6.md):** Diamante só por descoberta (chave por conquista, sem `journeyId`; r ≈ 0,30 por era), `World` vira linha do tempo com eras, locais, ecos e Crônica persistente. As §3, §5, §6 e §7 abaixo devem ser lidas junto com a §6 daquele documento.

## 1. O que vamos vender (D do autor)

1. **Cartas**: compra direta e determinística (avulsa a 40 Diamantes, pacote temático com conteúdo listado). Sidegrade com `alternativeTo` e "Troca: ganha X, perde Y". **Sem caixa de sorteio paga** (modelo de negócio §1.4, ECA Digital).
2. **Super Narrador**: mestre com IA que varia encontros, modificadores e cenas **escolhendo do catálogo**; a escolha é gravada, o combate continua determinístico. Assinatura separada; o modo preparado offline segue grátis. A chave de IA nunca vai no APK (F, no servidor).
3. **Rhen e Ilsa fora do mundo deles**: variantes por mundo (primeiro, Voltéria, futurista) com cartas próprias, e depois **personagens novos** (Teo e Maia) como compra direta.

## 2. Estado atual do motor (por que precisa de estrutura)

- Carta = enum `CardAbilityId` (13) + `CardRankSpec` de flags; dono = `HeroId` só com RHEN/ILSA (`core/model/IdsAndEnums.kt`).
- Resolução híbrida: um ramo genérico interpreta flags, mas Postura, Véu, Elo e Ponte têm código próprio (`rules/GameEngine.kt` `resolveCardPlayEffect`), e o bot cita cartas por ID (`bot/BotPlanner.kt`). O skill chama "uma função por carta" de impossível de manter.
- Não existe mundo além de `JourneyDefinition("mundo1")` nem personagem além dos dois campos fixos `rhen`/`ilsa` em `CombatState`.
- Já correto: Fisher–Yates com `j ∈ 0..i` sobre SplitMix64 com estado salvo; prévia, bot e combate na mesma função de dano; idempotência por `resultId`.
- **Risco crítico:** `CollectionRepository.load` trata schema diferente como corrupção e grava perfil novo (perde Diamantes). Corrigir **antes** de qualquer mudança de coleção.

## 3. Modelo de dados alvo

- `World(id, nome, fantasia, jornadas, inimigos, arte, acesso)` — Solvarra grátis, Voltéria `PILOT` agora, compra direta depois.
- `Character(id, assento, Vida, passiva, Supremo, cartas-base, acesso)`; até a 0.8, Rhen e Ilsa são **assentos** (`HeroId`).
- `CharacterVariant` ("Rhen · Voltéria": retrato, cartas-assinatura; só visual + técnicas).
- `CardDef` com `worldId`, `characterId` (null = Ponte), `setId`, `rarity` (só moldura), `alternativeTo`, `tradeoffTextPt`, `archetypePt` genérico (nunca nome de franquia), ranks com **lista de `EffectOp`**, `artKey`.
- Texto de efeito **gerado das ops** (hoje é escrito à mão com números, risco de divergir).

Ops: as existentes viram dados via `LegacyCardCompiler` (RemoveGuard, Damage, Scorch, Freeze, Stun, Shatter, GainGuard, Reflect, DebuffShield, Posture, PartnerNextAttackFixed, Promote, ExileStackOnPlay) + `BaseBonus(condição)` para condicionais impressos. Ordem documentada: **fila (FIFO)** dentro da carta; gatilhos em janelas fixas, Iniciativa primeiro; gatilho não gera gatilho; efeito com `effectId` determinístico resolve uma vez.

### Ops novas para golpes de anime (mapeamento entre os dois documentos)

| Golpe (arquétipo) | Op | Fase |
|---|---|---|
| Golpe combinado da dupla / Sincronia (`alvorada_dupla`) | `BaseBonus(PARTNER_HIT_TARGET_THIS_TURN)` sobre o registro que já existe para Martelo e Bigorna | 0.6 |
| Raio carregado (`canhao_de_forja`) | nenhuma: "carregar é fundir" (rank) | 0.6 |
| Aura que muda de cor (`fornalha_azul`) | Posture + `PartnerNextAttackFixed` mirando a si (P-2) | 0.6 |
| Reduzir Carga numa carta | reuso do código do Supremo (OP-4) | 0.6 |
| Marca que se cumpre depois / disparo no turno seguinte | `Prepare` + zona `pending` com dono (OP-3) | 0.7 |
| Combo de socos com transbordo (`rajada_de_estalos`) | `Damage` multi-golpe com transbordo (OP-2) + contador de combo | 0.7 |
| Transformação temporária | `Stance(turnos, %, aoExpirar)` como camada de modificador | 0.7 |
| Cura / Enfraquecer (Maia) | OP-5, OP-6 (tipo Recuperação) | 0.8 |
| Regra de mundo "Sobrecarga" | W-1: modificador de ruleset por mundo | 0.6 |

## 4. Loja, entitlements e Narrador (interfaces)

- `Sku(kind: CARD | THEME_PACK | WORLD | CHARACTER | COSMETIC | NARRATOR_SUBSCRIPTION, grants, price, contentsPt)`; pacote cobra só o que falta.
- `EntitlementStore` local e idempotente por `purchaseId`; fonte `BASE/DIAMONDS/LOAN/PILOT` agora, `STORE/SUBSCRIPTION` F. `BillingGateway` (Play Billing/Pix) F.
- Diamante compra carta, **não** mundo nem personagem (GDD §13).
- `NarratorProvider` com `OfflineNarrator` (embrulha `JourneyDirector`) na 0.6; `AiNarrator` F no servidor. `SceneValidator` aceita só IDs do catálogo dentro de um orçamento de dificuldade; `NarratorDecisionRecord` gravado **antes** de aplicar; semente do combate derivada da jornada + `decisionId`, nunca da IA. Falha da IA → narrador offline com os mesmos fatos.

## 5. Migração (skill save-systems)

1. Coleção em `ressonancia_collection_v2.json` com cadeia v1→v2; v1 fica intacto; v2 mais novo que o app é **recusado, não zerado**; escrita atômica com `.bak`.
2. Save de aventura: `schemaVersion=1`, campos novos só com `@EncodeDefault(NEVER)`; primeiro bump real na 0.8.
3. Ruleset `5.0-J.2` (conteúdo 0.6.0) só offline; separar `localJourneyRuleset` de `remoteJourneyRuleset` (hoje o remoto segue `journeyRuleset`). Remoto continua J.1 e servidor 0.3.0 até o protocolo 4 (0.7).
4. `ContentManifest` com hash por versão de conteúdo e teste que falha se conteúdo publicado mudar.

## 6. Fases

**0.6.0 — Mundos e técnicas como dados (primeiro incremento jogável)**
1. `EffectOp` + `LegacyCardCompiler` + `EffectInterpreter` substituem `resolveCardPlayEffect` **sem mudar comportamento** (goldens T.1/T.2/J.1 idênticos).
2. Catálogo World/Character/Variant; Voltéria piloto com 3 atos, inimigos com pele nova sobre comportamentos calibrados (Drone = Eco-Lobo, Segurança Cromado = Sentinela, Aurora Perpétua = números do Kael) e a regra Sobrecarga.
3. Primeiro lote: 6 cartas de Rhen e 6 de Ilsa de Voltéria + `alvorada_dupla`, só com ops da coluna 0.6.
4. Coleção v2 + `ShopCatalogue` (avulsa e pacote) + `EntitlementStore` local.
5. `OfflineNarrator` + `NarratorDecisionRecord`.
6. Defesa do bot generalizada por ops e escolha de carta por utilidade (considerações 0..1, histerese), nova `botPolicyVersion`; bots congelados V4–V7 intactos.

**0.7.0 — Golpes de anime**: `pending`/`Prepare`, transbordo e combo, `Stance`, protocolo 4 com sala J.3.

**0.8.0 — Personagens novos**: Teo e Maia; `HeroId` vira assento, passivas e Supremos por `CharacterId`, Elo mira "a dupla", `CardId` value class, primeiro bump de schema com migração.

**F**: `AiNarrator` no servidor, cobrança real, cosméticos.

## 7. Testes obrigatórios

- Paridade legada: digests T.1/T.2/J.1 iguais; interpretador = ramo antigo em 1000 seeds por carta e rank.
- Zona única: multiconjunto monte+mão+descarte+exílio+`pending` = deck inicial após cada ação, sem duplicatas.
- Fisher–Yates: ordem golden por seed, qui-quadrado nas 24 permutações de 4, estado do gerador retomado após salvar.
- Efeito uma vez: turno repetido não gera eventos; `PendingEffect` resolve uma vez através de salvar/carregar.
- Prévia = resolução para cada carta nova.
- **Paridade de sidegrade** (T, antes de vender): cada carta contra o seu `alternativeTo` nos harnesses de jornada e dupla; inclui o caso-limite de 94 de dano do Canhão de Forja Ouro.
- Catálogo: `alternativeTo` do mesmo personagem e tipo, `tradeoffText` não vazio, texto gerado bate com as ops, manifesto congelado.
- Coleção: v1→v2 preserva Diamantes, desbloqueios e ledger; v2 corrompido cai no `.bak`; v2 mais novo recusado sem apagar.

## 8. Decisões pendentes do autor

1. Nome **Voltéria** e dos personagens Teo "Estalo" Varga e Maia Corvo (sem busca de propriedade intelectual ainda).
2. Pontes combinadas com a dupla em pose (contraria a composição neutra da direção de arte §5.4).
3. ~~"Ponte da dupla" com o mesmo ID nos dois decks (muda a regra de deck).~~ **Aprovado em 30/10/2026 (D):** a dupla escolhe uma Ponte só, com o mesmo ID nos dois decks e 3 cópias em cada; vale para toda Ponte alternativa ([eras-e-economia-0.6.md](eras-e-economia-0.6.md) §2.6).
4. Voltéria grátis como piloto na 0.6 ou já fechada como compra.
5. Tolerância da paridade de sidegrade.
