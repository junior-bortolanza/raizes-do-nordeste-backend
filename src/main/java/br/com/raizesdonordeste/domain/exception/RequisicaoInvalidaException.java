package br.com.raizesdonordeste.domain.exception;

public class RequisicaoInvalidaException extends NegocioException {

    private final String campo;

    public RequisicaoInvalidaException(String campo, String mensagem) {
        super("VALIDACAO", 400, mensagem);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}
