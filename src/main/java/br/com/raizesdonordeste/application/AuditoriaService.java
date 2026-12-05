package br.com.raizesdonordeste.application;

import br.com.raizesdonordeste.domain.entity.LogAuditoria;
import br.com.raizesdonordeste.infrastructure.repository.LogAuditoriaRepository;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditoriaService {

    public static final String MDC_REQUEST_ID = "requestId";

    private final LogAuditoriaRepository repositorio;

    public AuditoriaService(LogAuditoriaRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Transactional
    public void registrar(UUID usuarioId, String acao, String entidade, String entidadeId, String detalhes) {
        repositorio.save(new LogAuditoria(usuarioId, acao, entidade, entidadeId, detalhes,
                MDC.get(MDC_REQUEST_ID)));
    }
}
