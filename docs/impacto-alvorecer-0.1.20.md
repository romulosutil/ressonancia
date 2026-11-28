# Impacto do Alvorecer e moldura aprovada — 0.1.20

23/10/2026 · implementação autorizada pelo autor · experimento T `5.0-T.1` · conteúdo `0.2.0` · bot `bridge-3-impacto`.

## Decisões

**D:** Ataque substitui Ataque, Defesa substitui Defesa e Suporte substitui Suporte. O APK experimental equipa Impacto do Alvorecer no lugar das três cópias de Corte Solar de Rhen. Investida Rubra, Postura do Leão, Ilsa e as Pontes permanecem. São doze cartas físicas por herói; a técnica não vende ações, espaços, ranks nem duplicatas. Não há loja nem cobrança neste APK.

**T autorizado para teste:**

| Rank | Efeito, por uma ação |
|---|---|
| Bronze | 12 de dano ao inimigo escolhido. |
| Prata | 18 no escolhido e 6 em cada outro inimigo vivo. |
| Ouro | 26 no escolhido e 10 em cada outro inimigo vivo; Atordoar somente no alvo principal sobrevivente. |

Onda não atinge o principal novamente. Sem outro inimigo, não há componente secundário. Alvo que caiu antes da ação usa o redirecionamento normal do motor; se o principal cai pelo próprio soco, sua morte não redireciona outra dose de dano principal. Guarda absorve normalmente; não há remoção de Guarda nem Chamuscar novo.

Cada componente usa a fórmula de Ataque existente: Brasa, bônus de Elo, Chamuscar já presente, Estilhaçar e reduções. Estilhaçar é consumido individualmente nos alvos atingidos. O bônus da próxima carta de Ataque vale para a carta, incluindo a onda, e é consumido uma única vez depois dos componentes, como nos ataques em área existentes. Atordoar usa o mesmo controle de Congelar, sem acumular cancelamentos e respeitando Resistência até o fim de T+2. Ressonância conserva sua exceção explícita; Impacto não a herda.

Todos os valores estão em `RulesetCatalogue`. Prévia calcula o alvo selecionado e detalha a onda por inimigo pelo mesmo serviço de dano. Bot simula uma ação pelo executor do motor em cópia imutável, sem manter cálculo paralelo de dano/status. A política identifica essa correção como `bridge-3-impacto`; comparações com `bridge-2` anteriores não isolam o efeito da carta.

## Testar

A campanha nova já usa Impacto em ambos os modos, inclusive bot Rhen no solo com Ilsa. Nos cenários de teste existem opções identificadas Bronze, Prata e Ouro com o rank preparado, seis posições e doze cartas físicas únicas por herói. Treinos não concedem progresso e não entram nas métricas naturais. Os cenários anteriores de fusão/Ponte também usam a técnica experimental.

Dupla significa duas pessoas passando **um mesmo aparelho**, com proteção da mão. Não há conexão entre celulares. A abertura explicita essa limitação.

## Apresentação

Fonte visual: `docs/previews/cartas-refino-solvarra-v2/`. Ilustração isolada `assets/rhen-impacto-alvorecer-v1.png` e moldura transparente `assets/moldura-solvarra-funcao-v2.png`, criadas anteriormente com imagegen. Copiadas sem alteração de pixels para recursos offline do app. Os prompts e a origem permanecem no LEIA-ME da prévia. Nenhum screenshot com nome/ícone foi incorporado como carta.

Face compartilhada no leque, leitor, miniaturas e reprodução: metal pintado, gravações e gemas, um medalhão de função à esquerda e nome horizontal centralizado em uma linha. Cor por rank é aplicada apenas à camada da moldura, conservando a arte. Bronze é cobre escuro, Prata é metal frio claro e Ouro mantém o original. Sem inicial, numeral ou coluna com nome do rank na face. Nome do rank permanece na acessibilidade e no leitor. Seleção tem contorno claro independente. Versos preservam função/rank públicos sem revelar habilidade, arte ou nome.

As demais cartas conservam suas ilustrações existentes; Postura/Investida e Prisão mantêm artes provisórias identificadas. A leitura em miniaturas não substitui o leitor ampliado. Esta revisão não cria ilustrações novas para cada técnica básica.

## Continuidade

Regras experimentais `5.0-T.1`, conteúdo `0.2.0`, app `0.1.20` / code 21, schema 1. B.3 permanece reproduzível com `RulesetConfig()` para comparações, com Corte Solar e números originais. Seu catálogo não foi renomeado para esconder a mudança mecânica.

Saves B.3 e anteriores são preservados e identificados como incompatíveis com a aventura experimental. Exportar o relatório antigo antes de iniciar nova aventura; não desinstalar. Perfil e preferências continuam independentes. Resultados confirmados, IDs/donos, RNG, salvamento atômico e exportação permanecem no motor/fluxo existente.

## Comércio futuro

O autor informou que já possui Mercado Pago. **D:** considerar essa conta como candidata para o piloto Pix. **F:** escolher fluxo compatível com o canal de distribuição e com as regras aplicáveis da Google Play; validar pagamentos no servidor, conceder o direito uma única vez, permitir restauração e tratar reembolso. Não foram criadas credenciais, cobranças ou integração neste APK. Preço permanece indefinido.

Compilação, simulação e Android executados são registrados separadamente em `entregas/VALIDACAO-APK-0.1.20.md`. Nenhum destes substitui avaliação humana de equilíbrio ou diversão.
