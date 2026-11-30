package api.client;

public class ClimaIndisponivelException extends RuntimeException {

    public ClimaIndisponivelException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
