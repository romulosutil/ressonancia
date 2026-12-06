# Instruções do projeto

@C:\Users\sutil\.codex\RTK.md

## Fonte vigente

Antes de implementar, leia `README.md`, `game_design_document.md` e `INICIO_DESENVOLVIMENTO_ANDROID.md`. O GDD vigente é 5.0. Os GDDs v3/v4 e pareceres anteriores são históricos; não misture suas regras com as atuais. Direção de arte e textos seguem a mecânica vigente, não o contrário.

Use D como direção definida, B como regra/recorte padrão ainda sem validação de balanceamento, T como hipótese para teste e F como futuro fora do primeiro APK. Não transforme pendências comerciais e de rede em bloqueios para o protótipo local.

## Próxima entrega

Construir o APK 0.1 do contrato: Android offline, Kotlin e Compose, motor puro, Rhen/Ilsa básicos, solo com bot, dupla no mesmo aparelho, arco preparado com consequências, salvamento e relatório. A instalação manual não depende de Play Console. O mestre usa cenas preparadas identificadas; não exigir nem embutir chave de IA. O resultado deve ser um APK debug assinado e instruções, além do código e testes; não encerrar em mockup/scaffold.

Preserve IDs físicos e donos das cartas na Ponte, determinismo, efeitos confirmados uma única vez e separação do motor/UI. Não implemente outra regra de dano na prévia ou no bot. Use números de um catálogo central. Testes devem cobrir regras e retomada relevantes, conforme contrato.

Em qualquer tela de recompensa, cena ou efeito visual, siga `direcao_de_arte.md` e `docs/VFX_GUIDE.md`: é proibido sintetizar selos, medalhões, explosões ou versos de carta com geometria vetorial chapada (`drawCircle(Stroke)` + `drawLine`). Sempre use `rememberVfxRenderKit()` / sprites `vfx_*.webp` e molduras pintadas (`ui_solvarra_*`), mantendo `VfxStyleGuardrailTest` verde e inspecionando visualmente as capturas geradas antes de encerrar.

Reporte com precisão o que foi compilado, instalado e jogado. Não chame verificação documental de teste em aparelho. Atualize README e o registro de validação quando o app passar a existir. Não publicar em loja nem criar cobranças nesta etapa.

## Roadmap e mapa

`docs/ROADMAP.md` é o estado vivo do projeto: o que está feito, em curso e pendente, com as decisões do autor em aberto. Leia-o junto com as fontes acima ao começar. Toda entrega que mude código em `android/*/src` (etapa, passo de etapa ou correção) atualiza, **na mesma entrega**:

1. `docs/ROADMAP.md`: o estado da linha da etapa, o resultado (testes por módulo, data, o que foi ou não verificado em aparelho), as pendências novas ou fechadas e a linha "Última atualização". Não marque ✅ o que só foi verificado em documento.
2. O mapa Floorplan em `android/floorplan/`: `.\scripts\floorplan.ps1 refresh`, depois `describe` para os arquivos novos ou marcados (descrições em português, para leitor não técnico), `android/floorplan/recent-work.json` com o que mudou e por quê, e `build`. Use sempre o script, nunca os scripts do plugin direto: fora do git o plugin não enxerga o código do app.

O prompt de cada etapa nova em `docs/prompts-0.6.0/` (e seguintes) termina com esses dois passos. No Claude Code, o hook `scripts/hooks/check-roadmap.ps1` lembra disso ao fim do turno. Numa etapa longa, com trabalhadores ainda editando o código, crie `.claude/roadmap-hold` com o motivo: por até 12 h o hook só avisa, sem bloquear. Apague o arquivo ao fechar a etapa, depois de atualizar roadmap e mapa.

## Higiene da pasta

Não deixe arquivos acumularem. Backups, builds, caches, APKs temporários, pastas de teste e evidências em `.tooling/`, `.work-backups/`, `scratch/`, `android/**/build` e `entregas/` requerem triagem quando a etapa fecha. Apague apenas o que for recriável. Arquive e verifique a restauração dos artefatos únicos antes de retirar a cópia local. Ao fim de cada etapa ou entrega:

1. Rode `.\scripts\higienizar.ps1` (simulação). Após conferir os alvos e arquivar o que for único, rode `.\scripts\higienizar.ps1 -Aplicar`.
2. Backups `pre-*` ficam só em `.work-backups/` e são retirados ao fechar a etapa depois de confirmar que o Git ou um arquivo verificado cobre o conteúdo.
3. Em `entregas/`, mantenha binários e imagens de evidência só das 2 versões mais recentes no PC. Arquive os anteriores que sejam únicos. Os `.md` e `.sha256` ficam no git.
4. Nunca apague ferramentas (SDK, JDK, Gradle, emulador, `tts-libs`, `floorplan-skill`), código, docs nem as entregas da versão vigente.
5. Mencione a limpeza na linha "Última atualização" do roadmap quando for relevante.

## Higiene de artefatos locais

- Grave logs, caches, builds, exportações intermediárias e arquivos de teste no local temporário documentado pelo projeto ou em uma pasta fora do repositório. Quando precisar usar uma pasta do repositório, confirme que ela está ignorada pelo Git.
- Ao concluir a tarefa, retire os temporários que ela gerou. Reaproveite dependências instaladas nos projetos ativos e limpe os ambientes que saírem de uso. Preserve fontes, dados locais necessários, entregas finais e os arquivos necessários para reproduzi-las.
- Mova artefatos únicos ou históricos para o armazenamento autorizado do projeto e confira a integridade e a abertura da cópia antes de liberar o espaço local. Para projetos versionados, confira `git status --short` e inclua no commit apenas os arquivos da tarefa.
