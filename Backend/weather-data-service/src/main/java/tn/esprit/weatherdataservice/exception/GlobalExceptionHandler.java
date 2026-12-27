package tn.esprit.weatherdataservice.exception;

import feign.FeignException;
import feign.codec.DecodeException;
import java.util.HashMap;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> notFound(ResourceNotFoundException e) {
        return ResponseEntity.status(404).body(Map.of("status", 404, "error", e.getMessage()));
    }

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<Map<String, Object>> badRequest(BadRequestException e) {
        return ResponseEntity.badRequest().body(Map.of("status", 400, "error", e.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> invalid(MethodArgumentNotValidException e) {
        Map<String, String> fields = new HashMap<>();
        e.getBindingResult().getFieldErrors()
                .forEach(f -> fields.put(f.getField(), f.getDefaultMessage()));
        return ResponseEntity.badRequest().body(Map.of("status", 400, "errors", fields));
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<Map<String, Object>> conflict(ConflictException e) {
        return ResponseEntity.status(409).body(Map.of("status", 409, "error", e.getMessage()));
    }

    // ---------- erreurs des appels OpenFeign ----------

    @ExceptionHandler(FeignException.NotFound.class)
    public ResponseEntity<Map<String, Object>> remoteNotFound(FeignException.NotFound e) {
        return ResponseEntity.status(404).body(Map.of("status", 404, "error", "Ville introuvable"));
    }

    @ExceptionHandler(DecodeException.class)
    public ResponseEntity<Map<String, Object>> remoteUnreadable(DecodeException e) {
        return ResponseEntity.status(502).body(Map.of("status", 502,
                "error", "Réponse illisible du service des villes"));
    }

    /** Service arrêté ou absent d'Eureka (RetryableException) et erreurs 5xx : 503 ; sinon 502. */
    @ExceptionHandler(FeignException.class)
    public ResponseEntity<Map<String, Object>> remoteError(FeignException e) {
        int s = e.status();
        if (s == -1 || s >= 500) {
            return ResponseEntity.status(503).body(Map.of("status", 503,
                    "error", "Service des villes indisponible"));
        }
        String msg = (s == 401 || s == 403)
                ? "Accès refusé par le service des villes (jeton manquant ou invalide)"
                : "Erreur du service des villes (HTTP " + s + ")";
        return ResponseEntity.status(502).body(Map.of("status", 502, "error", msg));
    }

    /** Open-Meteo injoignable ou en erreur : 503 au lieu de 500. */
    @ExceptionHandler(org.springframework.web.client.RestClientException.class)
    public ResponseEntity<Map<String, Object>> weatherApiDown(org.springframework.web.client.RestClientException e) {
        return ResponseEntity.status(503).body(Map.of("status", 503,
                "error", "API météo externe indisponible"));
    }
}
