package com.pos.integrations.didox.service;

import com.pos.integrations.didox.dto.DidoxAcceptResponse;
import com.pos.integrations.didox.dto.DidoxCompleteAcceptRequest;

import java.util.UUID;

public interface DidoxInboxCompleteAcceptService {

    DidoxAcceptResponse complete(Integer companyId, UUID inboxId, DidoxCompleteAcceptRequest request);
}
