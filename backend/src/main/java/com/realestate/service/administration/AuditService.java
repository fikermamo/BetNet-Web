package com.realestate.service.administration;

import com.realestate.domain.entity.AuditLogEntry;
import com.realestate.repository.audit.AuditLogRepository;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    public AuditService(AuditLogRepository auditLogRepository, ObjectMapper objectMapper) {
        this.auditLogRepository = auditLogRepository;
        this.objectMapper = objectMapper;
    }

    public void record(UUID actorId,
                       String action,
                       String entityType,
                       UUID entityId,
                       Map<String, Object> metadata) {
        String json = metadata == null || metadata.isEmpty()
                ? null
                : objectMapper.writeValueAsString(metadata);
        auditLogRepository.insert(new AuditLogEntry(
                UUID.randomUUID(),
                actorId,
                action,
                entityType,
                entityId,
                json,
                Instant.now()
        ));
    }
}
