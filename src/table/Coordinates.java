package table;

import exception.InvalidPositionException;

/**
 * Converte indices da grade em coordenadas alfanumericas como A1 e vice-versa.
 */
public final class Coordinates {
    /**
     * Impede instanciacao; todas as operacoes de coordenada sao estaticas.
     */
    private Coordinates() { }

    /**
     * Converte indice de coluna em letras: A, B, ..., Z, AA.
     */
    public static String columnName(int zeroBasedColumn) {
        if (zeroBasedColumn < 0) throw new InvalidPositionException("A coluna nao pode ser negativa.");
        StringBuilder name = new StringBuilder();
        for (int value = zeroBasedColumn + 1; value > 0; value = (value - 1) / 26)
            name.insert(0, (char) ('A' + (value - 1) % 26));
        return name.toString();
    }

    /**
     * Formata linha e coluna como coordenada, por exemplo A1.
     */
    public static String format(int zeroBasedRow, int zeroBasedColumn) {
        if (zeroBasedRow < 0) throw new InvalidPositionException("A linha nao pode ser negativa.");
        return columnName(zeroBasedColumn) + (zeroBasedRow + 1);
    }

    /**
     * Converte letras de coluna em indice; retorna -1 para texto invalido.
     */
    public static int parseColumn(String value) {
        if (value == null || value.isBlank()) return -1;
        long result = 0;
        for (int i=0;i<value.length();i++) {
            char letter=Character.toUpperCase(value.charAt(i));
            if (letter<'A'||letter>'Z') return -1;
            result=result*26+(letter-'A'+1);
            if (result>Integer.MAX_VALUE) return -1;
        }
        return (int)result-1;
    }

    /**
     * Converte uma coordenada como A1 em indices; retorna nulo se invalida.
     */
    public static int[] parse(String value) {
        if (value == null) return null;
        String text=value.trim();
        int split=0;
        while (split<text.length()&&Character.isLetter(text.charAt(split))) split++;
        if (split==0||split==text.length()) return null;
        int column=parseColumn(text.substring(0,split));
        if (column<0) return null;
        try {
            int row=Integer.parseInt(text.substring(split));
            return row<1?null:new int[]{row-1,column};
        } catch (NumberFormatException ex) { return null; }
    }
}
