package br.com.raizesdonordeste.domain.exception;

public class EmailJaCadastradoException extends NegocioException {
    public EmailJaCadastradoException(String mensagem) {
        super("EMAIL_JA_CADASTRADO", 409, mensagem);
    }
}
