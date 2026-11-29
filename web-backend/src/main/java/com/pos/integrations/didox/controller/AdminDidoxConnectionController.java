package com.pos.integrations.didox.controller;

import com.pos.config.openapi.StandardApiResponses;
import com.pos.integrations.didox.dto.DidoxConnectionResponse;
import com.pos.integrations.didox.dto.DidoxLoginRequest;
import com.pos.integrations.didox.dto.DidoxTimestampRequest;
import com.pos.integrations.didox.dto.DidoxTimestampResponse;
import com.pos.integrations.didox.service.DidoxConnectionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/companies/{companyId}/didox")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN', 'MANAGER')")
@Tag(name = "Didox Integration", description = "Общее подключение Didox (E-IMZO) для компании")
@StandardApiResponses
public class AdminDidoxConnectionController {

    private final DidoxConnectionService didoxConnectionService;

    @GetMapping("/connection")
    @Operation(summary = "Статус подключения Didox")
    public ResponseEntity<DidoxConnectionResponse> get(@PathVariable Integer companyId) {
        return ResponseEntity.ok(didoxConnectionService.getConnection(companyId));
    }

    @PostMapping("/auth/timestamp")
    @Operation(summary = "Прикрепить timestamp Didox к подписи E-IMZO")
    public ResponseEntity<DidoxTimestampResponse> timestamp(
        @PathVariable Integer companyId,
        @Valid @RequestBody DidoxTimestampRequest request
    ) {
        return ResponseEntity.ok(didoxConnectionService.attachTimestamp(companyId, request));
    }

    @PostMapping("/auth/login")
    @Operation(summary = "Обменять подпись на user-key и сохранить подключение")
    public ResponseEntity<DidoxConnectionResponse> login(
        @PathVariable Integer companyId,
        @Valid @RequestBody DidoxLoginRequest request
    ) {
        return ResponseEntity.ok(didoxConnectionService.login(companyId, request));
    }

    @DeleteMapping("/connection")
    @Operation(summary = "Отключить Didox")
    public ResponseEntity<Void> disconnect(@PathVariable Integer companyId) {
        didoxConnectionService.disconnect(companyId);
        return ResponseEntity.noContent().build();
    }
}
