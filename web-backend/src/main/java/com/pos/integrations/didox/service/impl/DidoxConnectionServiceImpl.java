package com.pos.integrations.didox.service.impl;

import com.pos.entity.Company;
import com.pos.entity.User;
import com.pos.exception.PosExceptions;
import com.pos.exception.ServiceUnavailableException;
import com.pos.integrations.didox.client.DidoxPartnerClient;
import com.pos.integrations.didox.config.DidoxProperties;
import com.pos.integrations.didox.domain.DidoxConnectionStatus;
import com.pos.integrations.didox.dto.DidoxConnectionResponse;
import com.pos.integrations.didox.dto.DidoxLoginRequest;
import com.pos.integrations.didox.dto.DidoxTimestampRequest;
import com.pos.integrations.didox.dto.DidoxTimestampResponse;
import com.pos.integrations.didox.entity.DidoxConnection;
import com.pos.integrations.didox.repository.DidoxConnectionRepository;
import com.pos.integrations.didox.service.DidoxConnectionService;
import com.pos.integrations.didox.support.DidoxTinNormalize;
import com.pos.integrations.didox.support.DidoxUserKeyMask;
import com.pos.repository.CompanyRepository;
import com.pos.service.support.TenantAccessSupport;
import com.pos.shared.log.LogUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class DidoxConnectionServiceImpl implements DidoxConnectionService {

    private final DidoxConnectionRepository repository;
    private final DidoxPartnerClient partnerClient;
    private final DidoxProperties properties;
    private final TenantAccessSupport tenantAccess;
    private final CompanyRepository companyRepository;

    @Override
    @Transactional(readOnly = true)
    public DidoxConnectionResponse getConnection(Integer companyId) {
        Integer id = requireAccessibleCompany(companyId);
        return repository.findByCompanyId(id)
            .filter(row -> !DidoxConnectionStatus.DISABLED.equals(row.getStatus()))
            .map(this::toResponse)
            .orElseGet(() -> disconnectedWithCompanyTin(id));
    }

    private DidoxConnectionResponse disconnectedWithCompanyTin(Integer companyId) {
        String tin = companyRepository.findById(companyId)
            .map(Company::getTin)
            .orElse(null);
        return new DidoxConnectionResponse(false, null, tin, null, null, null, false);
    }

    @Override
    public DidoxTimestampResponse attachTimestamp(Integer companyId, DidoxTimestampRequest request) {
        requireAccessibleCompany(companyId);
        assertEnabled();
        if (request == null || !StringUtils.hasText(request.pkcs7()) || !StringUtils.hasText(request.signatureHex())) {
            throw PosExceptions.badRequest("E-IMZO signature payload is required");
        }
        String token = partnerClient.attachTimestamp(request.pkcs7().trim(), request.signatureHex().trim());
        return new DidoxTimestampResponse(token);
    }

    @Override
    public DidoxConnectionResponse login(Integer companyId, DidoxLoginRequest request) {
        Integer id = requireAccessibleCompany(companyId);
        assertEnabled();
        if (request == null || !StringUtils.hasText(request.signature())) {
            throw PosExceptions.badRequest("E-IMZO signature is required");
        }
        String tin = DidoxTinNormalize.normalize(request.tin());
        if (!StringUtils.hasText(tin)) {
            throw PosExceptions.badRequest("Company TIN is required");
        }
        if (!DidoxTinNormalize.isValid(tin)) {
            throw PosExceptions.badRequest("Invalid company TIN");
        }

        Company company = tenantAccess.requireCompany(id);
        String companyTin = DidoxTinNormalize.normalize(company.getTin());
        if (StringUtils.hasText(companyTin) && !companyTin.equals(tin)) {
            throw PosExceptions.badRequest("TIN does not match company profile", "tin", tin);
        }
        if (!StringUtils.hasText(companyTin)) {
            company.setTin(tin);
            company.setUpdatedAt(Instant.now());
            companyRepository.save(company);
        }

        String userKey = partnerClient.exchangeAuthToken(tin, request.signature().trim());
        Instant now = Instant.now();
        Instant expires = now.plus(properties.getUserKeyTtlMinutes(), ChronoUnit.MINUTES);
        User actor = tenantAccess.currentUser();

        DidoxConnection row = repository.findByCompanyId(id).orElseGet(() -> {
            DidoxConnection created = new DidoxConnection();
            created.setId(UUID.randomUUID());
            created.setCompanyId(id);
            return created;
        });
        row.setTin(tin);
        row.setUserKey(userKey);
        row.setStatus(DidoxConnectionStatus.ACTIVE);
        row.setTokenExpiresAt(expires);
        row.setConnectedAt(now);
        row.setUpdatedAt(now);
        row.setConnectedByUserId(actor != null ? actor.getId() : null);
        repository.save(row);

        LogUtil.info(DidoxConnectionServiceImpl.class, "Didox connected companyId={} tin={}", id, tin);
        return toResponse(row);
    }

    @Override
    public void disconnect(Integer companyId) {
        Integer id = requireAccessibleCompany(companyId);
        DidoxConnection row = repository.findByCompanyId(id)
            .orElseThrow(() -> PosExceptions.notFound("DidoxConnection", id));
        row.setStatus(DidoxConnectionStatus.DISABLED);
        row.setUserKey("");
        row.setTokenExpiresAt(null);
        row.setUpdatedAt(Instant.now());
        repository.save(row);
        LogUtil.info(DidoxConnectionServiceImpl.class, "Didox disconnected companyId={}", id);
    }

    private Integer requireAccessibleCompany(Integer companyId) {
        if (companyId == null) {
            throw PosExceptions.badRequest("Company is required");
        }
        tenantAccess.assertCanAccessCompany(companyId);
        return companyId;
    }

    private void assertEnabled() {
        if (!properties.isEnabled()) {
            throw new ServiceUnavailableException("Didox integration is disabled");
        }
        if (!StringUtils.hasText(properties.getPartnerToken())) {
            throw new ServiceUnavailableException("Didox partner token is not configured");
        }
    }

    private DidoxConnectionResponse toResponse(DidoxConnection row) {
        boolean needsReauth = DidoxConnectionStatus.NEEDS_REAUTH.equals(row.getStatus());
        boolean connected = DidoxConnectionStatus.ACTIVE.equals(row.getStatus()) || needsReauth;
        return new DidoxConnectionResponse(
            connected,
            row.getStatus(),
            row.getTin(),
            DidoxUserKeyMask.mask(row.getUserKey()),
            row.getTokenExpiresAt(),
            row.getConnectedAt(),
            needsReauth
        );
    }
}
