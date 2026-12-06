# Guia das configurações JSON

Este guia explica o que pode ser ajustado nos arquivos em `games/` e quais valores o código reconhece atualmente. A validação ocorre no carregamento, antes da partida. Identificadores são valores exatos; um nome novo de regra só será aceito depois que sua implementação for registrada na Engine.

## Campos compartilhados

| Campo | Valores e efeito | Observações |
|---|---|---|
| `game` | `Xiangqi`, `Trilha` ou `LineGame` | Seleciona uma fábrica registrada. Os nomes não selecionam classes arbitrárias. |
| `board.rows`, `board.columns` | Inteiros positivos | Xiangqi exige 10×9; Trilha exige 7×7; LineGame aceita dimensões configuráveis. |
| `position.type` | `ROW_COLUMN` ou `BOARD_NODE` | LineGame e Xiangqi usam `ROW_COLUMN`; Trilha usa `BOARD_NODE`. |
| `position.indexBase` | Inteiro não negativo, opcional | Xiangqi exige 0. Os demais modos não usam essa base na lógica atual. |
| `players.count`, `players.symbols` | Dois jogadores e dois símbolos não vazios e únicos | Xiangqi exige `Red`, `Black`; Trilha exige `X`, `O`; LineGame usa os símbolos para marcar as casas. |
| `turn.firstPlayer` | Um dos valores de `players.symbols` | Determina quem inicia. |
| `turn.order` | `ALTERNATING` | É a única ordem implementada. |
| `turn.timeLimitSeconds` | Inteiro não negativo | Xiangqi aceita relógio; Trilha e LineGame exigem 0 ou ausência do campo. |
| `pieces` | Lista de peças tipadas | Exigida no Xiangqi e na Trilha. LineGame não usa peças tipadas e deve omitir o campo. |
| `initialPosition` | Lista `{player, piece, row, column}` | Xiangqi exige uma posição completa. Trilha e LineGame começam vazios e não aceitam lista preenchida. |
| `rules` | Colocação, movimento, captura e condições de fim | Os valores válidos dependem do modo, detalhados abaixo. |

## Xiangqi

O modo requer grade 10×9, `ROW_COLUMN` com `indexBase: 0` e participantes `Red` e `Black`. A lista `pieces` define as peças que podem aparecer e como são construídas:

| Campo da peça | Efeito |
|---|---|
| `name` | Tipo registrado: `General`, `Guard`, `Elephant`, `Horse`, `Tower`, `Cannon` ou `Pawn`. Cada tipo deve aparecer uma vez na lista. |
| `symbol` | Caractere mostrado no tabuleiro. Pode ser alterado sem mudar o movimento. |
| `quantity` | Quantidade esperada nas posições iniciais. |
| `perPlayer` | `true`: a quantidade vale para cada lado. `false`: vale para a partida toda. |
| `movementRule` | Estratégia registrada atribuída à peça, independente de seu nome. |

Regras de movimento disponíveis em `pieces[].movementRule`:

| Identificador | Movimento validado |
|---|---|
| `ORTHOGONAL_1_IN_PALACE` | Uma casa na horizontal ou vertical, permanecendo no palácio do lado da peça. |
| `DIAGONAL_1_IN_PALACE` | Uma casa na diagonal, permanecendo no palácio do lado da peça. |
| `DIAGONAL_2_ON_HOME_SIDE` | Duas casas na diagonal, sem atravessar o rio e sem peça bloqueando o ponto intermediário. |
| `L_SHAPE` | Movimento em L; a casa intermediária na direção longa precisa estar livre. |
| `ORTHOGONAL` | Qualquer distância na horizontal ou vertical. A regra global `PATH_MUST_BE_CLEAR` controla bloqueios; para o canhão, a regra de captura também determina o salto sobre uma peça. |
| `FORWARD_1_SIDEWAYS_AFTER_RIVER` | Um passo para frente; depois de cruzar o rio, também um passo para os lados. |

Regras gerais válidas: `placement: FIXED`; `rules.movementRule`: `PATH_MUST_BE_CLEAR`, `GENERAL_MUST_STAY_SAFE`; `rules.captureRule`: `OPPONENT_ONLY`, `CANNON_REQUIRES_ONE_SCREEN`; vitória `CHECKMATE_OR_NO_LEGAL_MOVE`; empate `ONLY_DEFENSIVE_PIECES_REMAIN`.

Alterar `quantity` também exige ajustar `initialPosition` para que as contagens coincidam. A estratégia de movimento atribuída no JSON muda a validação real de movimento. A regra de captura do canhão pode ser ligada ou removida para alterar o comportamento correspondente.

## Trilha

O modo requer tabuleiro 7×7, `BOARD_NODE`, jogadores `X` e `O` e uma definição de peça:

```json
"pieces": [{ "name": "Piece", "quantity": 9, "perPlayer": true }]
```

`quantity` define quantas peças cada jogador coloca e não pode exceder a capacidade dos 24 pontos. `rules.winCondition.quantity` define o limite de peças para vitória e a quantidade a partir da qual o voo fica disponível. `turn.timeLimitSeconds` deve ser 0 ou omitido, e não se declara `initialPosition`.

Valores reconhecidos:

- `placement`: `EMPTY_POSITION`.
- `movementRule`: `ADJACENT`, `FLY_WITH_3_PIECES`.
- `captureRule`: `AFTER_MILL`, `PROTECTED_UNLESS_ALL_OPPONENT_PIECES_IN_MILLS`.
- vitória: `OPPONENT_HAS_LESS_THAN`; condição adicional `OPPONENT_HAS_NO_LEGAL_MOVE`.
- empate: `NO_CAPTURE_FOR_TURNS_AT_THRESHOLD` (ou o identificador legado `NO_CAPTURE_FOR_TURNS_WITH_3_PIECES`) e `turns` positivo.

Remover `PROTECTED_UNLESS_ALL_OPPONENT_PIECES_IN_MILLS` permite capturar uma peça adversária mesmo que esteja em uma trilha. `AFTER_MILL` é obrigatório na validação da Trilha; removê-lo faz o carregador rejeitar o JSON, então não é uma opção válida para criar uma partida Trilha sem captura automática.

## LineGame: jogos de alinhamento

Este modo serve para Jogo da Velha, Connect Four e outras combinações das regras de alinhamento implementadas. Não declara `pieces` nem `initialPosition`. Requer dois jogadores, `ROW_COLUMN`, sem relógio e tabuleiro com dimensões positivas.

| Campo | Valores válidos | Efeito |
|---|---|---|
| `rules.placement` | `EMPTY_POSITION` | O jogador escolhe qualquer casa vazia. `movementRule` precisa ser `PLACE_ANY_EMPTY`. |
| `rules.placement` | `DROP` | O jogador escolhe uma coluna e a peça ocupa a casa vazia mais baixa. `movementRule` precisa ser `DROP`. |
| `rules.captureRule` | `NONE` | LineGame não captura peças. |
| `rules.winCondition` | `{"type":"CONNECT_N","quantity":N}` | Vence quem alinhar N símbolos na horizontal, vertical ou diagonal. N deve ser ao menos 2 e não pode exceder a maior dimensão do tabuleiro. |
| `rules.drawCondition` | `{"type":"BOARD_FULL"}` | Empate quando não há mais casas disponíveis e ninguém venceu. |

Exemplos incluídos:

| Arquivo | Tabuleiro | Colocação | Alinhamento |
|---|---:|---|---:|
| `jogo-da-velha.json` | 3×3 | Casa livre | 3 |
| `connect-four.json` | 6×7 | Queda por coluna | 4 |
| `mini-connect.json` | 4×5 | Queda por coluna | 3 |

Para criar uma variante, copie um desses arquivos e altere as dimensões, símbolos, primeiro jogador, modo de colocação e quantidade de alinhamento respeitando as combinações acima. O mesmo controlador usa a nova configuração sem uma classe Java específica por variante.

## Inconsistências comuns

- Se LineGame reclamar de `pieces`, confirme que o JSON omite esse campo e que os fontes foram recompilados; classes antigas em `out` ou `target/classes` podem não corresponder ao código atual.
- Ao trocar `DROP` por `EMPTY_POSITION` (ou o inverso), atualize também `movementRule`.
- Ao mudar quantidade de peças Xiangqi, ajuste as posições iniciais correspondentes.
- Não adicione identificadores arbitrários esperando criar novas regras somente pelo JSON. As estratégias devem existir e estar registradas no código.
- Campos ausentes, dimensões inválidas, tipos desconhecidos e combinações incoerentes são rejeitados pelo `GameLoader` com mensagem de configuração inválida.
