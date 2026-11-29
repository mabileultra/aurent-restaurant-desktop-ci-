package com.pos.integrations.didox.controller;

import com.pos.config.openapi.StandardApiResponses;
import com.pos.integrations.didox.dto.DidoxRejectChallengeRequest;
import com.pos.integrations.didox.dto.DidoxRejectChallengeResponse;
import com.pos.integrations.didox.dto.DidoxRejectRequest;
import com.pos.integrations.didox.dto.DidoxSignChallengeResponse;
import com.pos.integrations.didox.dto.DidoxSignRequest;
import com.pos.integrations.didox.dto.DidoxSignatureResponse;
import com.pos.integrations.didox.service.DidoxInboxSignService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/admin/companies/{companyId}/didox/inbox/{inboxId}")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN', 'MANAGER')")
@Tag(name = "Didox Sign", description = "Юр. подпись / отказ ЭСФ в Didox (E-IMZO)")
@StandardApiResponses
public class AdminDidoxSignController {

    private final DidoxInboxSignService didoxInboxSignService;

    @GetMapping("/sign/challenge")
    @Operation(summary = "Данные для юр. подписи входящего (documentBase64 + toSign)")
    public ResponseEntity<DidoxSignChallengeResponse> signChallenge(
        @PathVariable Integer companyId,
        @PathVariable UUID inboxId
    ) {
        return ResponseEntity.ok(didoxInboxSignService.signChallenge(companyId, inboxId));
    }

    @PostMapping("/sign")
    @Operation(summary = "Завершить юр. подпись (timestamped signature → join → Didox sign)")
    public ResponseEntity<DidoxSignatureResponse> sign(
        @PathVariable Integer companyId,
        @PathVariable UUID inboxId,
        @Valid @RequestBody DidoxSignRequest request
    ) {
        return ResponseEntity.ok(didoxInboxSignService.sign(companyId, inboxId, request));
    }

    @PostMapping("/reject/challenge")
    @Operation(summary = "Данные для отказа (tosign reject → dataToSign base64)")
    public ResponseEntity<DidoxRejectChallengeResponse> rejectChallenge(
        @PathVariable Integer companyId,
        @PathVariable UUID inboxId,
        @Valid @RequestBody DidoxRejectChallengeRequest request
    ) {
        return ResponseEntity.ok(didoxInboxSignService.rejectChallenge(companyId, inboxId, request));
    }

    @PostMapping("/reject")
    @Operation(summary = "Отклонить ЭСФ в Didox")
    public ResponseEntity<DidoxSignatureResponse> reject(
        @PathVariable Integer companyId,
        @PathVariable UUID inboxId,
        @Valid @RequestBody DidoxRejectRequest request
    ) {
        return ResponseEntity.ok(didoxInboxSignService.reject(companyId, inboxId, request));
    }
}
