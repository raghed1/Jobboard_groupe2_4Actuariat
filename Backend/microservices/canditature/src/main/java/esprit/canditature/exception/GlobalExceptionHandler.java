package esprit.canditature.exception;

import feign.FeignException;
import feign.RetryableException;
import feign.codec.DecodeException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);


    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleNotFound(ResourceNotFoundException e) {
        return problem(HttpStatus.NOT_FOUND, "Ressource introuvable", e.getMessage());
    }

    @ExceptionHandler(ConflictException.class)
    public ProblemDetail handleConflict(ConflictException e) {
        return problem(HttpStatus.CONFLICT, "Conflit", e.getMessage());
    }

    @ExceptionHandler(BadRequestException.class)
    public ProblemDetail handleBadRequest(BadRequestException e) {
        return problem(HttpStatus.BAD_REQUEST, "Requete invalide", e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException e) {
        Map<String, String> errors = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors()
                .forEach(fe -> errors.put(fe.getField(), fe.getDefaultMessage()));
        ProblemDetail pd = problem(HttpStatus.BAD_REQUEST, "Requete invalide", "Champs invalides");
        pd.setProperty("errors", errors);
        return pd;
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleIntegrity(DataIntegrityViolationException e) {
        return problem(HttpStatus.CONFLICT, "Conflit", "Contrainte d'integrite violee");
    }

    @ExceptionHandler(FeignException.NotFound.class)
    public ProblemDetail handleFeignNotFound(FeignException.NotFound e) {
        return problem(HttpStatus.NOT_FOUND, "Ressource distante introuvable",
                "Ressource introuvable : " + e.request().httpMethod() + " " + e.request().url());
    }

    @ExceptionHandler(DecodeException.class)
    public ProblemDetail handleDecode(DecodeException e) {
        log.error("Reponse distante illisible", e);
        return problem(HttpStatus.BAD_GATEWAY, "Reponse distante invalide",
                "La reponse du service distant ne peut pas etre lue");
    }

    @ExceptionHandler(RetryableException.class)
    public ProblemDetail handleRetryable(RetryableException e) {
        log.warn("Service distant injoignable : {}", e.getMessage());
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "Service indisponible",
                "Le service distant est injoignable");
    }

    @ExceptionHandler(FeignException.class)
    public ProblemDetail handleFeign(FeignException e) {
        log.warn("Erreur lors de l'appel distant ({}) : {}", e.status(), e.getMessage());
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "Service indisponible",
                "Le service distant est indisponible");
    }

    private ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setTitle(title);
        return pd;
    }
}
