package com.pos.integrations.didox.repository;

import com.pos.integrations.didox.entity.DidoxInboxDocument;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface DidoxInboxDocumentRepository extends JpaRepository<DidoxInboxDocument, UUID> {

    Optional<DidoxInboxDocument> findByCompanyIdAndDidoxDocId(Integer companyId, String didoxDocId);

    Page<DidoxInboxDocument> findByCompanyIdOrderByDocDateDescFetchedAtDesc(Integer companyId, Pageable pageable);

    Optional<DidoxInboxDocument> findByIdAndCompanyId(UUID id, Integer companyId);

    long countByCompanyIdAndAurentStatus(Integer companyId, String aurentStatus);
}
