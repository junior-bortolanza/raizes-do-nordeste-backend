package br.com.raizesdonordeste.domain.exception;

public class TransicaoInvalidaException extends NegocioException {
    public TransicaoInvalidaException(String mensagem) {
        super("TRANSICAO_INVALIDA", 409, mensagem);
    }
}
