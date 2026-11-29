package com.pos.integrations.didox.repository;

import com.pos.integrations.didox.entity.DidoxSignatureOperation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface DidoxSignatureOperationRepository extends JpaRepository<DidoxSignatureOperation, UUID> {

    Optional<DidoxSignatureOperation> findFirstByInboxDocumentIdAndOperationAndStatusOrderByCreatedAtDesc(
        UUID inboxDocumentId,
        String operation,
        String status
    );
}
