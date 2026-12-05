package br.com.raizesdonordeste.domain.exception;

public class CredenciaisInvalidasException extends NegocioException {
    public CredenciaisInvalidasException() {
        super("NAO_AUTENTICADO", 401, "E-mail ou senha inválidos");
    }
}
