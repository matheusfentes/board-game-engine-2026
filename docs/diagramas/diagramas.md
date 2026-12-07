# Diagrama de classes — Board Game Engine

O diagrama abaixo resume os principais contratos e dependências da Engine. As regras individuais são cadastradas nos registries e podem ser selecionadas pelos arquivos JSON.

```mermaid
classDiagram
    direction TB

    class Main
    class GameCatalog
    class GameLoader
    class GameConfig
    class Engine

    class Game {
        <<interface>>
        +start(Scanner)
    }
    class LineGame
    class LineGameSession {
        +play(row, column)
        +move(fromRow, fromColumn, toRow, toColumn)
        +status()
    }
    class LineGameMoveService {
        +isLegalDestination(fromRow, fromColumn, toRow, toColumn)
        +move(fromRow, fromColumn, toRow, toColumn)
    }
    class LineGamePieceRules
    class LineGameRoyalSafety
    class AbstractGameSession {
        <<abstract>>
        #config
        #board
        +rows()
        +columns()
        #activeParticipant()
        #advanceParticipant()
    }
    class TrilhaGame
    class TrilhaSession {
        +place(row, column)
        +move(fromRow, fromColumn, toRow, toColumn)
        +capture(row, column)
        +status()
    }
    class TrilhaPhase
    class TrilhaOutcome
    class XiangqiGame
    class XiangqiManagement {
        +tryMove(fromRow, fromColumn, toRow, toColumn)
        +isGameOver()
    }
    class XiangqiBoardFactory
    class XiangqiRules
    class TrilhaRules
    class BoardGeometry
    class BoardPrinter

    class Board
    class Piece
    class General
    class Guard
    class Elephant
    class Horse
    class Tower
    class Cannon
    class Pawn
    class Player
    class PieceFactoryRegistry

    class MovementRule {
        <<interface>>
        +allows(piece, row, column, board) boolean
    }
    class CaptureRule {
        <<interface>>
        +allows(attacker, row, column, board) boolean
    }
    class WinCondition {
        <<interface>>
        +isSatisfied(board, player, parameter) boolean
    }
    class DrawCondition {
        <<interface>>
        +isSatisfied(board, turnsWithoutCapture, threshold) boolean
    }
    class MovementRuleRegistry
    class CaptureRuleRegistry
    class WinConditionRegistry
    class DrawConditionRegistry

    class SwingBoardApp
    class SwingGameSession
    class BoardView

    Game <|.. LineGame
    Game <|.. TrilhaGame
    Game <|.. XiangqiGame

    Main ..> GameCatalog : abre menu
    Main ..> GameLoader : carrega JSON
    Main ..> Engine : inicia partida
    Main ..> SwingBoardApp : abre GUI
    GameLoader ..> GameConfig : desserializa e valida
    Engine ..> GameConfig : seleciona implementação
    Engine ..> Game : cria pela fábrica registrada

    LineGame ..> LineGameSession : cria sessões
    AbstractGameSession <|-- LineGameSession
    AbstractGameSession <|-- TrilhaSession
    AbstractGameSession <|-- XiangqiManagement
    AbstractGameSession *-- Board : estado compartilhado
    LineGameSession *-- LineGameMoveService : delega jogadas
    LineGameMoveService *-- LineGamePieceRules : regras das peças
    LineGameMoveService *-- LineGameRoyalSafety : proteção do Rei
    LineGameMoveService ..> Board : consulta e altera
    TrilhaGame ..> TrilhaSession : controla partida
    TrilhaSession *-- TrilhaPhase : fase e captura pendente
    TrilhaSession *-- TrilhaOutcome : vitória e empate
    TrilhaRules ..> Board : valida estado
    XiangqiGame ..> XiangqiManagement : controla turnos
    XiangqiGame ..> XiangqiBoardFactory : cria posição inicial
    XiangqiRules ..> Board : valida estado
    XiangqiBoardFactory ..> Board : popula peças
    XiangqiGame ..> BoardPrinter : apresenta o tabuleiro

    Board o-- Piece : casas ocupadas
    Piece <|-- General
    Piece <|-- Guard
    Piece <|-- Elephant
    Piece <|-- Horse
    Piece <|-- Tower
    Piece <|-- Cannon
    Piece <|-- Pawn
    Board --> Player : participantes
    Piece --> Player : dono
    PieceFactoryRegistry ..> Piece : cria peças
    LineGamePieceRules ..> Board : consulta estado
    LineGameRoyalSafety ..> Board : simula jogadas
    TrilhaSession ..> TrilhaRules : valida regras
    XiangqiManagement ..> XiangqiRules : valida regras
    TrilhaGame ..> BoardPrinter : apresenta o tabuleiro
    BoardGeometry ..> Board : consulta casas

    MovementRuleRegistry ..> MovementRule : seleciona estratégia
    CaptureRuleRegistry ..> CaptureRule : seleciona estratégia
    WinConditionRegistry ..> WinCondition : seleciona condição
    DrawConditionRegistry ..> DrawCondition : seleciona condição
    GameConfig ..> MovementRuleRegistry : valida identificadores
    GameConfig ..> CaptureRuleRegistry : valida identificadores
    GameConfig ..> WinConditionRegistry : valida identificadores
    GameConfig ..> DrawConditionRegistry : valida identificadores

    SwingBoardApp --> SwingGameSession : recebe ações e estado
    SwingBoardApp *-- BoardView : apresenta tabuleiro
    BoardView --> SwingGameSession : consulta casas e jogadas
    SwingGameSession ..> LineGameSession
    SwingGameSession ..> TrilhaSession
    SwingGameSession ..> XiangqiManagement
```

`table.Board` cuida apenas do estado e das mutações básicas. `TrilhaRules` e `XiangqiRules` validam regras próprias de cada jogo; `BoardGeometry` reúne consultas geométricas compartilhadas. `controller.AbstractGameSession` centraliza tabuleiro, participantes e turno. `LineGameSession` coordena a partida; `LineGameMoveService` executa jogadas e delega perfis de peças e segurança do Rei. `TrilhaSession` delega o estado das fases a `TrilhaPhase` e o resultado a `TrilhaOutcome`. Os registries guardam implementações das interfaces de regra; o JSON seleciona seus identificadores, mas não implementa algoritmos novos.

## Como visualizar no VS Code

1. Abra este arquivo no editor.
2. Pressione **Ctrl+Shift+V** para abrir a prévia Markdown.
3. Se a sua versão do VS Code não renderizar Mermaid, atualize o VS Code ou instale uma extensão de prévia Markdown com suporte a Mermaid.

Para atualizar o diagrama, edite as classes e relações no bloco `mermaid` acima e confira a prévia antes de salvar.