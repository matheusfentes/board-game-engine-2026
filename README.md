# Motor Genérico de Jogos de Tabuleiro (Java)

Engine orientada a objetos para execução de jogos de tabuleiro configuráveis via JSON, com interface gráfica em Swing e modo terminal. A arquitetura separa o núcleo de validação de estado e regras atômicas polimórficas (registries) das definições declarativas de cada jogo.

## Arquitetura do Projeto

* `src/base/` — Contratos e motores de jogo (`Game`, `LineGame`, `XiangqiGame`, `TrilhaGame`).
* `src/config/` — Carregamento, validação e catálogo dinâmico de arquivos JSON (`GameLoader`, `GameConfig`, `GameCatalog`).
* `src/controller/` — Gerenciamento de sessão e ponte entre regras e UI (`GameManagement`, `SwingGameSession`, `TrilhaSession`).
* `src/engine/` — Ponto de entrada da aplicação em modo texto (`Engine`).
* `src/pieces/` — Hierarquia de peças e fábrica polimórfica (`Piece`, `PieceFactoryRegistry` e peças específicas do Xiangqi).
* `src/rules/` — Registries extensíveis de movimento (`MovementRuleRegistry`), captura (`CaptureRuleRegistry`), condição de vitória (`WinConditionRegistry`) e empate (`DrawConditionRegistry`).
* `src/table/` — Representação matricial do tabuleiro, coordenadas e verificação de regras (`Board`, `RuleSet`, `Coordinates`, `Player`, `BoardPrinter`).
* `src/ui/` — Interface gráfica desktop (`SwingBoardApp`).
* `games/` — Arquivos JSON dos jogos configurados.
* `docs/opcoes-json.md` — Guia de referência dos identificadores suportados no JSON.

## Jogos Disponíveis (`games/`)

* `jogo-da-velha.json` — Alinhamento 3x3 tradicional (`ALIGNMENT`).
* `conecte-4.json` — Queda por coluna em grade 6x7 (`DROP`, `CONNECT_N`).
* `gomoku.json` — Alinhamento de 5 peças em grade 15x15.
* `trilha.json` — Fase de colocação, movimentação adjacente, voo com 3 peças e formação de moinhos.
* `xiangqi.json` — Xadrez Chinês completo com palácio, rio, canhão com tela, xeque e xeque-mate.
* `breakthrough.json` — Avanço direcional com vitória por eliminação ou bloqueio.
* `damas-6x6.json` — Tabuleiro 6x6 com movimento diagonal frontal (`FORWARD_DIAGONAL_1`), captura múltipla em cadeia (`JUMP_OVER_CHAIN`) e vitória por eliminação ou bloqueio.
* `mini-xadrez.json` — Tabuleiro 5x5 com peças heterogêneas (`KING_1`, `ORTHOGONAL`, `DIAGONAL`, `FORWARD_1`) e vitória por regicídio (`CAPTURE_ROYAL`).

## Regras Polimórficas Suportadas no JSON

* **Movimento (`movementRule`)** — `ANY_EMPTY`, `ADJACENT`, `ORTHOGONAL`, `ORTHOGONAL_1`, `DIAGONAL`, `DIAGONAL_1`, `KING_1`, `FORWARD_1`, `FORWARD_DIAGONAL_1`, `FLY_WITH_3_PIECES`, `GENERAL_MUST_STAY_SAFE`.
* **Captura (`captureRule`)** — `NONE`, `OPPONENT_ONLY`, `JUMP_OVER`, `JUMP_OVER_CHAIN`, `CANNON_REQUIRES_ONE_SCREEN`.
* **Vitória (`winCondition`)** — `ALIGNMENT`, `CONNECT_N`, `ELIMINATION`, `CAPTURE_ROYAL`, `CHECKMATE_OR_STALEMATE`, `REDUCE_OPPONENT_TO_2_OR_BLOCK`.
* **Empate (`drawCondition`)** — `BOARD_FULL`, `NO_CAPTURE_FOR_TURNS_AT_THRESHOLD`, `INSUFFICIENT_ATTACKING_PIECES`.

## Como Compilar e Executar

O projeto utiliza a biblioteca `Gson` para desserialização dos arquivos JSON. Localize o `.jar` do Gson no diretório `lib/` ou no cache local do Maven (`~/.m2`) e compile para a pasta `out/`.

### Interface Gráfica (Swing)

```bash
GSON_JAR=$(find lib ~/.m2/repository/com/google/code/gson/gson -name "*.jar" 2>/dev/null | head -n 1) && rm -rf out && mkdir out && javac -encoding UTF-8 -cp "$GSON_JAR" -d out $(find src -name "*.java") && java -cp "out:$GSON_JAR" ui.SwingBoardApp

```

### Modo Terminal (CLI)

```bash
GSON_JAR=$(find lib ~/.m2/repository/com/google/code/gson/gson -name "*.jar" 2>/dev/null | head -n 1) && rm -rf out && mkdir out && javac -encoding UTF-8 -cp "$GSON_JAR" -d out $(find src -name "*.java") && java -cp "out:$GSON_JAR" engine.Engine

```