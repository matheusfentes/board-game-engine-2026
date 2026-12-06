package exception;

/** Indica que uma coordenada esta fora do intervalo aceito. */
public class InvalidPositionException extends IllegalArgumentException {
    /** Cria a excecao com uma explicacao para o usuario. */
    public InvalidPositionException(String message) {
        super(message);
    }
}
