package exception;

/** Indica que um JSON ou uma configuracao de jogo nao atende ao formato aceito. */
public class InvalidConfigurationException extends IllegalArgumentException {
    /** Cria a excecao com uma explicacao para o usuario. */
    public InvalidConfigurationException(String message) {
        super(message);
    }

    /** Cria a excecao e preserva a causa original do erro. */
    public InvalidConfigurationException(String message, Throwable cause) {
        super(message, cause);
    }
}
