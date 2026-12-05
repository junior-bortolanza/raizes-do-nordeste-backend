package br.com.raizesdonordeste.domain.enums;

public enum Perfil {
    CLIENTE, ATENDENTE, COZINHA, GERENTE, ADMIN;

    public boolean isEquipe() {
        return this != CLIENTE;
    }

    public boolean isGestao() {
        return this == GERENTE || this == ADMIN;
    }
}
