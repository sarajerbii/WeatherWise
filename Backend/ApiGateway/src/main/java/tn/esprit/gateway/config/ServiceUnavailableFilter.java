package tn.esprit.gateway.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.ConnectException;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Microservice arrêté (absent d'Eureka ou connexion refusée) : la Gateway répond 503, ou 504 si le
 * service est trop lent, au format Problem Details. Sans ce filtre, l'appelant recevait un 500.
 */
@Component
public class ServiceUnavailableFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(ServiceUnavailableFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        try {
            chain.doFilter(request, response);
        } catch (ServletException | IOException | RuntimeException e) {
            HttpStatus status = statusOf(e);
            if (status == null || response.isCommitted()) {
                throw e;
            }
            log.warn("{} {} -> {} : {}", request.getMethod(), request.getRequestURI(), status.value(), e.getMessage());
            write(response, status);
        }
    }

    /** null : l'erreur ne vient pas d'un service injoignable, elle garde son traitement normal. */
    static HttpStatus statusOf(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            // Aucune instance dans Eureka : le filtre lb:// lève un 503
            if (cause instanceof HttpServerErrorException http && http.getStatusCode().value() == 503) {
                return HttpStatus.SERVICE_UNAVAILABLE;
            }
            if (cause instanceof HttpTimeoutException || cause instanceof java.net.SocketTimeoutException) {
                return HttpStatus.GATEWAY_TIMEOUT;
            }
            // Encore dans Eureka mais déjà arrêté
            if (cause instanceof ConnectException || cause instanceof java.net.NoRouteToHostException) {
                return HttpStatus.SERVICE_UNAVAILABLE;
            }
        }
        return null;
    }

    private static void write(HttpServletResponse response, HttpStatus status) throws IOException {
        response.reset();
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("""
                {"title":"%s","status":%d,"detail":"Service momentanément indisponible, réessayez dans un instant"}"""
                .formatted(status.getReasonPhrase(), status.value()));
    }
}
