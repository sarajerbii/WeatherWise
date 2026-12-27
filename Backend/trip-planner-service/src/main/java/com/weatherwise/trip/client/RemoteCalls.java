package com.weatherwise.trip.client;

import com.weatherwise.trip.dto.Section;
import com.weatherwise.trip.dto.Section.Status;
import feign.FeignException;
import feign.codec.DecodeException;
import java.net.SocketTimeoutException;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Exécute un appel Feign : journalise et traduit les erreurs en statut lisible. */
public final class RemoteCalls {

    private static final Logger log = LoggerFactory.getLogger(RemoteCalls.class);

    private RemoteCalls() {}

    public static <T> Section<T> call(String service, Supplier<T> request) {
        long start = System.nanoTime();
        try {
            T data = request.get();
            log.info("Appel {} réussi en {} ms", service, millis(start));
            return data == null ? Section.of(Status.NO_DATA, "Réponse vide de " + service) : Section.ok(data);
        } catch (FeignException e) {
            Status status = statusOf(e);
            log.warn("Appel {} en échec ({}, HTTP {}) après {} ms : {}",
                    service, status, e.status(), millis(start), e.getMessage());
            return Section.of(status, service + " : " + status);
        }
    }

    static Status statusOf(FeignException e) {
        if (e instanceof DecodeException) return Status.BAD_RESPONSE;
        for (Throwable c = e.getCause(); c != null; c = c.getCause()) {
            if (c instanceof SocketTimeoutException) return Status.TIMEOUT;
        }
        return switch (e.status()) {
            case 401, 403 -> Status.UNAUTHORIZED;
            case 404 -> Status.NOT_FOUND;
            case -1, 502, 503, 504 -> Status.UNAVAILABLE;
            default -> Status.ERROR;
        };
    }

    /** En-tête à transmettre ; le faux jeton du profil dev n'est pas propagé. */
    public static String bearer(String token) {
        return token == null || token.isBlank() || "dev-token".equals(token) ? null : "Bearer " + token;
    }

    private static long millis(long start) {
        return (System.nanoTime() - start) / 1_000_000;
    }
}
