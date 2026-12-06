package com.qaryati.provenance.application;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.qaryati.audit.application.AuditActorProvider;
import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.common.error.ResourceNotFoundException;
import com.qaryati.provenance.domain.Source;
import com.qaryati.provenance.infra.SourceEntity;
import com.qaryati.provenance.infra.SourceMapper;
import com.qaryati.provenance.infra.SourceRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class SourceService {

    private final SourceRepository sourceRepository;
    private final AuditService auditService;
    private final AuditActorProvider auditActorProvider;

    public SourceService(
            SourceRepository sourceRepository,
            AuditService auditService,
            AuditActorProvider auditActorProvider) {
        this.sourceRepository = sourceRepository;
        this.auditService = auditService;
        this.auditActorProvider = auditActorProvider;
    }

    public Source create(Source source) {
        SourceEntity entity = SourceMapper.toEntity(source);
        entity.setId(null);
        // the creator is the authenticated user, never a value from the request body
        entity.setCreatedBy(
                auditActorProvider.currentActorId().orElse(source.getCreatedBy()));

        SourceEntity saved = sourceRepository.save(entity);
        Source result = SourceMapper.toDomain(saved);

        auditService.record(
                AuditEntityType.SOURCE,
                result.getId(),
                AuditAction.CREATE,
                null,
                null,
                snapshot(result));

        return result;
    }

    @Transactional(readOnly = true)
    public Source getById(Long id) {
        SourceEntity entity = sourceRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Source", id));

        return SourceMapper.toDomain(entity);
    }

    @Transactional(readOnly = true)
    public List<Source> getAll() {
        return sourceRepository.findAll()
                .stream()
                .map(SourceMapper::toDomain)
                .toList();
    }

    public Source update(Long id, Source updatedSource) {
        SourceEntity existing = sourceRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Source", id));

        ObjectNode before = snapshot(SourceMapper.toDomain(existing));

        existing.setTitle(updatedSource.getTitle());
        existing.setOrganization(updatedSource.getOrganization());
        existing.setSourceType(
                updatedSource.getSourceType() == null
                        ? null
                        : updatedSource.getSourceType().name()
        );
        existing.setUrl(updatedSource.getUrl());
        existing.setPublicationDate(updatedSource.getPublicationDate());
        existing.setDescription(updatedSource.getDescription());

        SourceEntity saved = sourceRepository.save(existing);
        Source result = SourceMapper.toDomain(saved);

        auditService.record(
                AuditEntityType.SOURCE,
                id,
                AuditAction.UPDATE,
                null,
                before,
                snapshot(result));

        return result;
    }

    public void delete(Long id) {
        SourceEntity existing = sourceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Source", id));

        ObjectNode before = snapshot(SourceMapper.toDomain(existing));

        sourceRepository.delete(existing);

        auditService.record(
                AuditEntityType.SOURCE,
                id,
                AuditAction.DELETE,
                null,
                before,
                null);
    }

    private static ObjectNode snapshot(Source source) {
        ObjectNode node = JsonNodeFactory.instance.objectNode();
        String type = source.getSourceType() == null
                ? null
                : source.getSourceType().name();
        String publicationDate = source.getPublicationDate() == null
                ? null
                : source.getPublicationDate().toString();

        node.put("id", source.getId());
        node.put("title", source.getTitle());
        node.put("organization", source.getOrganization());
        node.put("source_type", type);
        node.put("url", source.getUrl());
        node.put("publication_date", publicationDate);
        node.put("description", source.getDescription());
        return node;
    }
}