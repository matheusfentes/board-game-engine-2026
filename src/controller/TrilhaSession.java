package controller;

import config.GameConfig;
import pieces.Piece;
import table.Board;
import table.Player;
import table.RuleSet;

/**
 * Controla fases, turnos, capturas e resultado da Trilha em todas as interfaces.
 */
public final class TrilhaSession {
    private final GameConfig config;
    private final Player[] players;
    private final Board board;
    private final int[] placed;
    private int currentPlayerIndex;
    private int noCaptureTurns;
    private boolean capturePending;
    private String drawMessage;

    /**
     * Cria uma sessão da Trilha com os participantes e o primeiro turno configurados.
     */
    public TrilhaSession(GameConfig config, Player[] players) {
        this.config=config;
        this.players=players.clone();
        this.board=new Board(players[0],players[1],new RuleSet(config),config);
        this.placed=new int[players.length];
        for (int i=0;i<players.length;i++)
            if (players[i].getColor().equalsIgnoreCase(config.turn.firstPlayer)) currentPlayerIndex=i;
    }

    /**
     * Retorna o tabuleiro associado a sessão.
     */
    public Board board() { return board; }
    /**
     * Retorna o participante que possui o turno atual.
     */
    public Player activePlayer() { return players[currentPlayerIndex]; }
    /**
     * Retorna o adversário do participante ativo.
     */
    public Player opponent() { return players[1-currentPlayerIndex]; }
    /**
     * Informa se o participante ativo ainda esta colocando peças.
     */
    public boolean isPlacing() { return placed[currentPlayerIndex]<config.pieces.get(0).quantity; }
    /**
     * Retorna quantas peças faltam ao participante ativo nesta fase.
     */
    public int piecesRemainingToPlace() { return config.pieces.get(0).quantity-placed[currentPlayerIndex]; }
    /**
     * Informa se uma trilha formada aguarda captura adversaria.
     */
    public boolean isCapturePending() { return capturePending; }
    /**
     * Calcula se a partida terminou e retorna o resultado, se houver.
     */
    public boolean isOver() { return terminalStatus()!=null; }

    /**
     * Retorna uma mensagem sobre a fase ou o resultado atual da partida.
     */
    public String status() {
        String terminal=terminalStatus();
        if (terminal!=null) return terminal;
        if (capturePending) return "Trilha formada: selecione uma peça adversária para capturar.";
        if (isPlacing()) return "Colocação — turno de "+activePlayer().getPlayerName()+". Escolha uma casa vazia.";
        return "Movimento — turno de "+activePlayer().getPlayerName()+". Selecione uma peça.";
    }

    /**
     * Valida e executa a colocacao de uma peça da Trilha.
     *
     * @param row linha do ponto escolhido, iniciada em zero
     * @param column coluna do ponto escolhido, iniciada em zero
     * @return texto vazio em caso de sucesso ou mensagem de validação
     */
    public String place(int row,int column) {
        if (isOver()) return "A partida já terminou.";
        if (!isPlacing()) return "A fase de colocação já terminou.";
        Player active=activePlayer(), opponent=opponent();
        if (!board.placeTrilhaPiece(active,row,column)) return "Ponto inválido ou ocupado. Tente novamente.";
        placed[currentPlayerIndex]++;
        afterAction(row,column,active,opponent);
        return "";
    }

    /**
     * Valida e executa o movimento de uma peça da Trilha.
     *
     * @param originRow linha da peça selecionada
     * @param originColumn coluna da peça selecionada
     * @param destinationRow linha do destino
     * @param destinationColumn coluna do destino
     * @return texto vazio em caso de sucesso ou mensagem de validação
     */
    public String move(int originRow,int originColumn,int destinationRow,int destinationColumn) {
        if (isOver()) return "A partida já terminou.";
        if (capturePending) return "Resolva a captura pendente antes de mover.";
        if (isPlacing()) return "Coloque todas as peças antes de iniciar os movimentos.";
        Piece source=board.getPiece(originRow,originColumn);
        if (source==null||source.getPlayer().getPlayerCode()!=activePlayer().getPlayerCode())
            return "Selecione uma peça sua.";
        if (!board.movePiece(originRow,originColumn,destinationRow,destinationColumn))
            return "Movimento inválido. Escolha um ponto vazio adjacente ou use o voo quando permitido.";
        afterAction(destinationRow,destinationColumn,activePlayer(),opponent());
        return "";
    }

    /**
     * Valida e conclui uma captura pendente da Trilha.
     *
     * @param row linha da peça adversaria escolhida
     * @param column coluna da peça adversaria escolhida
     * @return texto vazio em caso de sucesso ou mensagem de validação
     */
    public String capture(int row,int column) {
        if (!capturePending) return "Não há captura pendente.";
        Piece target=board.getPiece(row,column);
        if (!board.getRuleSet().canCaptureTrilhaPiece(board,target,activePlayer().getColor()))
            return "Escolha uma peça adversária que possa ser capturada.";
        board.removePiece(row,column);
        capturePending=false;
        finishTurn(true);
        return "";
    }

    /**
     * Verifica se a acao formou trilha e decide se ha captura pendente.
     */
    private void afterAction(int row,int column,Player active,Player opponent) {
        boolean formedMill=board.getRuleSet().isTrilhaMill(board,row,column,active.getColor());
      if (formedMill&&board.getRuleSet().usesCaptureRule("AFTER_MILL")&&board.countPieces(opponent)>0) {
            capturePending=true;
            return;
        }
        finishTurn(false);
    }

    /**
     * Atualiza turnos sem captura e alterna o jogador.
     */
    private void finishTurn(boolean captured) {
        int threshold=config.rules.winCondition.quantity;
      if (!captured&&board.countPieces(players[0])==threshold&&board.countPieces(players[1])==threshold) {
            noCaptureTurns++;
            if (noCaptureTurns>=config.rules.drawCondition.turns)
                drawMessage="EMPATE: sem captura por "+noCaptureTurns+" turnos com "+threshold+" peças restantes por jogador.";
        } else noCaptureTurns=0;
        currentPlayerIndex=1-currentPlayerIndex;
    }

    /**
     * Calcula se a partida terminou e retorna o resultado, se houver.
     */
    private String terminalStatus() {
        if (drawMessage!=null) return drawMessage;
        if (capturePending||isPlacing()) return null;
        Player active=activePlayer(), opponent=opponent();
        if (board.countPieces(active)<config.rules.winCondition.quantity)
            return "VITÓRIA: "+opponent.getPlayerName()+" (menos peças que o limite).";
        if (config.rules.additionalWinCondition!=null
                && "OPPONENT_HAS_NO_LEGAL_MOVE".equals(config.rules.additionalWinCondition.type)
                && !board.hasAnyTrilhaLegalMove(active))
            return "VITÓRIA: "+opponent.getPlayerName()+" (adversário sem jogadas legais).";
        return null;
    }
}
