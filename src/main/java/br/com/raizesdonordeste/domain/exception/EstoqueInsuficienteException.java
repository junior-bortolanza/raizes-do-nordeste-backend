package br.com.raizesdonordeste.domain.exception;

public class EstoqueInsuficienteException extends NegocioException {
    public EstoqueInsuficienteException(String mensagem) {
        super("ESTOQUE_INSUFICIENTE", 409, mensagem);
    }
}
