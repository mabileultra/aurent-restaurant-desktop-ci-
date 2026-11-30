package com.pos.integrations.didox.controller;

import com.pos.config.openapi.StandardApiResponses;
import com.pos.integrations.didox.dto.DidoxAcceptRequest;
import com.pos.integrations.didox.dto.DidoxAcceptResponse;
import com.pos.integrations.didox.dto.DidoxCompleteAcceptRequest;
import com.pos.integrations.didox.dto.DidoxInboxDetailResponse;
import com.pos.integrations.didox.dto.DidoxInboxDocumentResponse;
import com.pos.integrations.didox.dto.DidoxInboxPreviewResponse;
import com.pos.integrations.didox.dto.DidoxInboxSummaryResponse;
import com.pos.integrations.didox.dto.DidoxSyncResultResponse;
import com.pos.integrations.didox.service.DidoxInboxAcceptService;
import com.pos.integrations.didox.service.DidoxInboxCompleteAcceptService;
import com.pos.integrations.didox.service.DidoxInboxPreviewService;
import com.pos.integrations.didox.service.DidoxInboxService;
import com.pos.integrations.didox.service.DidoxInboxSummaryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/admin/companies/{companyId}/didox/inbox")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN', 'MANAGER')")
@Tag(name = "Didox Inbox", description = "Входящие ЭСФ Didox (company-wide)")
@StandardApiResponses
public class AdminDidoxInboxController {

    private final DidoxInboxService didoxInboxService;
    private final DidoxInboxPreviewService didoxInboxPreviewService;
    private final DidoxInboxAcceptService didoxInboxAcceptService;
    private final DidoxInboxCompleteAcceptService didoxInboxCompleteAcceptService;
    private final DidoxInboxSummaryService didoxInboxSummaryService;

    @PostMapping("/sync")
    @Operation(summary = "Ручная синхронизация входящих ЭСФ")
    public ResponseEntity<DidoxSyncResultResponse> sync(@PathVariable Integer companyId) {
        return ResponseEntity.ok(didoxInboxService.syncIncoming(companyId));
    }

    @GetMapping("/summary")
    @Operation(summary = "Badge: число NEW + NEEDS_REAUTH")
    public ResponseEntity<DidoxInboxSummaryResponse> summary(@PathVariable Integer companyId) {
        return ResponseEntity.ok(didoxInboxSummaryService.summary(companyId));
    }

    @GetMapping
    @Operation(summary = "Список входящих ЭСФ в Aurent")
    public ResponseEntity<Page<DidoxInboxDocumentResponse>> list(
        @PathVariable Integer companyId,
        @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(didoxInboxService.list(companyId, pageable));
    }

    @GetMapping("/{inboxId}")
    @Operation(summary = "Детали входящего документа + raw JSON")
    public ResponseEntity<DidoxInboxDetailResponse> get(
        @PathVariable Integer companyId,
        @PathVariable UUID inboxId
    ) {
        return ResponseEntity.ok(didoxInboxService.get(companyId, inboxId));
    }

    @GetMapping("/{inboxId}/preview")
    @Operation(summary = "Превью позиций + матч каталога по складу")
    public ResponseEntity<DidoxInboxPreviewResponse> preview(
        @PathVariable Integer companyId,
        @PathVariable UUID inboxId,
        @RequestParam Integer storeId
    ) {
        return ResponseEntity.ok(didoxInboxPreviewService.preview(companyId, inboxId, storeId));
    }

    @PostMapping("/{inboxId}/accept")
    @Operation(summary = "Pharmacy: prepare DRAFT приход (без ACCEPTED). Grocery: use import + complete-accept")
    public ResponseEntity<DidoxAcceptResponse> accept(
        @PathVariable Integer companyId,
        @PathVariable UUID inboxId,
        @Valid @RequestBody DidoxAcceptRequest request
    ) {
        return ResponseEntity.ok(didoxInboxAcceptService.accept(companyId, inboxId, request));
    }

    @PostMapping("/{inboxId}/complete-accept")
    @Operation(summary = "После импорта: связать ЭСФ с приходом и поставить ACCEPTED")
    public ResponseEntity<DidoxAcceptResponse> completeAccept(
        @PathVariable Integer companyId,
        @PathVariable UUID inboxId,
        @Valid @RequestBody DidoxCompleteAcceptRequest request
    ) {
        return ResponseEntity.ok(didoxInboxCompleteAcceptService.complete(companyId, inboxId, request));
    }
}

