package it.unina.sidequest.common.api;

import it.unina.sidequest.common.domain.DomainRuleException;
import jakarta.validation.ConstraintViolationException;
import org.hibernate.exception.DataException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;
import org.springframework.web.context.request.async.AsyncRequestTimeoutException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Traduce le eccezioni in risposte Problem Details coerenti. Ogni risposta ha un campo
 * {@code code} stabile che il front-end usa per scegliere il messaggio; per gli errori
 * di validazione c'e' anche {@code errors} (campo -> messaggio).
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    ProblemDetail handleApi(ApiException e) {
        return Problems.of(e.getStatus(), e.getCode(), e.getMessage());
    }

    /** Regola di dominio violata: la richiesta e' ben formata ma in conflitto con lo stato attuale. */
    @ExceptionHandler(DomainRuleException.class)
    ProblemDetail handleDomainRule(DomainRuleException e) {
        return Problems.of(HttpStatus.CONFLICT, e.getCode(), e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail handleValidation(MethodArgumentNotValidException e) {
        Map<String, String> errors = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors()
                .forEach(fe -> errors.putIfAbsent(fe.getField(), fe.getDefaultMessage()));
        e.getBindingResult().getGlobalErrors()
                .forEach(ge -> errors.putIfAbsent(ge.getObjectName(), ge.getDefaultMessage()));
        ProblemDetail problem = Problems.of(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Alcuni campi non sono validi");
        problem.setProperty("errors", errors);
        return problem;
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ProblemDetail handleConstraint(ConstraintViolationException e) {
        Map<String, String> errors = new LinkedHashMap<>();
        e.getConstraintViolations().forEach(v -> errors.putIfAbsent(v.getPropertyPath().toString(), v.getMessage()));
        ProblemDetail problem = Problems.of(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Alcuni parametri non sono validi");
        problem.setProperty("errors", errors);
        return problem;
    }

    /** Validazione nei costruttori del dominio (value object): input non valido. */
    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail handleIllegalArgument(IllegalArgumentException e) {
        return Problems.of(HttpStatus.BAD_REQUEST, "INVALID_INPUT", e.getMessage());
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    ProblemDetail handleUnreadable(Exception e) {
        return Problems.of(HttpStatus.BAD_REQUEST, "MALFORMED_REQUEST", "Richiesta non leggibile");
    }

    @ExceptionHandler({AccessDeniedException.class, AuthorizationDeniedException.class})
    ProblemDetail handleAccessDenied(Exception e) {
        return Problems.of(HttpStatus.FORBIDDEN, "FORBIDDEN", "Non hai i permessi per questa operazione");
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    ProblemDetail handleOptimisticLock(OptimisticLockingFailureException e) {
        return Problems.of(HttpStatus.CONFLICT, "CONCURRENT_UPDATE",
                "I dati sono stati modificati nel frattempo: ricarica e riprova");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail handleIntegrity(DataIntegrityViolationException e) {
        // Valore che il database non sa rappresentare (per esempio il carattere nullo): input non valido, non un conflitto.
        if (e.getCause() instanceof DataException) {
            return Problems.of(HttpStatus.BAD_REQUEST, "INVALID_INPUT", "Il testo contiene caratteri non ammessi");
        }
        log.warn("Data integrity violation: {}", e.getMostSpecificCause().getMessage());
        return Problems.of(HttpStatus.CONFLICT, "CONSTRAINT_VIOLATION",
                "L'operazione e' in conflitto con dati gia' presenti");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ProblemDetail handleTooLarge(MaxUploadSizeExceededException e) {
        return Problems.of(HttpStatus.PAYLOAD_TOO_LARGE, "FILE_TOO_LARGE", "Il file supera la dimensione massima");
    }

    /**
     * Stream delle notifiche chiuso dal browser (scheda chiusa, cambio pagina) o arrivato alla sua durata
     * massima: e' normale, non c'e' piu' nessuno a cui rispondere e non e' un errore da registrare.
     */
    @ExceptionHandler({AsyncRequestNotUsableException.class, AsyncRequestTimeoutException.class})
    void handleClosedStream(Exception e) {
        log.debug("Stream closed: {}", e.getMessage());
    }

    /**
     * Ultima rete: le eccezioni standard di Spring MVC (Content-Type non supportato, parametro
     * o parte multipart mancante, validazione dei parametri...) portano gia' il proprio stato
     * HTTP e lo si rispetta; tutto il resto e' un errore interno, registrato nel log.
     */
    @ExceptionHandler(Exception.class)
    ProblemDetail handleUnexpected(Exception e) {
        if (e instanceof ErrorResponse standard && !standard.getStatusCode().is5xxServerError()) {
            HttpStatus status = HttpStatus.valueOf(standard.getStatusCode().value());
            return Problems.of(status, codeFor(status), messageFor(status));
        }
        log.error("Unexpected error", e);
        return Problems.of(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Errore interno, riprova piu' tardi");
    }

    private static String codeFor(HttpStatus status) {
        return switch (status) {
            case NOT_FOUND -> "NOT_FOUND";
            case METHOD_NOT_ALLOWED -> "METHOD_NOT_ALLOWED";
            case UNSUPPORTED_MEDIA_TYPE -> "UNSUPPORTED_MEDIA_TYPE";
            case NOT_ACCEPTABLE -> "NOT_ACCEPTABLE";
            case BAD_REQUEST -> "MALFORMED_REQUEST";
            default -> "HTTP_" + status.value();
        };
    }

    private static String messageFor(HttpStatus status) {
        return switch (status) {
            case NOT_FOUND -> "Risorsa non trovata";
            case METHOD_NOT_ALLOWED -> "Metodo non supportato";
            case UNSUPPORTED_MEDIA_TYPE -> "Formato della richiesta non supportato";
            case NOT_ACCEPTABLE -> "Formato della risposta non disponibile";
            case BAD_REQUEST -> "Richiesta non valida o incompleta";
            default -> status.getReasonPhrase();
        };
    }
}
