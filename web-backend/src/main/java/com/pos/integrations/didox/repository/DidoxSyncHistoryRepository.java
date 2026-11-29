package com.pos.integrations.didox.repository;

import com.pos.integrations.didox.entity.DidoxSyncHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface DidoxSyncHistoryRepository extends JpaRepository<DidoxSyncHistory, UUID> {
}
