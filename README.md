# Board Game Engine

Engine de jogos de tabuleiro em Java. O arquivo JSON escolhe um modo de jogo e configura as opções que esse modo suporta. A execução pode ser feita pelo terminal ou pela interface gráfica Swing.

## Requisitos

- JDK 17 ou superior.
- Gson 2.11.0. O projeto inclui `lib/gson-2.11.0.jar`; o Maven também pode resolver a dependência declarada em `pom.xml`.

## Compilar no PowerShell

Na raiz do projeto:

```powershell
if (Test-Path .\out) { Remove-Item .\out -Recurse -Force }
$sources = Get-ChildItem .\src -Recurse -Filter *.java | ForEach-Object { $_.FullName }
New-Item -ItemType Directory -Force out | Out-Null
javac -encoding UTF-8 -cp "lib\gson-2.11.0.jar" -d out $sources
```

Compile novamente depois de atualizar os fontes. Isso evita executar classes antigas que possam existir em `out` ou `target/classes`. Com Maven instalado, `mvn package` compila o projeto e resolve Gson.

Para gerar a referência navegável dos Javadocs com Maven:

```powershell
mvn javadoc:javadoc
```

Os arquivos são gerados em `target/site/apidocs`.

## Executar no terminal

Para que acentos e símbolos do Xiangqi sejam exibidos corretamente no PowerShell, configure a sessão para UTF-8:

```powershell
[Console]::InputEncoding = [System.Text.UTF8Encoding]::new()
[Console]::OutputEncoding = [System.Text.UTF8Encoding]::new()
chcp 65001
java -cp "out;lib\gson-2.11.0.jar" Main
```

Sem argumentos, o terminal lista todos os JSONs da pasta `games/`, aceita a escolha pelo número e retorna ao menu quando a partida termina. Para iniciar diretamente uma configuração, informe seu caminho, por exemplo `Main games/xiangqi.json`.

Outras configurações incluídas:

```powershell
java -cp "out;lib\gson-2.11.0.jar" Main games/trilha.json
java -cp "out;lib\gson-2.11.0.jar" Main games/jogo-da-velha.json
java -cp "out;lib\gson-2.11.0.jar" Main games/connect-four.json
java -cp "out;lib\gson-2.11.0.jar" Main games/mini-connect.json
```

O Xiangqi usa sequências ANSI para colorir as peças; use um terminal compatível com ANSI.

## Executar a interface gráfica

```powershell
java -cp "out;lib\gson-2.11.0.jar" ui.SwingBoardApp
```

A tela inicial apresenta um botão para cada JSON encontrado em `games/`. A escolha passa pelo carregamento e pela validação antes de criar a partida. **Menu de jogos** retorna à lista, **Abrir arquivo** seleciona um JSON externo e **Nova partida** reinicia a configuração atual. A janela abre centralizada e dimensionada para a tela.

A mesma interface atende Xiangqi, Trilha e jogos `LineGame`. Cada casa mostra seu símbolo e coordenada; o status mostra a fase, o jogador atual ou o resultado. Para Xiangqi, selecione uma peça e depois o destino. Na Trilha, clique para colocar, mover ou capturar conforme a fase. Nos jogos de alinhamento, clique na casa; em jogos de queda, qualquer casa da coluna seleciona essa coluna.

Também é possível iniciar a tela por `Main`:

```powershell
java -cp "out;lib\gson-2.11.0.jar" Main --gui games/connect-four.json
```

## Como o código está organizado

```text
Main
  -> GameLoader -> GameConfig (desserialização e validação)
  -> Engine (registro de implementações) -> Game
       -> XiangqiGame -> GameManagement -> Board / RuleSet / Piece
       -> TrilhaGame -> TrilhaSession -> Board / RuleSet
       -> LineGame -> Session (estado isolado e jogadas validadas)

SwingBoardApp
  -> GameMenuPanel (catalogo e selecao de JSON)
  -> GameHeaderPanel / GameFooterPanel (acoes, turno e mensagens)
  -> BoardView -> SwingGameSession -> controladores das partidas
```

| Pacote | Responsabilidade |
|---|---|
| `config` | Lê JSON e valida campos, opções e coerência entre os dados. |
| `engine` | Seleciona o jogo a partir de um registro de fábricas. |
| `base` | Contrato comum e adaptadores de terminal para cada modo. |
| `table` | Tabuleiro, jogadores, coordenadas e regras compartilhadas. |
| `pieces` | Peças Xiangqi e registro de fábricas por tipo. |
| `rules` | Estratégias polimórficas de movimento selecionáveis pelo JSON. |
| `controller` | Estado da partida e validação independente da interface. |
| `exception` | Exceções de configuração inválida e posição inválida. |
| `ui` | Componentes Swing; apresenta estado e encaminha ações ao controlador. |

### Fluxo de uma partida

1. `Main` recebe o caminho do JSON (ou usa `games/xiangqi.json` por padrão).
2. `GameLoader` lê UTF-8, cria `GameConfig` e chama a validação. Erros são comunicados como mensagens compreensíveis.
3. `Engine` encontra a fábrica registrada pelo valor de `game` e constrói a implementação.
4. O controlador mantém o estado, confere as regras e só aplica jogadas válidas. A GUI não altera diretamente a matriz do tabuleiro.
5. Cada modo calcula seus critérios de vitória e empate e expõe o status para a interface correspondente.

### Extensão

`Engine.register` associa um identificador a uma fábrica de jogo. `MovementRuleRegistry` associa `pieces[].movementRule` a uma estratégia; `PieceFactoryRegistry` associa `pieces[].name` ao tipo Java da peça. Assim, parâmetros e combinações já implementados podem ser alterados no JSON. Regras novas exigem uma implementação Java e seu registro; um JSON não cria sozinho um algoritmo que ainda não existe.

`LineGame` permite variar dimensões, colocação e quantidade de peças consecutivas (`winCondition.quantity`) sem criar uma classe para cada variante. Os exemplos Jogo da Velha, Connect Four, Mini Connect e Line Connect 4x6 usam esse mesmo controlador.

Consulte [docs/opcoes-json.md](docs/opcoes-json.md) para a lista de campos, valores válidos e restrições por modo. Os Javadocs nos fontes explicam as responsabilidades de cada classe e método.

## Uso de ferramentas de IA

Ferramentas de IA apoiaram a exploração e revisão de soluções. A equipe permanece responsável por revisar e compreender o código final.
