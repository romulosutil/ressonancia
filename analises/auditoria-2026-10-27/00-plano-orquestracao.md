# Plano de orquestração — auditoria e melhoria (27/10/2026)

Base: APK 0.2.4, ruleset 5.0-T.2. Backup integral de `android/*/src` em `.work-backups/backup-orquestrador-0.2.4-20261027/` (o projeto não é repositório git).
Baseline JVM antes de qualquer mudança: core 145, app 122, servidor 43 testes, 0 falhas.

## Papéis

- **Orquestrador (Opus):** planeja, define escopo, revisa cada entrega, roda os testes e decide o que entra.
- **Operários (Sonnet/Haiku):** auditam e implementam com escopo fechado de arquivos.

## Grafo de dependências entre as 9 áreas

```
                 Escalabilidade (arquitetura/catálogo)  ── transversal: define ONDE as coisas moram
                          │
                      Mecânica  (turno, mão, fusão, Ponte, Centelhas)
                          │
                       Efeitos  (ordem, acúmulo, estados, "uma única vez")
                     ┌────┴────┐
       Personagens jogáveis   Inimigos      (ambos consomem Mecânica+Efeitos;
                     └────┬────┘             balanceamento de um depende do outro)
                      Cenários  (arco, encontros = composição de inimigos + heróis)
                          │
                     Movimentos (animação/feedback dos eventos que os itens acima emitem)
                          │
                     Usabilidade (fluxo e telas sobre conteúdo estável)
                          │
                    Acessibilidade (semântica, alvos, contraste, reduzir movimento — mesmos arquivos de UI)
```

Quem precisa de quem:

| Área | Precisa de | Fornece para |
|---|---|---|
| Escalabilidade | — | todas (onde números, IDs e conteúdo vivem) |
| Mecânica | Escalabilidade | Efeitos, Personagens, Inimigos |
| Efeitos | Mecânica | Personagens, Inimigos, Movimentos (eventos a animar) |
| Personagens | Mecânica, Efeitos | Cenários, balanceamento de Inimigos |
| Inimigos | Mecânica, Efeitos, Personagens (balanço) | Cenários, Movimentos (intenções a telegrafar) |
| Cenários | Personagens, Inimigos | Usabilidade (fluxo da aventura) |
| Movimentos | Efeitos, Inimigos | Usabilidade, Acessibilidade (reduzir movimento) |
| Usabilidade | conteúdo e eventos estáveis | Acessibilidade |
| Acessibilidade | Usabilidade, Movimentos | — |

## Ordem de execução

**Fase 1 — Auditoria (paralela, somente leitura).** Ler não conflita, então as 9 áreas rodam juntas, agrupadas em 5 operários por conjunto de arquivos:

| Operário | Modelo | Skill | Áreas |
|---|---|---|---|
| A1 | Sonnet | gamedev:card-game, gamedev:rpg | Mecânica, Efeitos, Personagens, Movimentos (ações dos heróis) |
| A2 | Sonnet | gamedev:game-ai, gamedev:level-design | Inimigos, Cenários |
| A3 | Haiku | gamedev:game-feel | Movimentos (animação, impacto, arraste) |
| A4 | Sonnet | gamedev:game-ui-ux | Usabilidade, Acessibilidade |
| A5 | Sonnet | gamedev:save-systems | Escalabilidade |

**Fase 2 — Implementação (sequenciada por posse de arquivos).** Escrita não roda em paralelo sobre os mesmos arquivos:

1. **I1 core** — bugs de regra e refatorações seguras do motor (Escalabilidade → Mecânica → Efeitos → Inimigos/Cenários), sem mudar T.1/T.2.
2. **I2 app** — Movimentos → Usabilidade → Acessibilidade, só em `app/`. Pode rodar em paralelo com I1 apenas se I1 não mudar a API pública do core usada pela UI.
3. Mudanças de balanceamento (Personagens/Inimigos) **não entram**: viram proposta de ruleset 5.0-T.3, medida por simulação, para decisão do autor.

**Fase 3 — Revisão (orquestrador).** Ler os diffs contra o backup, rodar `:core:test :app:testDebugUnitTest :server:test`, confirmar digests T.1/T.2 inalterados, consolidar.

## Regras para todos os operários

- GDD 5.0 é a fonte; v3/v4 são históricos.
- T.1 e T.2 congelados: nenhum número, digest ou formato de save muda.
- Números só no catálogo central; prévia e bot sem regra de dano própria.
- Sem worktrees ou branches extras.
