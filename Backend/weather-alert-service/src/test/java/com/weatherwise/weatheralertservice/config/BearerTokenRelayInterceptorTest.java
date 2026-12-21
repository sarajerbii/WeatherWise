package com.weatherwise.weatheralertservice.config;

import feign.RequestTemplate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BearerTokenRelayInterceptorTest {

    @Mock
    private ServiceTokenProvider serviceTokenProvider;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void apply_relaysUserJwtWhenAuthenticated() {
        Jwt jwt = Jwt.withTokenValue("user-jwt-token")
                .header("alg", "RS256")
                .subject("amine")
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));

        BearerTokenRelayInterceptor interceptor = new BearerTokenRelayInterceptor(serviceTokenProvider);
        RequestTemplate template = new RequestTemplate();
        interceptor.apply(template);

        assertThat(template.headers().get(HttpHeaders.AUTHORIZATION)).containsExactly("Bearer user-jwt-token");
        verifyNoInteractions(serviceTokenProvider);
    }

    @Test
    void apply_usesServiceClientCredentialsTokenWhenNoUserAuthenticated() {
        when(serviceTokenProvider.getAccessToken()).thenReturn("service-jwt-token");

        BearerTokenRelayInterceptor interceptor = new BearerTokenRelayInterceptor(serviceTokenProvider);
        RequestTemplate template = new RequestTemplate();
        interceptor.apply(template);

        assertThat(template.headers().get(HttpHeaders.AUTHORIZATION)).containsExactly("Bearer service-jwt-token");
    }

    @Test
    void apply_doesNotSetHeaderWhenNoUserAndNoServiceSecret() {
        when(serviceTokenProvider.getAccessToken()).thenReturn(null);

        BearerTokenRelayInterceptor interceptor = new BearerTokenRelayInterceptor(serviceTokenProvider);
        RequestTemplate template = new RequestTemplate();
        interceptor.apply(template);

        assertThat(template.headers()).doesNotContainKey(HttpHeaders.AUTHORIZATION);
    }
}
