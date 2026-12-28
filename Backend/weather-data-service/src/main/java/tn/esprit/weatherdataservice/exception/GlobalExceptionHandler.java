package tn.esprit.weatherdataservice.exception;

import feign.FeignException;
import feign.codec.DecodeException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.RestClientException;

/** Toutes les erreurs sortent au format Problem Details (RFC 9457) : {title, status, detail, instance}. */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail notFound(ResourceNotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(BadRequestException.class)
    public ProblemDetail badRequest(BadRequestException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail invalid(MethodArgumentNotValidException e) {
        Map<String, String> fields = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors()
                .forEach(f -> fields.putIfAbsent(f.getField(), String.valueOf(f.getDefaultMessage())));
        String detail = fields.entrySet().stream()
                .map(f -> f.getKey() + " : " + f.getValue()).collect(Collectors.joining(", "));
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
        problem.setProperty("errors", fields);
        return problem;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail unreadable(HttpMessageNotReadableException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "Corps de requête invalide : JSON mal formé ou valeur non reconnue");
    }

    @ExceptionHandler(ConflictException.class)
    public ProblemDetail conflict(ConflictException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }

    // ---------- erreurs des appels OpenFeign ----------

    @ExceptionHandler(FeignException.NotFound.class)
    public ProblemDetail remoteNotFound(FeignException.NotFound e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Ville introuvable");
    }

    @ExceptionHandler(DecodeException.class)
    public ProblemDetail remoteUnreadable(DecodeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, "Réponse illisible du service des villes");
    }

    /** Service arrêté ou absent d'Eureka (RetryableException) et erreurs 5xx : 503 ; sinon 502. */
    @ExceptionHandler(FeignException.class)
    public ProblemDetail remoteError(FeignException e) {
        int s = e.status();
        if (s == -1 || s >= 500) {
            return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, "Service des villes indisponible");
        }
        String msg = (s == 401 || s == 403)
                ? "Accès refusé par le service des villes (jeton manquant ou invalide)"
                : "Erreur du service des villes (HTTP " + s + ")";
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, msg);
    }

    /** Open-Meteo injoignable ou en erreur : 503 au lieu de 500. */
    @ExceptionHandler(RestClientException.class)
    public ProblemDetail weatherApiDown(RestClientException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, "API météo externe indisponible");
    }
}
