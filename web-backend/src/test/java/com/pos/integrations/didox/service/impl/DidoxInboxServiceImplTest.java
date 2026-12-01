package com.pos.integrations.didox.service.impl;

import com.pos.entity.User;
import com.pos.integrations.didox.domain.DidoxConnectionStatus;
import com.pos.integrations.didox.domain.DidoxSyncRunStatus;
import com.pos.integrations.didox.dto.DidoxSyncResultResponse;
import com.pos.integrations.didox.entity.DidoxConnection;
import com.pos.integrations.didox.repository.DidoxInboxDocumentRepository;
import com.pos.integrations.didox.support.DidoxActiveConnection;
import com.pos.integrations.didox.support.DidoxInboxResponseFactory;
import com.pos.integrations.didox.support.DidoxInboxSyncRunner;
import com.pos.service.support.TenantAccessSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DidoxInboxServiceImplTest {

    @Mock
    private DidoxActiveConnection activeConnection;
    @Mock
    private DidoxInboxDocumentRepository inboxRepository;
    @Mock
    private TenantAccessSupport tenantAccess;
    @Mock
    private DidoxInboxSyncRunner syncRunner;
    @Mock
    private DidoxInboxResponseFactory inboxResponseFactory;

    private DidoxInboxServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new DidoxInboxServiceImpl(
            activeConnection, inboxRepository, tenantAccess, syncRunner, inboxResponseFactory
        );
    }

    @Test
    void syncIncomingDelegatesToRunner() {
        DidoxConnection connection = DidoxConnection.builder()
            .id(UUID.randomUUID())
            .companyId(10)
            .userKey("uk")
            .status(DidoxConnectionStatus.ACTIVE)
            .build();
        User user = new User();
        user.setId(UUID.randomUUID());
        when(activeConnection.requireActive(10)).thenReturn(connection);
        when(tenantAccess.currentUser()).thenReturn(user);
        when(syncRunner.run(connection, user.getId())).thenReturn(
            new DidoxSyncResultResponse(UUID.randomUUID(), DidoxSyncRunStatus.SUCCESS, 1, 1, null)
        );

        DidoxSyncResultResponse resp = service.syncIncoming(10);

        assertEquals(DidoxSyncRunStatus.SUCCESS, resp.status());
        verify(syncRunner).assertIntegrationEnabled();
        verify(syncRunner).run(connection, user.getId());
    }
}
