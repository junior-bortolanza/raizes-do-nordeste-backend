package br.com.raizesdonordeste.domain.exception;

public class ConflitoException extends NegocioException {
    public ConflitoException(String codigo, String mensagem) {
        super(codigo, 409, mensagem);
    }
}
