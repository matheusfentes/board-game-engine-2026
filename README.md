# Board Game Engine

Engine de jogos de tabuleiro em Java 17+, configurável por JSON. Inclui modo terminal, interface gráfica Swing e regras registradas para jogos de alinhamento, movimentação e captura. O campo `board.type` seleciona a geometria: `SQUARE_GRID` para grades ou `MILL_BOARD` para o tabuleiro clássico de pontos e conexões 7×7, que também pode ser usado por jogos genéricos de alinhamento.

O JSON combina comportamentos já implementados; regras ou algoritmos novos ainda precisam ser registrados no código Java. Consulte [docs/opcoes-json.md](docs/opcoes-json.md) para os campos e identificadores suportados.

## Requisitos

- JDK 17 ou superior (`java` e `javac` no `PATH`).
- O Gson 2.11.0 já está incluído em `lib/gson-2.11.0.jar`; Maven não é necessário para compilar.
- Bash em Linux/macOS para os comandos Bash, ou PowerShell no Windows.

Execute os comandos abaixo a partir da raiz do repositório.

## Compilar

### Bash (Linux/macOS)

```bash
set -eu
GSON_JAR="lib/gson-2.11.0.jar"
test -f "$GSON_JAR"
rm -rf out
mkdir -p out
find src -type f -name '*.java' -print0 |
  xargs -0 javac --release 17 -encoding UTF-8 -cp "$GSON_JAR" -d out
```

### PowerShell (Windows)

```powershell
$ErrorActionPreference = 'Stop'
$GsonJar = (Resolve-Path '.\lib\gson-2.11.0.jar').Path
$Sources = @(Get-ChildItem .\src -Recurse -Filter *.java | ForEach-Object { $_.FullName })
if ($Sources.Count -eq 0) { throw 'Nenhum arquivo Java encontrado em src.' }
if (Test-Path .\out) { Remove-Item .\out -Recurse -Force }
New-Item -ItemType Directory -Path .\out | Out-Null
& javac --release 17 -encoding UTF-8 -cp $GsonJar -d .\out $Sources
if ($LASTEXITCODE -ne 0) { throw 'Falha ao compilar o projeto.' }
```

Os comandos removem e recriam apenas a pasta `out`, evitando que classes antigas sejam executadas.

## Executar

### Bash (Linux/macOS)

```bash
# Menu de jogos no terminal
java -cp "out:lib/gson-2.11.0.jar" Main

# Abrir um jogo diretamente no terminal
java -cp "out:lib/gson-2.11.0.jar" Main games/xiangqi.json

# Abrir a interface gráfica
java -cp "out:lib/gson-2.11.0.jar" Main --gui
```

### PowerShell (Windows)

Para exibir corretamente os símbolos chineses do Xiangqi no terminal, ative UTF-8
na mesma janela do PowerShell antes de executar. No Windows PowerShell, configure
também a codificação .NET usada para entrada e saída:

```powershell
chcp 65001 > $null
$Utf8Encoding = [System.Text.UTF8Encoding]::new()
[Console]::InputEncoding = $Utf8Encoding
[Console]::OutputEncoding = $Utf8Encoding
$OutputEncoding = $Utf8Encoding
```

O programa já lê e escreve os arquivos em UTF-8. Se os símbolos aparecerem como
quadrados ou espaços, use uma fonte de terminal com suporte a caracteres CJK.

Execute na mesma janela em que compilou, para reutilizar `$GsonJar`:

```powershell
# Menu de jogos no terminal
java -cp ".\out;$GsonJar" Main

# Abrir um jogo diretamente no terminal
java -cp ".\out;$GsonJar" Main .\games\xiangqi.json

# Abrir a interface gráfica
java -cp ".\out;$GsonJar" Main --gui
```

Para iniciar a GUI diretamente, também é possível executar `java -cp ".\out;$GsonJar" ui.swing.SwingBoardApp`.

## Jogos incluídos

Os arquivos JSON em `games/` são detectados pelo menu:

| Arquivo | Descrição |
|---|---|
| `jogo-da-velha.json` | Alinhamento em grade 3×3. |
| `connect-four.json` | Connect Four com queda por coluna. |
| `mini-connect.json` | Variante compacta de alinhamento com queda. |
| `line-connect-4x6.json` | Alinhamento em grade 4×6. |
| `damas-6x6.json` | Damas em grade 6×6, com captura em cadeia e promoção configurada. |
| `mini-xadrez.json` | Variante de xadrez em grade 5×5 com movimentos e objetivo configurados. |
| `xadrez-8x8.json` | Exemplo de configuração de jogo em grade 8×8. |
| `trilha.json`, `trilha-captura-livre.json` | Trilha com proteção de peças variável por configuração. |
| `xiangqi.json` | Xiangqi com palácio, rio, canhão, segurança do General e xeque-mate. |
| `vingadores.json` | Vingadores em grade 10×10 com regras de movimento e xeque-mate configuradas. |

## Organização do código

| Pacote | Responsabilidade |
|---|---|
| `config` | Desserialização, validação e catálogo de arquivos JSON. |
| `engine`, `base` | Registro de fábricas e motores de partida. |
| `table`, `pieces` | Estado genérico do tabuleiro, jogadores, coordenadas e peças. |
| `rules` | Regras específicas da Trilha e do Xiangqi, geometria compartilhada e estratégias registradas. |
| `controller` | Estado da partida e integração dos controladores com a GUI. |
| `ui.terminal` | Renderização do tabuleiro e menu de terminal. |
| `ui.swing` | Interface gráfica Swing e seus componentes visuais. |
| `exception` | Exceções de configuração e posição inválidas. |

`table.Board` mantém apenas as casas e os participantes; as regras ficam em `TrilhaRules`, `XiangqiRules` e nos registries. `base.LineGame` é o adaptador de terminal para jogos genéricos em grade. `controller.AbstractGameSession` reúne o estado compartilhado de tabuleiro, participantes e turno; `LineGameSession` coordena turnos e resultados, e `LineGameMoveService` coordena as jogadas delegando perfis de peças e segurança do Rei a serviços próprios. `TrilhaSession` coordena a partida delegando fases a `TrilhaPhase` e resultados a `TrilhaOutcome`. `XiangqiSession` e `LineGameSession` usam `TurnClock` para aplicar o tempo configurado por jogador; a GUI atualiza o relógio enquanto a partida está aberta. `SwingGameSessionAdapter` traduz os eventos da interface para os controladores; as telas Swing ficam em `ui.swing` e as telas de terminal em `ui.terminal`.

## Documentação e estado do projeto

- [Tutorial e opções de configuração JSON](docs/opcoes-json.md)
- [Diagrama geral da Engine](docs/diagramas/diagramas.md)
- [Diagramas anteriores do Xiangqi](docs/diagramas/)

O diagrama geral é uma visão resumida das classes principais; os PDFs antigos continuam focados no Xiangqi. Também não há uma suíte de testes automatizados configurada no repositório. Antes da entrega, compile o projeto e demonstre ao menos uma partida por interface e um JSON variante.

## Declaração de uso de IA

 Ferramentas de IA foram utilizadas como apoio durante o desenvolvimento, especialmente para revisar, investigar erros e atualizar a documentação. As sugestões foram avaliadas e adaptadas pelo autor, que permanece responsável pelas decisões e pelo conteúdo final do projeto.
