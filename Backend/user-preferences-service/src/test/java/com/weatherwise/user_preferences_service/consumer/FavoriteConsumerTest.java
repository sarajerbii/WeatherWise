package com.weatherwise.user_preferences_service.consumer;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.weatherwise.user_preferences_service.service.UserPreferenceService;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;

@ExtendWith(MockitoExtension.class)
class FavoriteConsumerTest {

    @Mock
    private UserPreferenceService service;

    private FavoriteConsumer consumer;

    @BeforeEach
    void setUp() {
        consumer = new FavoriteConsumer(service, new ObjectMapper());
    }

    private static Message message(String json) {
        return new Message(json.getBytes(StandardCharsets.UTF_8), new MessageProperties());
    }

    @Test
    void recevoirFavoriAjoute_withTheMessageSentByCityFavorites_appliesTheFavorite() {
        // Contenu reel publie par City & Favorites : eventId, userId, cityId, name, latitude, longitude
        consumer.recevoirFavoriAjoute(message("""
                {"eventId":"e-1","userId":"user-1","cityId":5,"name":"Tunis","latitude":36.8,"longitude":10.18}
                """));

        verify(service).applyFavoriteAdded("user-1", 5L);
    }

    @Test
    void recevoirFavoriAjoute_withMinimalMessage_appliesTheFavorite() {
        consumer.recevoirFavoriAjoute(message("{\"userId\":\"user-1\",\"cityId\":5}"));

        verify(service).applyFavoriteAdded("user-1", 5L);
    }

    @Test
    void recevoirFavoriAjoute_withMalformedJson_isIgnored() {
        consumer.recevoirFavoriAjoute(message("ceci n'est pas du json"));

        verifyNoInteractions(service);
    }

    @Test
    void recevoirFavoriAjoute_withoutCityId_isIgnored() {
        consumer.recevoirFavoriAjoute(message("{\"userId\":\"user-1\"}"));

        verifyNoInteractions(service);
    }

    @Test
    void recevoirFavoriAjoute_withoutUserId_isIgnored() {
        consumer.recevoirFavoriAjoute(message("{\"cityId\":5}"));

        verifyNoInteractions(service);
    }
}
