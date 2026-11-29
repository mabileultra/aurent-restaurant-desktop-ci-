package com.pos.integrations.didox.support;

import com.pos.integrations.didox.dto.DidoxInboxDocumentResponse;
import com.pos.integrations.didox.entity.DidoxInboxDocument;

public final class DidoxInboxMapper {

    private DidoxInboxMapper() {}

    public static DidoxInboxDocumentResponse toResponse(DidoxInboxDocument row) {
        return new DidoxInboxDocumentResponse(
            row.getId(),
            row.getDidoxDocId(),
            row.getDocNumber(),
            row.getDocDate(),
            row.getDocType(),
            row.getDidoxStatus(),
            row.getPartnerTin(),
            row.getPartnerName(),
            row.getContractNumber(),
            row.getTotalWithVat(),
            row.getAurentStatus(),
            row.getFetchedAt()
        );
    }
}
