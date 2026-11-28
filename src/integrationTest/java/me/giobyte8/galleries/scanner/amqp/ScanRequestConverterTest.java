package me.giobyte8.galleries.scanner.amqp;

import me.giobyte8.galleries.scanner.BaseIntegrationTest;
import me.giobyte8.galleries.scanner.dto.ScanRequest;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Autowired;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ScanRequestConverterTest extends BaseIntegrationTest {

    @Autowired
    private MessageConverter converter;

    @Test
    void legacyQueuedJsonDefaultsToNormalScan() {
        var properties = new MessageProperties();
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        properties.setInferredArgumentType(ScanRequest.class);
        var json = """
                {"id":"cc943b49-3566-4d7b-b835-dc730fb22456",
                 "path":"photos","requestedAt":"2024-01-01T10:00:00Z"}
                """;

        var result = (ScanRequest) converter.fromMessage(new Message(
                json.getBytes(StandardCharsets.UTF_8), properties));

        assertThat(result.path()).isEqualTo("photos");
        assertThat(result.refreshMetadata()).isFalse();
    }

    @Test
    void refreshRequestSurvivesMessageConversion() {
        var request = new ScanRequest(UUID.randomUUID(), "photos",
                LocalDateTime.of(2024, 1, 1, 10, 0), true);
        var message = converter.toMessage(request, new MessageProperties());

        assertThat(converter.fromMessage(message)).isEqualTo(request);
    }

    @Test
    void explicitNullRefreshDefaultsToFalse() {
        var properties = new MessageProperties();
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        properties.setInferredArgumentType(ScanRequest.class);
        var json = """
                {"id":"cc943b49-3566-4d7b-b835-dc730fb22456",
                 "path":"photos","requestedAt":"2024-01-01T10:00:00",
                 "refreshMetadata":null}
                """;

        var result = (ScanRequest) converter.fromMessage(new Message(
                json.getBytes(StandardCharsets.UTF_8), properties));

        assertThat(result.refreshMetadata()).isFalse();
    }
}
