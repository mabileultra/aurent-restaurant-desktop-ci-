package com.pos.integrations.didox.service;

import com.pos.integrations.didox.dto.DidoxRejectChallengeRequest;
import com.pos.integrations.didox.dto.DidoxRejectChallengeResponse;
import com.pos.integrations.didox.dto.DidoxRejectRequest;
import com.pos.integrations.didox.dto.DidoxSignChallengeResponse;
import com.pos.integrations.didox.dto.DidoxSignRequest;
import com.pos.integrations.didox.dto.DidoxSignatureResponse;

import java.util.UUID;

public interface DidoxInboxSignService {

    DidoxSignChallengeResponse signChallenge(Integer companyId, UUID inboxId);

    DidoxSignatureResponse sign(Integer companyId, UUID inboxId, DidoxSignRequest request);

    DidoxRejectChallengeResponse rejectChallenge(
        Integer companyId,
        UUID inboxId,
        DidoxRejectChallengeRequest request
    );

    DidoxSignatureResponse reject(Integer companyId, UUID inboxId, DidoxRejectRequest request);
}
