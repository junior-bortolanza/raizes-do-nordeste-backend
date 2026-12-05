package br.com.raizesdonordeste.domain.exception;

public class AcessoNegadoException extends NegocioException {
    public AcessoNegadoException(String mensagem) {
        super("ACESSO_NEGADO", 403, mensagem);
    }
}
