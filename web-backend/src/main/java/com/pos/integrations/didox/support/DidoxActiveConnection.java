package com.pos.integrations.didox.support;

import com.pos.exception.PosExceptions;
import com.pos.integrations.didox.domain.DidoxConnectionStatus;
import com.pos.integrations.didox.entity.DidoxConnection;
import com.pos.integrations.didox.repository.DidoxConnectionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@RequiredArgsConstructor
public class DidoxActiveConnection {

    private final DidoxConnectionRepository connectionRepository;

    public DidoxConnection requireActive(Integer companyId) {
        DidoxConnection row = connectionRepository.findByCompanyId(companyId)
            .orElseThrow(() -> PosExceptions.badRequest("Didox is not connected for this company"));
        if (!DidoxConnectionStatus.ACTIVE.equals(row.getStatus())
            && !DidoxConnectionStatus.NEEDS_REAUTH.equals(row.getStatus())) {
            throw PosExceptions.badRequest("Didox is not connected for this company");
        }
        if (!StringUtils.hasText(row.getUserKey())) {
            throw PosExceptions.badRequest("Didox session expired, reconnect via E-IMZO");
        }
        if (DidoxConnectionStatus.NEEDS_REAUTH.equals(row.getStatus())) {
            throw PosExceptions.badRequest("Didox session expired, reconnect via E-IMZO");
        }
        return row;
    }

    public void markNeedsReauth(DidoxConnection row) {
        row.setStatus(DidoxConnectionStatus.NEEDS_REAUTH);
        connectionRepository.save(row);
    }
}
