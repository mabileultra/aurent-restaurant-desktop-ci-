package com.pos.integrations.didox.support;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pos.exception.PosException;
import com.pos.exception.ServiceUnavailableException;
import com.pos.integrations.didox.client.DidoxIncomingDocRef;
import com.pos.integrations.didox.client.DidoxPartnerClient;
import com.pos.integrations.didox.config.DidoxProperties;
import com.pos.integrations.didox.domain.DidoxInboxAurentStatus;
import com.pos.integrations.didox.domain.DidoxSyncRunStatus;
import com.pos.integrations.didox.dto.DidoxSyncResultResponse;
import com.pos.integrations.didox.entity.DidoxConnection;
import com.pos.integrations.didox.entity.DidoxInboxDocument;
import com.pos.integrations.didox.entity.DidoxSyncHistory;
import com.pos.integrations.didox.repository.DidoxInboxDocumentRepository;
import com.pos.integrations.didox.repository.DidoxSyncHistoryRepository;
import com.pos.shared.log.LogUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Shared Didox inbox sync (manual + autosync). No tenant auth here. */
@Component
@RequiredArgsConstructor
public class DidoxInboxSyncRunner {

    private static final int PAGE_SIZE = 50;
    private static final int MAX_PAGES = 5;

    private final DidoxPartnerClient partnerClient;
    private final DidoxProperties properties;
    private final DidoxActiveConnection activeConnection;
    private final DidoxInboxDocumentRepository inboxRepository;
    private final DidoxSyncHistoryRepository syncHistoryRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public DidoxSyncResultResponse run(DidoxConnection connection, UUID triggeredByUserId) {
        Integer companyId = connection.getCompanyId();
        DidoxSyncHistory run = DidoxSyncHistory.builder()
            .id(UUID.randomUUID())
            .companyId(companyId)
            .startedAt(Instant.now())
            .status(DidoxSyncRunStatus.RUNNING)
            .fetchedCount(0)
            .upsertedCount(0)
            .triggeredByUserId(triggeredByUserId)
            .build();
        syncHistoryRepository.save(run);

        int fetched = 0;
        int upserted = 0;
        try {
            for (int page = 1; page <= MAX_PAGES; page++) {
                List<DidoxIncomingDocRef> refs = partnerClient.listIncoming(
                    connection.getUserKey(), page, PAGE_SIZE
                );
                if (refs.isEmpty()) {
                    break;
                }
                fetched += refs.size();
                for (DidoxIncomingDocRef ref : refs) {
                    upsertOne(companyId, connection.getUserKey(), ref);
                    upserted++;
                }
                if (refs.size() < PAGE_SIZE) {
                    break;
                }
            }
            run.setFetchedCount(fetched);
            run.setUpsertedCount(upserted);
            run.setStatus(DidoxSyncRunStatus.SUCCESS);
            run.setFinishedAt(Instant.now());
            syncHistoryRepository.save(run);
            LogUtil.info(
                DidoxInboxSyncRunner.class,
                "Didox sync ok companyId={} fetched={} upserted={}",
                companyId,
                fetched,
                upserted
            );
            return new DidoxSyncResultResponse(run.getId(), run.getStatus(), fetched, upserted, null);
        } catch (RuntimeException ex) {
            if (isSessionExpired(ex)) {
                activeConnection.markNeedsReauth(connection);
            }
            String msg = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
            if (msg.length() > 1000) {
                msg = msg.substring(0, 1000);
            }
            run.setFetchedCount(fetched);
            run.setUpsertedCount(upserted);
            run.setStatus(DidoxSyncRunStatus.FAILED);
            run.setErrorMessage(msg);
            run.setFinishedAt(Instant.now());
            syncHistoryRepository.save(run);
            LogUtil.warn(DidoxInboxSyncRunner.class, "Didox sync failed companyId={}: {}", companyId, msg);
            if (ex instanceof PosException || ex instanceof ServiceUnavailableException) {
                throw ex;
            }
            throw new ServiceUnavailableException("Didox sync failed: " + msg);
        }
    }

    public void assertIntegrationEnabled() {
        if (!properties.isEnabled()) {
            throw new ServiceUnavailableException("Didox integration is disabled");
        }
        if (!StringUtils.hasText(properties.getPartnerToken())) {
            throw new ServiceUnavailableException("Didox partner token is not configured");
        }
    }

    private void upsertOne(Integer companyId, String userKey, DidoxIncomingDocRef ref) {
        JsonNode detail = partnerClient.fetchDocument(userKey, ref.docId());
        String raw;
        try {
            raw = objectMapper.writeValueAsString(detail);
        } catch (JsonProcessingException ex) {
            throw new ServiceUnavailableException("Cannot serialize Didox document JSON");
        }
        DidoxInboxDocumentMeta meta = DidoxInboxDocumentMeta.from(detail, ref);
        Instant now = Instant.now();

        DidoxInboxDocument row = inboxRepository.findByCompanyIdAndDidoxDocId(companyId, ref.docId())
            .orElse(null);
        if (row == null) {
            row = DidoxInboxDocument.builder()
                .id(UUID.randomUUID())
                .companyId(companyId)
                .didoxDocId(ref.docId())
                .aurentStatus(DidoxInboxAurentStatus.NEW)
                .build();
        }

        row.setDocNumber(meta.docNumber());
        row.setDocDate(meta.docDate());
        row.setDocType(meta.docType());
        row.setDidoxStatus(meta.didoxStatus());
        row.setPartnerTin(meta.partnerTin());
        row.setPartnerName(meta.partnerName());
        row.setContractNumber(meta.contractNumber());
        row.setTotalWithVat(meta.totalWithVat());
        row.setRawJson(raw);
        row.setFetchedAt(now);
        row.setUpdatedAt(now);
        if (!StringUtils.hasText(row.getAurentStatus())) {
            row.setAurentStatus(DidoxInboxAurentStatus.NEW);
        }
        inboxRepository.save(row);
    }

    private static boolean isSessionExpired(RuntimeException ex) {
        String msg = ex.getMessage() == null ? "" : ex.getMessage().toLowerCase();
        return msg.contains("session expired") || msg.contains("reconnect");
    }
}
