package com.pos.integrations.didox.service;

import com.pos.integrations.didox.dto.DidoxConnectionResponse;
import com.pos.integrations.didox.dto.DidoxLoginRequest;
import com.pos.integrations.didox.dto.DidoxTimestampRequest;
import com.pos.integrations.didox.dto.DidoxTimestampResponse;

public interface DidoxConnectionService {

    DidoxConnectionResponse getConnection(Integer companyId);

    DidoxTimestampResponse attachTimestamp(Integer companyId, DidoxTimestampRequest request);

    DidoxConnectionResponse login(Integer companyId, DidoxLoginRequest request);

    void disconnect(Integer companyId);
}
