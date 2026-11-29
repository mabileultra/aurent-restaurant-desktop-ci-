package com.pos.integrations.didox.service.impl;

import com.pos.integrations.didox.config.DidoxProperties;
import com.pos.integrations.didox.domain.DidoxConnectionStatus;
import com.pos.integrations.didox.entity.DidoxConnection;
import com.pos.integrations.didox.repository.DidoxConnectionRepository;
import com.pos.integrations.didox.service.DidoxInboxAutosyncService;
import com.pos.integrations.didox.support.DidoxInboxSyncRunner;
import com.pos.shared.log.LogUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DidoxInboxAutosyncServiceImpl implements DidoxInboxAutosyncService {

    private final DidoxProperties properties;
    private final DidoxConnectionRepository connectionRepository;
    private final DidoxInboxSyncRunner syncRunner;

    @Override
    public int syncActiveCompanies() {
        if (!properties.isEnabled() || !properties.isAutosyncEnabled()) {
            return 0;
        }
        if (!StringUtils.hasText(properties.getPartnerToken())) {
            LogUtil.warn(DidoxInboxAutosyncServiceImpl.class, "Didox autosync skipped: partner token missing");
            return 0;
        }
        List<DidoxConnection> active = connectionRepository.findByStatus(DidoxConnectionStatus.ACTIVE);
        int max = Math.max(1, properties.getAutosyncMaxCompanies());
        int attempted = 0;
        int ok = 0;
        for (DidoxConnection conn : active) {
            if (attempted >= max) {
                break;
            }
            if (!StringUtils.hasText(conn.getUserKey())) {
                continue;
            }
            attempted++;
            try {
                syncRunner.run(conn, null);
                ok++;
            } catch (RuntimeException ex) {
                LogUtil.warn(
                    DidoxInboxAutosyncServiceImpl.class,
                    "Didox autosync companyId={} failed: {}",
                    conn.getCompanyId(),
                    ex.getMessage()
                );
            }
        }
        if (attempted > 0) {
            LogUtil.info(
                DidoxInboxAutosyncServiceImpl.class,
                "Didox autosync done attempted={} ok={}",
                attempted,
                ok
            );
        }
        return attempted;
    }
}
