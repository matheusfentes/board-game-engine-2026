package rules.movement;

import java.util.*;
import pieces.Cannon;
import pieces.Piece;
import table.Board;
import table.RuleSet;

/**
 * Registro das estrategias de movimento selecionaveis nos arquivos JSON.
 */
public final class MovementRuleRegistry {
    private static final Map<String, MovementRule> RULES = new LinkedHashMap<>();
    static {
        register("ORTHOGONAL_1_IN_PALACE", (p,r,c,b) -> {
            int dr=Math.abs(r-p.getCoordinateX()), dc=Math.abs(c-p.getCoordinateY());
            return dr+dc==1 && c>=3 && c<=5 && (p.getPlayer().getColor().equalsIgnoreCase("Red") ? r>=7&&r<=9 : r>=0&&r<=2);
        });
        register("DIAGONAL_1_IN_PALACE", (p,r,c,b) -> {
            int dr=Math.abs(r-p.getCoordinateX()), dc=Math.abs(c-p.getCoordinateY());
            return dr==1&&dc==1&&c>=3&&c<=5&&(p.getPlayer().getColor().equalsIgnoreCase("Red")?r>=7&&r<=9:r>=0&&r<=2);
        });
        register("DIAGONAL_2_ON_HOME_SIDE", (p,r,c,b) -> {
            if (Math.abs(r-p.getCoordinateX())!=2 || Math.abs(c-p.getCoordinateY())!=2 || RuleSet.hasCrossedRiver(r,p.getPlayer().getColor())) return false;
            return b.getPiece((r+p.getCoordinateX())/2,(c+p.getCoordinateY())/2)==null;
        });
        register("L_SHAPE", (p,r,c,b) -> {
            int dr=Math.abs(r-p.getCoordinateX()), dc=Math.abs(c-p.getCoordinateY());
            if (!((dr==2&&dc==1)||(dr==1&&dc==2))) return false;
            int blockR=p.getCoordinateX(), blockC=p.getCoordinateY();
            if (dr==2) blockR+=(r-p.getCoordinateX())/2; else blockC+=(c-p.getCoordinateY())/2;
            return b.getPiece(blockR,blockC)==null;
        });
        register("ORTHOGONAL", (p,r,c,b) -> {
            if ((r!=p.getCoordinateX()&&c!=p.getCoordinateY()) || (r==p.getCoordinateX()&&c==p.getCoordinateY())) return false;
            boolean cannonCapture=p instanceof Cannon && b.getPiece(r,c)!=null && p.getRestriction().usesCaptureRule("CANNON_REQUIRES_ONE_SCREEN");
            return cannonCapture || !p.getRestriction().usesMovementRule("PATH_MUST_BE_CLEAR")
                    || RuleSet.countObstacles(p.getCoordinateX(),p.getCoordinateY(),r,c,b)==0;
        });
        register("FORWARD_1_SIDEWAYS_AFTER_RIVER", (p,r,c,b) -> {
            String side=p.getPlayer().getColor();
            boolean forward=c==p.getCoordinateY() && (side.equalsIgnoreCase("Red")?r==p.getCoordinateX()-1:r==p.getCoordinateX()+1);
            boolean sideways=r==p.getCoordinateX()&&Math.abs(c-p.getCoordinateY())==1&&RuleSet.hasCrossedRiver(p.getCoordinateX(),side);
            return forward||sideways;
        });
        register("ORTHOGONAL_1", (p,r,c,b) -> {
            int dr=Math.abs(r-p.getCoordinateX()), dc=Math.abs(c-p.getCoordinateY());
            return dr+dc==1;
        });
        register("DIAGONAL_1", (p,r,c,b) -> {
            int dr=Math.abs(r-p.getCoordinateX()), dc=Math.abs(c-p.getCoordinateY());
            return dr==1 && dc==1;
        });
        register("KING_1", (p,r,c,b) -> {
            int dr=Math.abs(r-p.getCoordinateX()), dc=Math.abs(c-p.getCoordinateY());
            return (dr>0 || dc>0) && dr<=1 && dc<=1;
        });
        register("DIAGONAL", (p,r,c,b) -> {
            int r0=p.getCoordinateX(), c0=p.getCoordinateY();
            int dr=Math.abs(r-r0), dc=Math.abs(c-c0);
            if (dr==0 || dr!=dc) return false;
            int stepR=Integer.compare(r,r0), stepC=Integer.compare(c,c0);
            for (int curR=r0+stepR, curC=c0+stepC; curR!=r; curR+=stepR, curC+=stepC) {
                if (b.getPiece(curR,curC)!=null) return false;
            }
            return true;
});
            register("FORWARD_1", (p,r,c,b) -> {
            int dir = p.getPlayer().getPlayerCode() == 1 ? 1 : -1;
            return r == p.getCoordinateX() + dir && c == p.getCoordinateY();
        });
        register("FORWARD_DIAGONAL_1", (p,r,c,b) -> {
            int dir = p.getPlayer().getPlayerCode() == 1 ? 1 : -1;
            return r == p.getCoordinateX() + dir && Math.abs(c - p.getCoordinateY()) == 1;
        });
    }

    /**
     * Impede instanciacao direta do registro de regras de movimento.
     */
    private MovementRuleRegistry() { }
    /**
     * Registra uma fabrica ou estrategia pelo identificador usado na configuracao.
     */
    public static void register(String id, MovementRule rule) {
        RULES.put(Objects.requireNonNull(id).toUpperCase(Locale.ROOT), Objects.requireNonNull(rule));
    }
    /**
     * Informa se existe uma regra de movimento com o identificador indicado.
     */
    public static boolean supports(String id) { return id != null && RULES.containsKey(id.toUpperCase(Locale.ROOT)); }
    /**
     * Consulta a estrategia registrada para validar um movimento.
     */
    public static boolean allows(String id, Piece piece, int row, int column, Board board) {
        MovementRule rule=RULES.get(id.toUpperCase(Locale.ROOT));
        return rule!=null && rule.allows(piece,row,column,board);
    }
    /**
     * Retorna os identificadores registrados em uma colecao somente para leitura.
     */
    public static Set<String> identifiers() { return Collections.unmodifiableSet(RULES.keySet()); }
}