package com.realestate.repository.audit;

import com.realestate.domain.entity.AuditLogEntry;

import java.util.List;

public interface AuditLogRepository {

    void insert(AuditLogEntry entry);

    List<AuditLogEntry> findRecent(int page, int size);

    long countAll();
}
