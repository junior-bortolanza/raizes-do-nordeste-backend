package br.com.raizesdonordeste.domain.exception;

public class NegocioException extends RuntimeException {

    private final String codigo;
    private final int status;

    public NegocioException(String codigo, int status, String mensagem) {
        super(mensagem);
        this.codigo = codigo;
        this.status = status;
    }

    public String getCodigo() {
        return codigo;
    }

    public int getStatus() {
        return status;
    }
}
