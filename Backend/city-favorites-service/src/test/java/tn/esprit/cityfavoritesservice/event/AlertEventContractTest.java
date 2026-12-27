package tn.esprit.cityfavoritesservice.event;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import tn.esprit.cityfavoritesservice.config.RabbitMqConfig;
import tn.esprit.cityfavoritesservice.service.CityAlertStatusService;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/** Verifie que le JSON reellement publie par Weather-Alert-Service est lu puis traite. */
class AlertEventContractTest {

    private final CityAlertStatusService service = mock(CityAlertStatusService.class);
    private final AlertEventListener listener = new AlertEventListener(service);

    @Test
    void alertTriggeredMessageIsRecorded() {
        AlertEvent event = read("""
                {"eventId":"e-1","eventType":"AlertTriggered","alertId":99,"ruleId":5,"ruleName":"Canicule",
                 "cityId":1,"cityName":"Tunis","parameter":"TEMPERATURE","severity":"HIGH","measuredValue":41.0,
                 "threshold":38.0,"message":"Alert msg","triggeredAt":"2026-12-26T10:30:00.123456",
                 "expiresAt":"2026-12-27T10:30:00.123456"}""");

        listener.handleAlertEvent(event);

        assertThat(event).isEqualTo(new AlertEvent(AlertEvent.Type.TRIGGERED, 99L, 1L, "HIGH", "Alert msg",
                LocalDateTime.parse("2026-12-27T10:30:00.123456")));
        verify(service).recordTriggered(event);
    }

    @Test
    void alertResolvedMessageRemovesTheAlert() {
        AlertEvent event = read("{\"eventType\":\"AlertResolved\",\"alertId\":99,\"cityId\":1}");

        listener.handleAlertEvent(event);

        verify(service).resolveAlert(event);
        verify(service, never()).recordTriggered(any());
    }

    @Test
    void messageWithoutEventTypeIsIgnored() {
        listener.handleAlertEvent(read("{\"alertId\":99,\"cityId\":1}"));

        verify(service, never()).recordTriggered(any());
        verify(service, never()).resolveAlert(any());
    }

    private AlertEvent read(String json) {
        MessageProperties properties = new MessageProperties();
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        properties.setInferredArgumentType(AlertEvent.class);
        return (AlertEvent) new RabbitMqConfig().messageConverter()
                .fromMessage(new Message(json.getBytes(StandardCharsets.UTF_8), properties));
    }
}
