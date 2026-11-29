package com.pos.integrations.didox.service.impl;

import com.pos.integrations.didox.domain.DidoxConnectionStatus;
import com.pos.integrations.didox.domain.DidoxInboxAurentStatus;
import com.pos.integrations.didox.dto.DidoxInboxSummaryResponse;
import com.pos.integrations.didox.entity.DidoxConnection;
import com.pos.integrations.didox.repository.DidoxConnectionRepository;
import com.pos.integrations.didox.repository.DidoxInboxDocumentRepository;
import com.pos.service.support.TenantAccessSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DidoxInboxSummaryServiceImplTest {

    @Mock
    private DidoxInboxDocumentRepository inboxRepository;
    @Mock
    private DidoxConnectionRepository connectionRepository;
    @Mock
    private TenantAccessSupport tenantAccess;

    private DidoxInboxSummaryServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new DidoxInboxSummaryServiceImpl(inboxRepository, connectionRepository, tenantAccess);
    }

    @Test
    void summaryReportsNewCountAndNeedsReauth() {
        when(inboxRepository.countByCompanyIdAndAurentStatus(10, DidoxInboxAurentStatus.NEW)).thenReturn(3L);
        when(connectionRepository.findByCompanyId(10)).thenReturn(Optional.of(
            DidoxConnection.builder()
                .id(UUID.randomUUID())
                .companyId(10)
                .status(DidoxConnectionStatus.NEEDS_REAUTH)
                .build()
        ));

        DidoxInboxSummaryResponse resp = service.summary(10);

        assertEquals(3L, resp.newCount());
        assertTrue(resp.needsReauth());
        assertTrue(resp.connected());
        assertEquals(DidoxConnectionStatus.NEEDS_REAUTH, resp.connectionStatus());
    }

    @Test
    void summaryDisconnectedWhenNoConnection() {
        when(inboxRepository.countByCompanyIdAndAurentStatus(10, DidoxInboxAurentStatus.NEW)).thenReturn(0L);
        when(connectionRepository.findByCompanyId(10)).thenReturn(Optional.empty());

        DidoxInboxSummaryResponse resp = service.summary(10);

        assertFalse(resp.connected());
        assertFalse(resp.needsReauth());
    }
}
