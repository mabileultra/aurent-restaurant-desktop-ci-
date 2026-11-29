package com.pos.integrations.didox.service;

import com.pos.integrations.didox.dto.DidoxAcceptRequest;
import com.pos.integrations.didox.dto.DidoxAcceptResponse;

import java.util.UUID;

public interface DidoxInboxAcceptService {

    DidoxAcceptResponse accept(Integer companyId, UUID inboxId, DidoxAcceptRequest request);
}
