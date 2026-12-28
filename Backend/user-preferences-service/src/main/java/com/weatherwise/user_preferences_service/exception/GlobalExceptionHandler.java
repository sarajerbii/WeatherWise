package com.weatherwise.user_preferences_service.exception;

import feign.FeignException;
import feign.codec.DecodeException;
import java.util.stream.Collectors;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Traduit les exceptions en Problem Details (RFC 9457) avec les codes HTTP du contrat d'API. */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class GlobalExceptionHandler {

    @ExceptionHandler(PreferenceNotFoundException.class)
    public ProblemDetail handleNotFound(PreferenceNotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(MissingUserIdentityException.class)
    public ProblemDetail handleMissingIdentity(MissingUserIdentityException ex) {
        return build(HttpStatus.UNAUTHORIZED, ex.getMessage());
    }

    // La ville choisie n'est pas dans les favoris de l'utilisateur -> 409
    @ExceptionHandler(CityNotInFavoritesException.class)
    public ProblemDetail handleCityNotInFavorites(CityNotInFavoritesException ex) {
        return build(HttpStatus.CONFLICT, ex.getMessage());
    }

    // City & Favorites a répondu, mais son JSON n'a pas pu être converti -> 502
    @ExceptionHandler(DecodeException.class)
    public ProblemDetail handleRemoteUnreadable(DecodeException ex) {
        return build(HttpStatus.BAD_GATEWAY, "Réponse illisible de City & Favorites : " + ex.getMessage());
    }

    // City & Favorites arrêté, non enregistré dans Eureka, ou erreur d'appel -> 503
    @ExceptionHandler(FeignException.class)
    public ProblemDetail handleRemoteUnavailable(FeignException ex) {
        return build(HttpStatus.SERVICE_UNAVAILABLE,
                "Microservice City & Favorites indisponible : " + ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + " : " + error.getDefaultMessage())
                .collect(Collectors.joining(" ; "));
        return build(HttpStatus.BAD_REQUEST, message.isEmpty() ? "Données invalides" : message);
    }

    /** JSON mal formé, corps absent ou valeur d'énumération inconnue (ex. temperatureUnit = "KELVIN"). */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleUnreadable(HttpMessageNotReadableException ex) {
        return build(HttpStatus.BAD_REQUEST,
                "Corps de requête invalide : JSON mal formé ou valeur non reconnue");
    }

    private ProblemDetail build(HttpStatus status, String message) {
        return ProblemDetail.forStatusAndDetail(status, message);
    }
}
