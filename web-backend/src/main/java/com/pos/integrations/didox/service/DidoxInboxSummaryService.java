package com.pos.integrations.didox.service;

import com.pos.integrations.didox.dto.DidoxInboxSummaryResponse;

public interface DidoxInboxSummaryService {

    DidoxInboxSummaryResponse summary(Integer companyId);
}
