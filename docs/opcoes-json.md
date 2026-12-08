# Opções de configuração JSON

Os arquivos ficam em `games/` e são carregados pelo terminal e pela interface gráfica. O JSON combina apenas comportamentos registrados no Java; novas regras exigem implementação no código.

## Exemplo mínimo

```json
{
  "game": "LineGame",
  "board": { "type": "SQUARE_GRID", "rows": 5, "columns": 7 },
  "position": { "type": "ROW_COLUMN", "indexBase": 0 },
  "players": { "count": 2, "symbols": ["X", "O"] },
  "turn": { "firstPlayer": "X", "order": "ALTERNATING", "timeLimitSeconds": 0 },
  "rules": {
    "placement": "EMPTY_POSITION",
    "movementRule": ["PLACE_ANY_EMPTY"],
    "captureRule": ["NONE"],
    "winCondition": { "type": "CONNECT_N", "quantity": 4 },
    "drawCondition": { "type": "BOARD_FULL" }
  }
}
```

## Campos

| Campo | Valores ou formato | Observações |
| --- | --- | --- |
| `game` | `LineGame`, `Trilha`, `Xiangqi` ou outro nome | Outros nomes são tratados como jogos em grade por `LineGame`. |
| `board.type` | `SQUARE_GRID`, `MILL_BOARD` | Obrigatório. `MILL_BOARD` representa os pontos da Trilha. |
| `board.rows`, `board.columns` | Inteiros positivos | Trilha: `7 × 7`; Xiangqi: `10 × 9`; jogos em grade usam dimensões configuráveis. |
| `position.type` | `ROW_COLUMN`, `BOARD_NODE` | Jogos em grade/Xiangqi: `ROW_COLUMN`; Trilha: `BOARD_NODE`. |
| `position.indexBase` | Inteiro não negativo | Opcional; Xiangqi exige `0`. |
| `players.count` | `2` | Todos os modos atuais exigem dois jogadores. |
| `players.symbols` | Lista de dois textos diferentes | Trilha exige `["X", "O"]`; Xiangqi exige `["Red", "Black"]`. |
| `turn.firstPlayer` | Símbolo de `players.symbols` | Obrigatório. |
| `turn.order` | `ALTERNATING` | Obrigatório. |
| `turn.timeLimitSeconds` | Inteiro `>= 0` | `0` desativa o relógio. Trilha exige `0`. |
| `pieces[].name` | Texto não vazio | Trilha exige `Piece`; Xiangqi exige `General`, `Guard`, `Elephant`, `Horse`, `Tower`, `Cannon` ou `Pawn`. |
| `pieces[].symbol` | Texto não vazio | Obrigatório no Xiangqi. |
| `pieces[].quantity` | Inteiro `> 0` | Quantidade por peça. |
| `pieces[].perPlayer` | `true`, `false` | `true` aplica a quantidade a cada jogador; `false` usa quantidade compartilhada. |
| `pieces[].movementRule` | Identificador abaixo | Obrigatório no Xiangqi. |
| `pieces[].captureMovementRule` | Identificador abaixo | Opcional; geometria usada para capturas. |
| `pieces[].captureRule` | Lista de identificadores abaixo | Opcional; substitui a captura global dessa peça. |
| `pieces[].promotion` | `{ "symbol", "movementRule", "captureMovementRule?", "captureRule?" }` | Promoção ao alcançar a linha inicial do adversário. |
| `initialPosition[].player` | Símbolo de `players.symbols` | Obrigatório em posições fixas. |
| `initialPosition[].piece` | Nome de `pieces[].name` | Obrigatório em posições fixas. |
| `initialPosition[].row`, `initialPosition[].column` | Inteiros dentro do tabuleiro | Não pode haver posição inicial duplicada. |
| `rules.placement` | `EMPTY_POSITION`, `DROP`, `FIXED` | `FIXED` exige `pieces` e `initialPosition`. |
| `rules.movementRule` | Lista de identificadores abaixo | Mínimo obrigatório: pelo menos uma regra. |
| `rules.captureRule` | Lista de identificadores abaixo | Mínimo obrigatório: pelo menos uma regra. |
| `rules.winCondition` | `{ "type", "quantity?" }` | Obrigatório. |
| `rules.additionalWinCondition` | `{ "type", "quantity?" }` | Usado pela Trilha. |
| `rules.drawCondition` | `{ "type", "turns?" }` | Obrigatório. |

## Movimento

| Identificador | Uso | Comportamento |
| --- | --- | --- |
| `PLACE_ANY_EMPTY` | LineGame com `EMPTY_POSITION` | Coloca em qualquer casa vazia. |
| `DROP` | LineGame com `DROP` | Coloca na primeira casa vazia disponível da coluna. |
| `ORTHOGONAL_1` | LineGame | Uma casa na horizontal ou vertical. |
| `DIAGONAL_1` | LineGame | Uma casa na diagonal. |
| `KING_1` | LineGame | Uma casa em qualquer direção. |
| `FORWARD_1` | LineGame | Uma casa para frente conforme o jogador. |
| `FORWARD_DIAGONAL_1` | LineGame | Uma casa na diagonal frontal. |
| `ORTHOGONAL` | LineGame, Xiangqi | Linha reta livre. |
| `DIAGONAL` | LineGame | Linha diagonal livre. |
| `L_SHAPE` | LineGame, Xiangqi | Movimento em L; no Xiangqi verifica a casa intermediária. |
| `ADJACENT` | Trilha | Move para um ponto conectado. |
| `FLY_WITH_3_PIECES` | Trilha | Permite voar quando restam até `winCondition.quantity` peças. |
| `ORTHOGONAL_1_IN_PALACE` | Xiangqi | Uma casa ortogonal dentro do palácio. |
| `DIAGONAL_1_IN_PALACE` | Xiangqi | Uma casa diagonal dentro do palácio. |
| `DIAGONAL_2_ON_HOME_SIDE` | Xiangqi | Elefante: diagonal dupla no lado de origem com ponto intermediário livre. |
| `FORWARD_1_SIDEWAYS_AFTER_RIVER` | Xiangqi | Para frente; depois do rio, também lateralmente. |
| `PATH_MUST_BE_CLEAR` | Xiangqi | Regra global de caminho livre. |
| `GENERAL_MUST_STAY_SAFE` | Xiangqi | Regra global que impede deixar o General em perigo. |

## Captura

| Identificador | Uso | Comportamento |
| --- | --- | --- |
| `NONE` | LineGame | Sem captura. |
| `OPPONENT_ONLY` | LineGame, Xiangqi | Captura substituindo a peça adversária no destino. |
| `JUMP_OVER` | LineGame | Salta uma peça adversária e pousa em casa vazia. |
| `JUMP_OVER_CHAIN` | LineGame | Permite sequência de saltos. |
| `FLYING_KING_CAPTURE_CHAIN` | LineGame | Captura em diagonal longa e continua uma cadeia se houver outro salto. |
| `CANNON_REQUIRES_ONE_SCREEN` | LineGame, Xiangqi | Captura alinhada com exatamente uma peça intermediária. |
| `AFTER_MILL` | Trilha | Permite capturar depois de formar uma trilha. |
| `PROTECTED_UNLESS_ALL_OPPONENT_PIECES_IN_MILLS` | Trilha | Protege peças em trilha enquanto houver outra peça adversária fora de trilha. |

## Vitória e empate

| Tipo | Uso | Quantidade |
| --- | --- | --- |
| `CONNECT_N` | LineGame | Quantidade de peças alinhadas. Deve caber no maior lado do tabuleiro. |
| `ALIGNMENT` | LineGame | Mesmo comportamento de `CONNECT_N`. |
| `ELIMINATION` | LineGame | Vence quando o adversário tiver `quantity` peças ou menos. |
| `CAPTURE_ROYAL` | LineGame | Vence ao eliminar símbolos adversários iniciados por `R`. |
| `OPPONENT_HAS_NO_LEGAL_MOVE` | LineGame, Trilha | Vence quando o próximo jogador não tem jogada legal. |
| `CHECKMATE_OR_NO_LEGAL_MOVE` | LineGame, Xiangqi | Vence por xeque-mate ou falta de resposta legal. Exige peças `FIXED`. |
| `OPPONENT_HAS_LESS_THAN` | Trilha | Vence quando o adversário fica abaixo da quantidade. |
| `BOARD_FULL` | LineGame | Empate quando todas as casas estão ocupadas. |
| `NO_CAPTURE_FOR_TURNS_AT_THRESHOLD` | LineGame, Trilha | Empate após `turns` positivos sem captura. |
| `NO_CAPTURE_FOR_TURNS_WITH_3_PIECES` | Trilha, legado | Variante legada da condição por turnos sem captura. |
| `NONE` | LineGame | Não aplica empate automático. |
| `ONLY_DEFENSIVE_PIECES_REMAIN` | Xiangqi | Empate específico do Xiangqi. |

## Regras por jogo

### LineGame

- `placement: "FIXED"` exige `pieces` e `initialPosition`.
- Capturas exigem `placement: "FIXED"`.
- `CHECKMATE_OR_NO_LEGAL_MOVE` exige peças iniciadas por `R` para xeque-mate completo; sem reis, atua como vitória por falta de jogadas.
- Para estoque limitado em `EMPTY_POSITION` ou `DROP`, use `pieces[].quantity` e `perPlayer`. Sem `pieces`, o estoque é ilimitado.
- `CONNECT_N` e `ALIGNMENT` exigem quantidade de `2` até a maior dimensão do tabuleiro.
- `MILL_BOARD` exige `7 × 7` e `placement: "EMPTY_POSITION"`.

### Trilha

- Tabuleiro: `MILL_BOARD`, `7 × 7`.
- Jogadores: exatamente `["X", "O"]`.
- Posicionamento: somente `EMPTY_POSITION`.
- `movementRule`: deve conter `ADJACENT`; `FLY_WITH_3_PIECES` é opcional.
- `captureRule`: deve conter `AFTER_MILL`; a proteção é opcional.
- Vitória: `OPPONENT_HAS_LESS_THAN` com quantidade positiva.
- Segunda vitória: `additionalWinCondition.type = "OPPONENT_HAS_NO_LEGAL_MOVE"`.
- Empate: turno sem captura com `turns > 0`.
- `pieces`: exatamente uma definição chamada `Piece`, com `perPlayer: true`.
- Não use `initialPosition` e não use limite de tempo; use `timeLimitSeconds: 0`.

### Xiangqi

- Tabuleiro: `SQUARE_GRID`, `10 × 9`.
- Jogadores: exatamente `["Red", "Black"]`.
- Posicionamento: `FIXED`.
- `pieces` deve conter uma definição de cada tipo: `General`, `Guard`, `Elephant`, `Horse`, `Tower`, `Cannon` e `Pawn`.
- Capturas globais aceitas: `OPPONENT_ONLY` e `CANNON_REQUIRES_ONE_SCREEN`.
- Movimento global obrigatório: `PATH_MUST_BE_CLEAR` e `GENERAL_MUST_STAY_SAFE`.
- Vitória: `CHECKMATE_OR_NO_LEGAL_MOVE`.
- Empate: `ONLY_DEFENSIVE_PIECES_REMAIN`.
- `initialPosition` deve representar todas as quantidades configuradas.

## Criar e validar

1. Copie um JSON semelhante ao jogo desejado.
2. Altere somente os campos e identificadores desta referência.
3. Salve o arquivo em `games/`.
4. Abra pelo menu da GUI ou use `Main caminho-do-arquivo.json`.

O `GameLoader` rejeita JSON malformado, campos obrigatórios ausentes, dimensões inválidas e identificadores desconhecidos antes de iniciar a partida.
