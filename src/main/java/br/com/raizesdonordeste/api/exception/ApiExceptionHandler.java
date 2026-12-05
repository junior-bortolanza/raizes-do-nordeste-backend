package br.com.raizesdonordeste.api.exception;

import br.com.raizesdonordeste.api.dto.ErroResponse;
import br.com.raizesdonordeste.api.dto.ErroResponse.Detalhe;
import br.com.raizesdonordeste.domain.exception.NegocioException;
import br.com.raizesdonordeste.domain.exception.RequisicaoInvalidaException;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.http.converter.HttpMessageNotReadableException;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    private final ErroFactory erros;

    public ApiExceptionHandler(ErroFactory erros) {
        this.erros = erros;
    }

    @ExceptionHandler(NegocioException.class)
    public ResponseEntity<ErroResponse> negocio(NegocioException ex, HttpServletRequest req) {
        List<Detalhe> detalhes = ex instanceof RequisicaoInvalidaException ri
                ? List.of(new Detalhe(ri.getCampo(), ex.getMessage()))
                : null;
        return ResponseEntity.status(ex.getStatus()).body(erros.criar(req, ex.getCodigo(), ex.getMessage(), detalhes));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErroResponse> validacao(MethodArgumentNotValidException ex, HttpServletRequest req) {
        List<Detalhe> detalhes = ex.getBindingResult().getFieldErrors().stream()
                .map(f -> new Detalhe(f.getField(), f.getDefaultMessage())).collect(Collectors.toList());
        ex.getBindingResult().getGlobalErrors()
                .forEach(g -> detalhes.add(new Detalhe(g.getObjectName(), g.getDefaultMessage())));
        return bad(req, "Dados da requisição inválidos", detalhes);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErroResponse> jsonIlegivel(HttpMessageNotReadableException ex, HttpServletRequest req) {
        Throwable causa = ex.getCause();
        if (causa instanceof InvalidFormatException ife) {
            String campo = campo(ife);
            String issue = ife.getTargetType() != null && ife.getTargetType().isEnum()
                    ? "valor inválido; aceitos: " + enumValores(ife.getTargetType())
                    : "valor inválido";
            return bad(req, "Dados da requisição inválidos", List.of(new Detalhe(campo, issue)));
        }
        if (causa instanceof MismatchedInputException mie && !mie.getPath().isEmpty()) {
            return bad(req, "Dados da requisição inválidos", List.of(new Detalhe(campo(mie), "formato inválido")));
        }
        return bad(req, "Corpo da requisição ausente ou JSON inválido", List.of());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErroResponse> tipoParametro(MethodArgumentTypeMismatchException ex,
            HttpServletRequest req) {
        return bad(req, "Parâmetro inválido", List.of(new Detalhe(ex.getName(), "valor inválido: " + ex.getValue())));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErroResponse> parametroAusente(MissingServletRequestParameterException ex,
            HttpServletRequest req) {
        return bad(req, "Parâmetro obrigatório ausente",
                List.of(new Detalhe(ex.getParameterName(), "parâmetro obrigatório")));
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ErroResponse> headerAusente(MissingRequestHeaderException ex, HttpServletRequest req) {
        return bad(req, "Header obrigatório ausente", List.of(new Detalhe(ex.getHeaderName(), "header obrigatório")));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErroResponse> acessoNegado(AccessDeniedException ex, HttpServletRequest req) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(erros.criar(req, "ACESSO_NEGADO", "Acesso negado para este recurso", null));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErroResponse> semRecurso(NoResourceFoundException ex, HttpServletRequest req) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(erros.criar(req, "RECURSO_NAO_ENCONTRADO", "Recurso não encontrado", null));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErroResponse> metodo(HttpRequestMethodNotSupportedException ex, HttpServletRequest req) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .body(erros.criar(req, "METODO_NAO_PERMITIDO", ex.getMessage(), null));
    }

    @ExceptionHandler({ DataIntegrityViolationException.class, ObjectOptimisticLockingFailureException.class })
    public ResponseEntity<ErroResponse> conflito(Exception ex, HttpServletRequest req) {
        log.warn("Conflito de dados: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(erros.criar(req, "CONFLITO", "Conflito ao gravar os dados; tente novamente", null));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErroResponse> generico(Exception ex, HttpServletRequest req) {
        log.error("Erro inesperado", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(erros.criar(req, "ERRO_INTERNO", "Erro interno do servidor", null));
    }

    private ResponseEntity<ErroResponse> bad(HttpServletRequest req, String mensagem, List<Detalhe> detalhes) {
        return ResponseEntity.badRequest().body(erros.criar(req, "VALIDACAO", mensagem, detalhes));
    }

    private String campo(com.fasterxml.jackson.databind.JsonMappingException ex) {
        return ex.getPath().stream().map(r -> r.getFieldName() != null ? r.getFieldName() : "[" + r.getIndex() + "]")
                .collect(Collectors.joining("."));
    }

    private String enumValores(Class<?> tipo) {
        return java.util.Arrays.stream(tipo.getEnumConstants()).map(Object::toString)
                .collect(Collectors.joining(", "));
    }
}
