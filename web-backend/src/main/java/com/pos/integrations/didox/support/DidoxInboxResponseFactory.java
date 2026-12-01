package com.pos.integrations.didox.support;

import com.pos.integrations.didox.dto.DidoxInboxDocumentResponse;
import com.pos.integrations.didox.entity.DidoxDocumentReceipt;
import com.pos.integrations.didox.entity.DidoxInboxDocument;
import com.pos.integrations.didox.repository.DidoxDocumentReceiptRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Maps inbox rows and attaches linked stock receipt (if accept/import already ran). */
@Component
@RequiredArgsConstructor
public class DidoxInboxResponseFactory {

    private final DidoxDocumentReceiptRepository receiptLinkRepository;

    public DidoxInboxDocumentResponse of(DidoxInboxDocument row) {
        DidoxDocumentReceipt link = receiptLinkRepository.findByInboxDocumentId(row.getId()).orElse(null);
        return DidoxInboxMapper.toResponse(row, link);
    }

    public Page<DidoxInboxDocumentResponse> mapPage(Page<DidoxInboxDocument> page) {
        List<DidoxInboxDocument> content = page.getContent();
        if (content.isEmpty()) {
            return page.map(DidoxInboxMapper::toResponse);
        }
        List<UUID> ids = content.stream().map(DidoxInboxDocument::getId).toList();
        Map<UUID, DidoxDocumentReceipt> byInbox = receiptLinkRepository.findByInboxDocumentIdIn(ids).stream()
            .collect(Collectors.toMap(
                DidoxDocumentReceipt::getInboxDocumentId,
                Function.identity(),
                (a, b) -> a
            ));
        return page.map(row -> DidoxInboxMapper.toResponse(row, byInbox.get(row.getId())));
    }
}
