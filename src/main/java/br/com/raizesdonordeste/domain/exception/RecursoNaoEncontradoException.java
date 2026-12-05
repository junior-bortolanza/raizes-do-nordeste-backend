package br.com.raizesdonordeste.domain.exception;

public class RecursoNaoEncontradoException extends NegocioException {
    public RecursoNaoEncontradoException(String mensagem) {
        super("RECURSO_NAO_ENCONTRADO", 404, mensagem);
    }
}
