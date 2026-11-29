package com.pos.integrations.didox.support;

import com.pos.integrations.didox.entity.DidoxSignatureOperation;
import com.pos.integrations.didox.repository.DidoxSignatureOperationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class DidoxSignatureOpWriter {

    private final DidoxSignatureOperationRepository repository;

    public DidoxSignatureOperation write(
        Integer companyId,
        UUID inboxId,
        String didoxDocId,
        String operation,
        String status,
        String comment,
        String errorMessage,
        UUID userId
    ) {
        String err = errorMessage;
        if (StringUtils.hasText(err) && err.length() > 1000) {
            err = err.substring(0, 1000);
        }
        String cmt = comment;
        if (StringUtils.hasText(cmt) && cmt.length() > 1000) {
            cmt = cmt.substring(0, 1000);
        }
        DidoxSignatureOperation row = DidoxSignatureOperation.builder()
            .id(UUID.randomUUID())
            .companyId(companyId)
            .inboxDocumentId(inboxId)
            .didoxDocId(didoxDocId)
            .operation(operation)
            .status(status)
            .comment(cmt)
            .errorMessage(err)
            .createdAt(Instant.now())
            .createdByUserId(userId)
            .build();
        return repository.save(row);
    }
}
