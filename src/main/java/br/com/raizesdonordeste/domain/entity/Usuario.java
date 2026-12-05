package br.com.raizesdonordeste.domain.entity;

import br.com.raizesdonordeste.domain.enums.Perfil;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "usuario")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false, length = 160, unique = true)
    private String email;

    @Column(length = 20)
    private String telefone;

    @Column(name = "unidade_id")
    private Long unidadeId;

    @Column(name = "senha_hash", nullable = false, length = 100)
    private String senhaHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Perfil perfil;

    @Column(nullable = false)
    private boolean ativo = true;

    @Column(name = "anonimizado_em")
    private LocalDateTime anonimizadoEm;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm = LocalDateTime.now();

    protected Usuario() {
    }

    public Usuario(String nome, String email, String telefone, String senhaHash, Perfil perfil) {
        this.nome = nome;
        this.email = email;
        this.telefone = telefone;
        this.senhaHash = senhaHash;
        this.perfil = perfil;
    }

    /** Anonimização (LGPD): remove dados pessoais e desativa a conta, mantendo o histórico de pedidos. */
    public void anonimizar() {
        this.nome = "Anonimizado";
        this.email = "anon-" + id + "@anonimo.local";
        this.telefone = null;
        this.ativo = false;
        this.anonimizadoEm = LocalDateTime.now();
    }

    public UUID getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getEmail() {
        return email;
    }

    public String getTelefone() {
        return telefone;
    }

    public Long getUnidadeId() {
        return unidadeId;
    }

    public String getSenhaHash() {
        return senhaHash;
    }

    public Perfil getPerfil() {
        return perfil;
    }

    public void setPerfil(Perfil perfil) {
        this.perfil = perfil;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public LocalDateTime getAnonimizadoEm() {
        return anonimizadoEm;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }
}
