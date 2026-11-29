package com.pos.integrations.didox.service.impl;

import com.pos.entity.Company;
import com.pos.entity.User;
import com.pos.exception.BadRequestException;
import com.pos.exception.ServiceUnavailableException;
import com.pos.integrations.didox.client.DidoxPartnerClient;
import com.pos.integrations.didox.config.DidoxProperties;
import com.pos.integrations.didox.domain.DidoxConnectionStatus;
import com.pos.integrations.didox.dto.DidoxConnectionResponse;
import com.pos.integrations.didox.dto.DidoxLoginRequest;
import com.pos.integrations.didox.entity.DidoxConnection;
import com.pos.integrations.didox.repository.DidoxConnectionRepository;
import com.pos.repository.CompanyRepository;
import com.pos.service.support.TenantAccessSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DidoxConnectionServiceImplTest {

    @Mock
    private DidoxConnectionRepository repository;
    @Mock
    private DidoxPartnerClient partnerClient;
    @Mock
    private TenantAccessSupport tenantAccess;
    @Mock
    private CompanyRepository companyRepository;

    private DidoxProperties properties;
    private DidoxConnectionServiceImpl service;

    @BeforeEach
    void setUp() {
        properties = new DidoxProperties();
        properties.setEnabled(true);
        properties.setPartnerToken("partner-test");
        properties.setUserKeyTtlMinutes(360);
        service = new DidoxConnectionServiceImpl(
            repository, partnerClient, properties, tenantAccess, companyRepository
        );
    }

    @Test
    void getConnectionDisconnectedWhenMissing() {
        Company company = new Company();
        company.setId(10);
        company.setTin("207119963");
        when(repository.findByCompanyId(10)).thenReturn(Optional.empty());
        when(companyRepository.findById(10)).thenReturn(Optional.of(company));
        DidoxConnectionResponse res = service.getConnection(10);
        assertFalse(res.connected());
        assertEquals("207119963", res.tin());
        verify(tenantAccess).assertCanAccessCompany(10);
    }

    @Test
    void loginUpsertsActiveConnection() {
        Company company = new Company();
        company.setId(10);
        company.setTin("207119963");
        User user = new User();
        user.setId(UUID.fromString("11111111-1111-1111-1111-111111111111"));
        when(tenantAccess.requireCompany(10)).thenReturn(company);
        when(tenantAccess.currentUser()).thenReturn(user);
        when(repository.findByCompanyId(10)).thenReturn(Optional.empty());
        when(partnerClient.exchangeAuthToken("207119963", "sig-b64")).thenReturn("user-key-uuid");
        when(repository.save(any(DidoxConnection.class))).thenAnswer(inv -> inv.getArgument(0));

        DidoxConnectionResponse res = service.login(10, new DidoxLoginRequest("207119963", "sig-b64"));

        assertTrue(res.connected());
        assertEquals(DidoxConnectionStatus.ACTIVE, res.status());
        ArgumentCaptor<DidoxConnection> cap = ArgumentCaptor.forClass(DidoxConnection.class);
        verify(repository).save(cap.capture());
        assertEquals("user-key-uuid", cap.getValue().getUserKey());
    }

    @Test
    void loginRejectsTinMismatch() {
        Company company = new Company();
        company.setId(10);
        company.setTin("111111111");
        when(tenantAccess.requireCompany(10)).thenReturn(company);
        assertThrows(
            BadRequestException.class,
            () -> service.login(10, new DidoxLoginRequest("207119963", "sig"))
        );
    }

    @Test
    void loginRejectsWhenDisabled() {
        properties.setEnabled(false);
        assertThrows(
            ServiceUnavailableException.class,
            () -> service.login(10, new DidoxLoginRequest("207119963", "sig"))
        );
    }
}
