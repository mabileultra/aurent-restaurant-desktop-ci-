package com.pos.integrations.didox.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pos.integrations.didox.client.DidoxIncomingDocRef;
import com.pos.integrations.didox.client.DidoxPartnerClient;
import com.pos.integrations.didox.config.DidoxProperties;
import com.pos.integrations.didox.domain.DidoxConnectionStatus;
import com.pos.integrations.didox.domain.DidoxSyncRunStatus;
import com.pos.integrations.didox.dto.DidoxSyncResultResponse;
import com.pos.integrations.didox.entity.DidoxConnection;
import com.pos.integrations.didox.entity.DidoxInboxDocument;
import com.pos.integrations.didox.entity.DidoxSyncHistory;
import com.pos.integrations.didox.repository.DidoxInboxDocumentRepository;
import com.pos.integrations.didox.repository.DidoxSyncHistoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DidoxInboxSyncRunnerTest {

    @Mock
    private DidoxPartnerClient partnerClient;
    @Mock
    private DidoxActiveConnection activeConnection;
    @Mock
    private DidoxInboxDocumentRepository inboxRepository;
    @Mock
    private DidoxSyncHistoryRepository syncHistoryRepository;

    private DidoxInboxSyncRunner runner;

    @BeforeEach
    void setUp() {
        DidoxProperties properties = new DidoxProperties();
        properties.setEnabled(true);
        properties.setPartnerToken("partner");
        runner = new DidoxInboxSyncRunner(
            partnerClient, properties, activeConnection,
            inboxRepository, syncHistoryRepository, new ObjectMapper()
        );
    }

    @Test
    void runUpsertsAndLeavesTriggeredByNullForAutosync() throws Exception {
        DidoxConnection connection = DidoxConnection.builder()
            .id(UUID.randomUUID())
            .companyId(10)
            .tin("207119963")
            .userKey("user-key")
            .status(DidoxConnectionStatus.ACTIVE)
            .build();
        when(syncHistoryRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(partnerClient.listIncoming("user-key", 1, 50)).thenReturn(List.of(
            new DidoxIncomingDocRef("D1", "INV-1", "2026-01-01", 0, "002", "111", "Seller", null)
        ));
        when(partnerClient.fetchDocument("user-key", "D1")).thenReturn(
            new ObjectMapper().readTree("{\"data\":{\"name\":\"INV-1\",\"json\":{\"FacturaDoc\":\"INV-1\"}}}")
        );
        when(inboxRepository.findByCompanyIdAndDidoxDocId(10, "D1")).thenReturn(Optional.empty());
        when(inboxRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        DidoxSyncResultResponse resp = runner.run(connection, null);

        assertEquals(DidoxSyncRunStatus.SUCCESS, resp.status());
        assertEquals(1, resp.fetchedCount());
        ArgumentCaptor<DidoxSyncHistory> hist = ArgumentCaptor.forClass(DidoxSyncHistory.class);
        verify(syncHistoryRepository, org.mockito.Mockito.atLeastOnce()).save(hist.capture());
        assertNull(hist.getAllValues().get(0).getTriggeredByUserId());
        ArgumentCaptor<DidoxInboxDocument> doc = ArgumentCaptor.forClass(DidoxInboxDocument.class);
        verify(inboxRepository).save(doc.capture());
        assertEquals("D1", doc.getValue().getDidoxDocId());
        verify(partnerClient).listIncoming(eq("user-key"), eq(1), eq(50));
    }
}
