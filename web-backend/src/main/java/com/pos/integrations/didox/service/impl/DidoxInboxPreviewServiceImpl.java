package com.pos.integrations.didox.service.impl;

import com.pos.entity.Store;
import com.pos.exception.PosExceptions;
import com.pos.integrations.didox.dto.DidoxInboxLinePreview;
import com.pos.integrations.didox.dto.DidoxInboxPreviewResponse;
import com.pos.integrations.didox.entity.DidoxInboxDocument;
import com.pos.integrations.didox.repository.DidoxInboxDocumentRepository;
import com.pos.integrations.didox.service.DidoxInboxPreviewService;
import com.pos.integrations.didox.support.DidoxGroceryLineMatcher;
import com.pos.integrations.didox.support.DidoxInboxLineParser;
import com.pos.integrations.didox.support.DidoxInboxResponseFactory;
import com.pos.integrations.didox.support.DidoxPharmacyLinePreview;
import com.pos.repository.StoreRepository;
import com.pos.service.support.CatalogIsolationSupport;
import com.pos.service.support.TenantAccessSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DidoxInboxPreviewServiceImpl implements DidoxInboxPreviewService {

    private final DidoxInboxDocumentRepository inboxRepository;
    private final StoreRepository storeRepository;
    private final TenantAccessSupport tenantAccess;
    private final CatalogIsolationSupport catalogIsolation;
    private final DidoxInboxLineParser lineParser;
    private final DidoxGroceryLineMatcher groceryMatcher;
    private final DidoxPharmacyLinePreview pharmacyPreview;
    private final DidoxInboxResponseFactory inboxResponseFactory;

    @Override
    public DidoxInboxPreviewResponse preview(Integer companyId, UUID inboxId, Integer storeId) {
        Integer cid = requireCompany(companyId);
        if (storeId == null) {
            throw PosExceptions.badRequest("storeId is required for preview");
        }
        Store store = storeRepository.findByIdWithCompany(storeId)
            .orElseThrow(() -> PosExceptions.notFound("Store", storeId));
        tenantAccess.assertCanAccessStore(store);
        if (store.getCompany() == null || !cid.equals(store.getCompany().getId())) {
            throw PosExceptions.badRequest("Store does not belong to this company");
        }

        DidoxInboxDocument doc = inboxRepository.findByIdAndCompanyId(inboxId, cid)
            .orElseThrow(() -> PosExceptions.notFound("DidoxInboxDocument", inboxId));

        List<Map<String, String>> rows = lineParser.parseRows(doc.getRawJson());
        boolean pharmacy = catalogIsolation.isPharmacyStore(store);
        String vertical = pharmacy ? "PHARMACY" : "GROCERY";

        List<DidoxInboxLinePreview> lines = new ArrayList<>(rows.size());
        int i = 0;
        for (Map<String, String> row : rows) {
            i++;
            int rowNum = i;
            if (pharmacy) {
                lines.add(pharmacyPreview.toLine(rowNum, row));
            } else {
                lines.add(groceryMatcher.match(cid, rowNum, row));
            }
        }

        return new DidoxInboxPreviewResponse(
            inboxResponseFactory.of(doc),
            store.getId(),
            store.getName(),
            store.getBusinessType(),
            vertical,
            lines
        );
    }

    private Integer requireCompany(Integer companyId) {
        if (companyId == null) {
            throw PosExceptions.badRequest("Company is required");
        }
        tenantAccess.assertCanAccessCompany(companyId);
        return companyId;
    }
}
