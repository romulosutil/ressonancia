# Ressonância — contexto para o Stitch

## Produto
RPG cooperativo de cartas para Android (Kotlin + Compose), anime/shonen. Dois heróis, **Rhen Solbrand** (espada, brasa) e **Ilsa Marévia** (apoio, magia), jogam juntos: solo com bot, dupla no mesmo aparelho ou dupla remota. Aventura em cinco atos com escolhas, fusão de ranks das cartas (Bronze → Prata → Ouro), apoio ao parceiro por cartas "Ponte" e golpes supremos. O jogo é offline-first, sem violência gráfica.

## Telas principais
Início, Jornada/mapa de atos, Combate (mão de cartas, HP, PA, parceiro), Coleção, Loja de Diamantes, Bênçãos/recompensas, Sobre/Privacidade, Opções.

## Linguagem visual
Ilustração pintada, tom de fantasia fria com calor pontual. Painéis escuros e sólidos, texto marfim, destaques quentes. Sem geometria vetorial chapada para selos/medalhões; usar molduras e sprites pintados. Cartas em placas finas de metal da Ordem do Elo, proporção 2:3, ornamento só nos cantos.

## Paleta
| Nome | Hex | Uso |
|---|---|---|
| Tinta | `#202B36` | Painéis, contornos, fundos de UI |
| Névoa | `#8297A5` | Distância, áreas frias |
| Marfim | `#F4E7C9` | Texto principal, Ponte |
| Brasa | `#F28A38` | Rhen, calor, impactos |
| Luz do Elo | `#FFD879` | Conexão, inspiração |
| Petróleo | `#28575B` | Ilsa, superfícies secundárias |
| Bronze / Prata / Ouro | `#A96C43` / `#B6C7D4` / `#D8AD4A` | Rank I / II / III |

## Funções das cartas (aba colorida + símbolo)
Ataque `#B8433F` · Controle `#7856A5` · Guarda `#3E78AD` · Inspiração `#E4B849` · Recuperação `#46856A` · Ponte `#F4E7C9` · Golpe Supremo `#D8AD4A`.
Função e rank usam sinais independentes (cor + símbolo + estrelas), nunca só cor.

## Regras de UI
- Anatomia da carta: cabeçalho 12% (rank à esquerda, função à direita), arte 58%, nome 10%, efeito 20%.
- Sem custo de mana na carta; jogar custa 1 PA.
- Legibilidade em três escalas (mão, ampliada, detalhe) e fonte grande (1,5×).
- Textos em português do Brasil, diretos.

## Fontes completas
`direcao_de_arte.md`, `game_design_document.md` (GDD 5.0), `README.md`.
