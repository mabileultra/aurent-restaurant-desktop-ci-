package com.pos.integrations.didox.repository;

import com.pos.integrations.didox.entity.DidoxDocumentReceipt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DidoxDocumentReceiptRepository extends JpaRepository<DidoxDocumentReceipt, UUID> {

    Optional<DidoxDocumentReceipt> findByInboxDocumentId(UUID inboxDocumentId);

    List<DidoxDocumentReceipt> findByInboxDocumentIdIn(Collection<UUID> inboxDocumentIds);
}
