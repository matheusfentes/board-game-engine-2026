# Tutorial: criar jogos com arquivos JSON

A Engine aceita novas **configuracoes** sem alterar Java quando elas combinam modos e regras que ja estao implementados. Salve cada configuracao como um arquivo `.json` dentro de `games/`; o menu do terminal e o da GUI encontram o arquivo automaticamente.

> O JSON escolhe e combina comportamentos registrados. Ele nao cria um algoritmo inedito. Jogos de alinhamento e jogos genericos em grade com movimentacao ou captura usam `LineGame`; a Trilha e o Xiangqi oferecem suas variantes especificas. Um modo de jogo ou regra completamente novo exige implementacao Java.

## Passo a passo

1. Copie o JSON de exemplo mais parecido com o jogo que deseja criar.
2. Salve a copia em `games/` com um nome novo, por exemplo `meu-jogo.json`.
3. Altere somente campos e identificadores listados neste tutorial. Mantenha o formato JSON: aspas duplas, virgulas entre campos e sem virgula depois do ultimo campo.
4. Confira se os valores relacionados continuam coerentes. Por exemplo, `DROP` exige `movementRule: ["DROP"]`, e `FIXED` exige `initialPosition`.
5. Inicie o jogo pelo menu da GUI/terminal ou informe o caminho do arquivo diretamente. O `GameLoader` valida o arquivo antes de iniciar.

Se o carregador apontar um campo ou regra desconhecida, compare a configuracao com um exemplo funcional e com as tabelas abaixo.

## Tutorial 1: criar um jogo de alinhamento

Este exemplo cria um jogo novo em uma grade retangular 5×7. Os jogadores escolhem qualquer casa vazia e vencem ao alinhar quatro simbolos na horizontal, vertical ou diagonal. Ele usa somente regras ja existentes.

Crie `games/meu-alinhamento.json` com este conteudo:

```json
{
  "game": "LineGame",
  "board": { "type": "SQUARE_GRID", "rows": 5, "columns": 7 },
  "position": { "type": "ROW_COLUMN", "indexBase": 0 },
  "players": { "count": 2, "symbols": ["X", "O"] },
  "turn": { "firstPlayer": "O", "order": "ALTERNATING", "timeLimitSeconds": 0 },
  "rules": {
    "placement": "EMPTY_POSITION",
    "movementRule": ["PLACE_ANY_EMPTY"],
    "captureRule": ["NONE"],
    "winCondition": { "type": "CONNECT_N", "quantity": 4 },
    "drawCondition": { "type": "BOARD_FULL" }
  }
}

```

O que voce pode mudar neste exemplo:

* `board.rows` e `board.columns`: dimensoes positivas. A quantidade para vencer nao pode superar a maior dimensao.
* `players.symbols`: dois simbolos diferentes que serao exibidos nas casas.
* `turn.firstPlayer`: deve ser um dos simbolos declarados.
* `rules.placement`: `EMPTY_POSITION` deixa escolher uma casa livre; `DROP` solta a peca na casa vazia mais baixa da coluna.
* `rules.movementRule`: use `PLACE_ANY_EMPTY` com `EMPTY_POSITION` ou `DROP` com `DROP`.
* `rules.winCondition.quantity`: quantidade de simbolos em linha para vencer (`CONNECT_N` ou `ALIGNMENT`).
* `pieces[].quantity` e `pieces[].perPlayer`: em `EMPTY_POSITION` e `DROP`, definem o estoque de pecas. Com `perPlayer: true`, cada participante recebe essa quantidade; com `false`, a quantidade e compartilhada. Se `pieces` for omitido, o estoque e ilimitado. Quando o jogador da vez nao tiver pecas e ainda houver casas livres, ele perde por falta de jogada legal. As pecas colocadas nesses modos usam o simbolo do jogador.

Para fazer um Connect Four, por exemplo, use `DROP`, `movementRule: ["DROP"]`, grade 6×7 e `quantity: 4`. O arquivo `games/line-connect-4x6.json` e outro exemplo funcional: grade 4×6, colocacao livre e quatro em linha.

## Tutorial 2: criar uma variante com captura na Trilha

A Trilha ja implementa colocacao de pecas, formacao de trilhas e captura da peca adversaria depois de formar uma trilha. Vamos criar uma variante com sete pecas por jogador. Esta variante tambem remove a protecao de pecas que estao em uma trilha: ao formar uma trilha, uma peca adversaria pode ser capturada mesmo que tambem esteja protegida por uma trilha.

Crie `games/trilha-sete-pecas.json`:

```json
{
  "game": "Trilha",
  "board": { "type": "MILL_BOARD", "rows": 7, "columns": 7 },
  "position": { "type": "BOARD_NODE" },
  "players": { "count": 2, "symbols": ["X", "O"] },
  "pieces": [
    { "name": "Piece", "quantity": 7, "perPlayer": true }
  ],
  "turn": { "firstPlayer": "X", "order": "ALTERNATING", "timeLimitSeconds": 0 },
  "rules": {
    "placement": "EMPTY_POSITION",
    "movementRule": ["ADJACENT", "FLY_WITH_3_PIECES"],
    "captureRule": ["AFTER_MILL"],
    "winCondition": {
      "type": "OPPONENT_HAS_LESS_THAN",
      "quantity": 3
    },
    "additionalWinCondition": {
      "type": "OPPONENT_HAS_NO_LEGAL_MOVE"
    },
    "drawCondition": {
      "type": "NO_CAPTURE_FOR_TURNS_AT_THRESHOLD",
      "turns": 10
    }
  }
}

```

Neste exemplo:

* `pieces[0].quantity` define sete pecas para cada jogador; `perPlayer: true` aplica a quantidade aos dois.
* `AFTER_MILL` e obrigatorio: a captura acontece depois que o jogador forma uma trilha.
* `PROTECTED_UNLESS_ALL_OPPONENT_PIECES_IN_MILLS` e opcional. Quando incluido, pecas em trilhas ficam protegidas enquanto existir outra peca adversaria fora de trilha. Quando removido, como acima, essa protecao nao se aplica.
* `winCondition.quantity` define o limite de pecas para a vitoria por quantidade e o limite usado pela regra de voo. Ele nao pode superar `pieces[0].quantity`.
* `turns` define o limite da condicao de empate e precisa ser positivo.

## Tutorial 3: criar um jogo generico de movimentacao e captura em grade

O `LineGame` tambem suporta jogos em grade nos quais as pecas ja comecam posicionadas (`placement: "FIXED"`), movem-se pelo tabuleiro e capturam pecas adversarias por substituicao (`OPPONENT_ONLY`) ou salto (`JUMP_OVER`).

Crie `games/captura-salto.json`:

```json
{
  "game": "LineGame",
  "board": { "type": "SQUARE_GRID", "rows": 5, "columns": 5 },
  "position": { "type": "ROW_COLUMN", "indexBase": 0 },
  "players": { "count": 2, "symbols": ["X", "O"] },
  "pieces": [
    { "name": "PecaX", "symbol": "X", "quantity": 5, "perPlayer": false, "movementRule": "DIAGONAL_1" },
    { "name": "PecaO", "symbol": "O", "quantity": 5, "perPlayer": false, "movementRule": "DIAGONAL_1" }
  ],
  "initialPosition": [
    { "piece": "PecaX", "player": "X", "row": 0, "column": 0 },
    { "piece": "PecaX", "player": "X", "row": 0, "column": 2 },
    { "piece": "PecaX", "player": "X", "row": 0, "column": 4 },
    { "piece": "PecaO", "player": "O", "row": 4, "column": 0 },
    { "piece": "PecaO", "player": "O", "row": 4, "column": 2 },
    { "piece": "PecaO", "player": "O", "row": 4, "column": 4 }
  ],
  "turn": { "firstPlayer": "X", "order": "ALTERNATING", "timeLimitSeconds": 0 },
  "rules": {
    "placement": "FIXED",
    "movementRule": ["DIAGONAL_1"],
    "captureRule": ["JUMP_OVER"],
    "winCondition": { "type": "ELIMINATION", "quantity": 0 },
    "drawCondition": { "type": "NO_CAPTURE_FOR_TURNS_AT_THRESHOLD", "turns": 20 }
  }
}

```

Neste exemplo:

* `placement: "FIXED"` indica que as pecas nao sao colocadas durante a partida, mas movidas a partir de `initialPosition`.
* `captureRule: ["JUMP_OVER"]` permite saltar duas casas na horizontal, vertical ou diagonal sobre uma peca adversaria para captura-la, aterrissando na casa vazia imediatamente apos. Para captura por substituicao na casa de destino, use `OPPONENT_ONLY`.
* `winCondition.type: "ELIMINATION"` encerra a partida quando o adversario fica com `quantity` pecas ou menos (por exemplo, `0`).

## Opcoes compartilhadas e validacao

| Campo | Valores/restricoes atuais |
| --- | --- |
| `game` | `LineGame`, `Trilha`, `Xiangqi` ou outro identificador em grade (despachado para `LineGame`). |
| `board.type` | Obrigatorio: `SQUARE_GRID` para grades ou `MILL_BOARD` para o tabuleiro classico de pontos da Trilha. O tipo escolhe a representacao independentemente do jogo; `LineGame` pode usar `MILL_BOARD` em jogos de alinhamento. |
| `board.rows`, `board.columns` | Inteiros positivos. LineGame com `SQUARE_GRID` aceita dimensoes configuraveis; `MILL_BOARD` e Trilha exigem 7×7; Xiangqi exige `SQUARE_GRID` 10×9. |
| `position.type` | `ROW_COLUMN` para LineGame/Xiangqi; `BOARD_NODE` para Trilha. |
| `players.count`, `players.symbols` | Exatamente dois simbolos distintos e nao vazios. Trilha exige `X` e `O`; Xiangqi exige `Red` e `Black`. |
| `turn.firstPlayer` | Precisa corresponder a um simbolo de `players.symbols`. |
| `turn.order` | Somente `ALTERNATING`. |
| `turn.timeLimitSeconds` | Inteiro nao negativo. `0` desativa o relogio; valores positivos limitam o tempo acumulado de cada jogador em Xiangqi e em jogos genericos do `LineGame`. Trilha exige `0`. |
| `pieces` | Obrigatorio para Trilha e Xiangqi; em `LineGame`, obrigatorio para `FIXED` e opcional nos modos de colocacao. Em `FIXED`, define os tipos e quantidades iniciais; em `EMPTY_POSITION`/`DROP`, as quantidades definem o estoque (por participante ou compartilhado conforme `perPlayer`). Sem `pieces`, esses modos mantem estoque ilimitado. A quantidade total, considerando `perPlayer`, nao pode exceder as casas jogaveis (24 pontos em `MILL_BOARD`). |
| `initialPosition` | Xiangqi exige uma posicao completa; `LineGame` exige quando `placement` for `FIXED`; Trilha comeca sem pecas posicionadas. |
| `rules` | Os valores aceitos dependem do modo. Identificadores precisam corresponder exatamente aos nomes abaixo. |

### Regras de LineGame (alinhamento, movimentacao e captura em grade)

- `placement`: `EMPTY_POSITION`, `DROP` ou `FIXED`.
- `movementRule`: `PLACE_ANY_EMPTY` (com `EMPTY_POSITION`), `DROP` (com `DROP`), ou regras de deslocamento para `FIXED`: `ORTHOGONAL_1`, `DIAGONAL_1`, `KING_1` (1 casa em qualquer direcao), `FORWARD_1` (1 casa para frente conforme o jogador), `FORWARD_DIAGONAL_1` (1 casa na diagonal frontal), `ORTHOGONAL` (linha reta livre) e `DIAGONAL` (diagonal livre).
- `pieces[].captureMovementRule`: regra de geometria opcional usada para capturas e ataques. Por exemplo, um peao pode andar com `movementRule: "FORWARD_1"` e capturar com `captureMovementRule: "FORWARD_DIAGONAL_1"`.
- `pieces[].promotion`: promocao opcional ao chegar a linha inicial do adversario. Defina `symbol` e `movementRule` para a peca promovida; `captureRule` e `captureMovementRule` tambem podem ser substituidas. Se as regras de captura forem omitidas, a peca promovida conserva as regras originais.
- `captureRule`: regra global de captura. Cada definicao em `pieces` pode declarar seu proprio `captureRule`; quando presente, essa lista substitui a global para aquela peca. No `LineGame`, sao aceitas `NONE`, `OPPONENT_ONLY` (captura por substituicao na casa de destino), `JUMP_OVER`, `JUMP_OVER_CHAIN` e `CANNON_REQUIRES_ONE_SCREEN` (captura ortogonal com exatamente uma peca entre atacante e alvo). Capturas exigem `placement: "FIXED"`; a regra de canhao tambem permite a captura mesmo quando o movimento ortogonal comum considera o caminho bloqueado.
- `winCondition`: `CONNECT_N` ou `ALIGNMENT` (quantidade inteira de 2 ate a maior dimensao), `ELIMINATION` (quantidade minima de pecas restantes do adversario, >= 0), `CAPTURE_ROYAL` (vence ao capturar todas as pecas adversarias cujo simbolo comeca com `R`), `OPPONENT_HAS_NO_LEGAL_MOVE` (vence quando o adversario nao tem acao legal para o modo de posicionamento configurado: movimento em `FIXED`, casa vazia em `EMPTY_POSITION` ou coluna com espaco em `DROP`) ou `CHECKMATE_OR_NO_LEGAL_MOVE` (modo `FIXED`: marca as pecas com simbolo iniciado por `R` como Reis, impede movimentos que deixem o proprio Rei sob ataque e vence quando o adversario nao tem resposta legal; se estiver sob ataque, anuncia xeque-mate).

`CHECKMATE_OR_NO_LEGAL_MOVE` exige `placement: "FIXED"` e posicoes iniciais. Quando cada jogador tem uma peca Rei (`symbol` iniciado por `R`), o motor aplica xeque e xeque-mate. Se faltar um Rei, a condicao continua valida e funciona como vitoria por falta de lances legais. O ataque segue as regras de movimento e captura do JSON; o motor nao infere movimentos especiais, como captura diagonal de peao.
- `drawCondition`: `BOARD_FULL`, `NO_CAPTURE_FOR_TURNS_AT_THRESHOLD` (com `turns` positivo) ou `NONE`. `turns` nao pode ser negativo.

### Regras de captura da Trilha

* `placement`: somente `EMPTY_POSITION`.
* `movementRule`: precisa conter `ADJACENT`; `FLY_WITH_3_PIECES` e opcional.
* `captureRule`: precisa conter `AFTER_MILL`; `PROTECTED_UNLESS_ALL_OPPONENT_PIECES_IN_MILLS` e opcional.
* `winCondition`: `OPPONENT_HAS_LESS_THAN` com quantidade positiva.
* `additionalWinCondition`: `OPPONENT_HAS_NO_LEGAL_MOVE`.
* `drawCondition`: `NO_CAPTURE_FOR_TURNS_AT_THRESHOLD` (ou o identificador legado `NO_CAPTURE_FOR_TURNS_WITH_3_PIECES`) com `turns` positivo.

### Regras configuraveis do Xiangqi

O Xiangqi exige uma definicao por tipo em `pieces`: `General`, `Guard`, `Elephant`, `Horse`, `Tower`, `Cannon` e `Pawn`. Cada tipo aparece uma vez. O JSON pode mudar `symbol` (texto exibido), `quantity`, `perPlayer` e `movementRule`; ajuste `initialPosition` para que as quantidades configuradas existam no tabuleiro.

| `movementRule` | Comportamento |
| --- | --- |
| `ORTHOGONAL_1_IN_PALACE` | Uma casa na horizontal ou vertical, dentro do palacio. |
| `DIAGONAL_1_IN_PALACE` | Uma casa na diagonal, dentro do palacio. |
| `DIAGONAL_2_ON_HOME_SIDE` | Duas casas na diagonal, no lado de origem e com o ponto intermediario livre. |
| `L_SHAPE` | Movimento em L, com a casa intermediaria da perna longa livre. |
| `ORTHOGONAL` | Qualquer distancia horizontal ou vertical, com o caminho bloqueado por qualquer peca intermediaria. |
| `FORWARD_1_SIDEWAYS_AFTER_RIVER` | Um passo para frente; depois de cruzar o rio, tambem um passo para os lados. |

A captura normal usa `OPPONENT_ONLY`. `CANNON_REQUIRES_ONE_SCREEN` habilita a captura do canhao com exatamente uma peca entre ele e o alvo. As regras globais `PATH_MUST_BE_CLEAR` e `GENERAL_MUST_STAY_SAFE` sao obrigatorias na configuracao atual. O JSON pode alterar as estrategias registradas, mas nao pode inventar uma estrategia ou um tipo de peca novo.

Em jogos genericos, regras especiais podem ser atribuidas somente a uma definicao de peca. Por exemplo, para uma peca ortogonal que captura como canhao, use `"captureRule": ["CANNON_REQUIRES_ONE_SCREEN"]` dentro da definicao em `pieces`; as outras pecas continuam usando a regra global. Essa regra especial verifica alinhamento, alvo adversario e a quantidade de pecas intermediarias, sem depender do nome da peca.

## Abrir e testar a configuracao

* Na GUI, use **Menu de jogos**; arquivos novos salvos em `games/` aparecem na lista.
* No terminal, escolha o arquivo no menu ou execute `Main games/meu-alinhamento.json`.
* Erros de sintaxe JSON, campos obrigatorios ausentes, dimensoes invalidas e identificadores desconhecidos sao rejeitados antes de criar a partida.

Para criar um comportamento que nao aparece neste tutorial, primeiro sera necessario implementar e registrar a nova regra ou condicao no Java. Depois disso, ela podera ser selecionada por JSON.
