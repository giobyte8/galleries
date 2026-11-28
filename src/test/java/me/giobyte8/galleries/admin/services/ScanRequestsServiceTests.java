package me.giobyte8.galleries.admin.services;

import me.giobyte8.galleries.persistence.models.Directory;
import me.giobyte8.galleries.persistence.repositories.DirectoryRepository;
import me.giobyte8.galleries.scanner.config.properties.ScannerProps;
import me.giobyte8.galleries.scanner.dto.ScanRequest;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.AmqpTemplate;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ScanRequestsServiceTests {

    @Test
    void manualRefreshPublishesTheRequestedOption() {
        var repository = mock(DirectoryRepository.class);
        var amqp = mock(AmqpTemplate.class);
        var props = new ScannerProps();
        var amqpProps = new ScannerProps.AMQPProps();
        amqpProps.setQueueScanRequests("scan");
        props.setAmqp(amqpProps);
        var id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.of(
                Directory.builder().path("photos").build()));
        var service = new ScanRequestsService(repository, amqp, props);

        var result = service.triggerScan(id, true);

        assertThat(result).isEqualTo(ScanRequestsService.TriggerResult.QUEUED);
        verify(amqp).convertAndSend(eq("scan"), (Object) argThat(
                (ScanRequest request) -> request.path().equals("photos")
                        && request.refreshMetadata()));
    }

    @Test
    void existingManualScanDefaultsToNoRefresh() {
        var repository = mock(DirectoryRepository.class);
        var amqp = mock(AmqpTemplate.class);
        var props = new ScannerProps();
        var amqpProps = new ScannerProps.AMQPProps();
        amqpProps.setQueueScanRequests("scan");
        props.setAmqp(amqpProps);
        var id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.of(
                Directory.builder().path("photos").build()));
        var service = new ScanRequestsService(repository, amqp, props);

        assertThat(service.triggerScan(id))
                .isEqualTo(ScanRequestsService.TriggerResult.QUEUED);
        verify(amqp).convertAndSend(eq("scan"), (Object) argThat(
                (ScanRequest request) -> !request.refreshMetadata()));
    }
}
