package com.pos.integrations.didox.service.impl;

import com.pos.integrations.didox.config.DidoxProperties;
import com.pos.integrations.didox.domain.DidoxConnectionStatus;
import com.pos.integrations.didox.domain.DidoxSyncRunStatus;
import com.pos.integrations.didox.dto.DidoxSyncResultResponse;
import com.pos.integrations.didox.entity.DidoxConnection;
import com.pos.integrations.didox.repository.DidoxConnectionRepository;
import com.pos.integrations.didox.support.DidoxInboxSyncRunner;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DidoxInboxAutosyncServiceImplTest {

    @Mock
    private DidoxConnectionRepository connectionRepository;
    @Mock
    private DidoxInboxSyncRunner syncRunner;

    private DidoxProperties properties;
    private DidoxInboxAutosyncServiceImpl service;

    @BeforeEach
    void setUp() {
        properties = new DidoxProperties();
        properties.setEnabled(true);
        properties.setAutosyncEnabled(true);
        properties.setPartnerToken("token");
        properties.setAutosyncMaxCompanies(10);
        service = new DidoxInboxAutosyncServiceImpl(properties, connectionRepository, syncRunner);
    }

    @Test
    void skipsWhenAutosyncDisabled() {
        properties.setAutosyncEnabled(false);
        assertEquals(0, service.syncActiveCompanies());
        verify(connectionRepository, never()).findByStatus(any());
    }

    @Test
    void syncsActiveConnections() {
        DidoxConnection a = DidoxConnection.builder()
            .id(UUID.randomUUID()).companyId(1).userKey("k1").status(DidoxConnectionStatus.ACTIVE).build();
        DidoxConnection b = DidoxConnection.builder()
            .id(UUID.randomUUID()).companyId(2).userKey("k2").status(DidoxConnectionStatus.ACTIVE).build();
        when(connectionRepository.findByStatus(DidoxConnectionStatus.ACTIVE)).thenReturn(List.of(a, b));
        when(syncRunner.run(any(), isNull())).thenReturn(
            new DidoxSyncResultResponse(UUID.randomUUID(), DidoxSyncRunStatus.SUCCESS, 0, 0, null)
        );

        assertEquals(2, service.syncActiveCompanies());
        verify(syncRunner).run(a, null);
        verify(syncRunner).run(b, null);
    }
}
