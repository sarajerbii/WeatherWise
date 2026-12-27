package tn.esprit.gateway.config;

import org.springframework.cloud.gateway.server.mvc.filter.HttpHeadersFilter.RequestHttpHeadersFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.function.ServerRequest;

/**
 * Remet l'en-tête Content-Length que la Gateway retire par défaut.
 * Sans lui, le corps part en « chunked », que le serveur de développement Django (runserver)
 * ne sait pas lire : Weather-Insights recevait un corps vide et répondait 400.
 * Aucune route ne modifie le corps, sa taille d'origine reste donc exacte.
 */
@Component
public class ContentLengthRequestFilter implements RequestHttpHeadersFilter, Ordered {

    @Override
    public HttpHeaders apply(HttpHeaders input, ServerRequest request) {
        long length = request.headers().contentLength().orElse(-1);
        if (length < 0) {
            return input;
        }
        HttpHeaders headers = new HttpHeaders();
        headers.addAll(input);
        headers.setContentLength(length);
        return headers;
    }

    /** Après RemoveContentLengthRequestHeadersFilter (ordre 1000). */
    @Override
    public int getOrder() {
        return 1100;
    }
}
