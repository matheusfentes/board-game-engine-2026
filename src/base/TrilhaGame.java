package base;

import config.GameConfig;
import controller.TrilhaSession;
import java.util.Scanner;
import table.Player;
import ui.terminal.BoardPrinter;

/**
 * Interface de terminal da Trilha; delega regras e fases a sessao compartilhada.
 */
public class TrilhaGame implements Game {
    private final GameConfig config;

    /**
     * Cria o adaptador de terminal da Trilha para a configuracao informada.
     */
    public TrilhaGame(GameConfig config) { this.config=config; }

    /** {@inheritDoc} */
    @Override
    public void start(Scanner scanner) {
        System.out.println("Bem-vindo ao jogo de Trilha!");
        Player first=new Player(readName(scanner,"X"),1,config.players.symbols.get(0));
        Player second=new Player(readName(scanner,"O"),2,config.players.symbols.get(1));
        TrilhaSession session=new TrilhaSession(config,new Player[]{first,second});

      while (!session.isOver()) {
            BoardPrinter.printConfigured(config.board.type, session.getBoard());
            System.out.println("Turno de "+session.getActivePlayer().getPlayerName()+" ("+session.getActivePlayer().getColor()+")");
            String result;
          if (session.isCapturePending()) {
                int[] target=readPosition(scanner,"Ponto da peca que deseja remover (ex.: d4): ");
                result=session.capture(target[0],target[1]);
            } else if (session.isPlacing()) {
                System.out.println("Pecas restantes para colocar: "+session.getPiecesRemainingToPlace());
                int[] destination=readPosition(scanner,"Escolha um ponto vazio (ex.: a1): ");
                result=session.place(destination[0],destination[1]);
            } else {
                int[] origin=readPosition(scanner,"Escolha a peca de origem (ex.: a1): ");
                int[] destination=readPosition(scanner,"Escolha o ponto de destino (ex.: a4): ");
                result=session.move(origin[0],origin[1],destination[0],destination[1]);
            }
            if (!result.isEmpty()) System.out.println(result);
        }
        BoardPrinter.printConfigured(config.board.type, session.getBoard());
        System.out.println(session.getStatus());
    }

    /**
     * Le o nome do participante ou usa o simbolo como nome padrao.
     */
    private String readName(Scanner scanner,String symbol) {
        System.out.print("Nome do jogador "+symbol+": ");
        String name=scanner.nextLine().trim();
        return name.isEmpty()?"Jogador "+symbol:name;
    }

    /**
     * Le uma coordenada da Trilha no terminal.
     */
    private int[] readPosition(Scanner scanner,String prompt) {
      while (true) {
            System.out.print(prompt);
            String input=scanner.nextLine().trim().toLowerCase();
            if (input.length()==2&&input.charAt(0)>='a'&&input.charAt(0)<='g'
                    &&input.charAt(1)>='1'&&input.charAt(1)<='7')
                return new int[]{input.charAt(0)-'a',input.charAt(1)-'1'};
            System.out.println("Formato invalido. Use linha a-g e coluna 1-7 (ex.: a1).");
        }
    }
}
