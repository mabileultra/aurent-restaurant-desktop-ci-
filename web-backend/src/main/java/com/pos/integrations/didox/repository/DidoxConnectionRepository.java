package com.pos.integrations.didox.repository;

import com.pos.integrations.didox.entity.DidoxConnection;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface DidoxConnectionRepository extends JpaRepository<DidoxConnection, UUID> {

    Optional<DidoxConnection> findByCompanyId(Integer companyId);

    java.util.List<DidoxConnection> findByStatus(String status);
}
