package com.qaryati.population.application;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.common.error.ResourceNotFoundException;
import com.qaryati.population.domain.PopulationStatus;
import com.qaryati.population.infra.PopulationRecordEntity;
import com.qaryati.population.infra.PopulationRecordJpaRepository;
import com.qaryati.population.infra.PopulationRecordSourceEntity;
import com.qaryati.population.infra.PopulationRecordSourceRepository;
import com.qaryati.provenance.domain.Source;
import com.qaryati.provenance.infra.SourceEntity;
import com.qaryati.provenance.infra.SourceMapper;
import com.qaryati.provenance.infra.SourceRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class PopulationRecordSourceService {

    private final PopulationRecordSourceRepository linkRepository;
    private final PopulationRecordJpaRepository populationRepository;
    private final SourceRepository sourceRepository;
    private final AuditService auditService;

    public PopulationRecordSourceService(
            PopulationRecordSourceRepository linkRepository,
            PopulationRecordJpaRepository populationRepository,
            SourceRepository sourceRepository,
            AuditService auditService) {

        this.linkRepository = linkRepository;
        this.populationRepository = populationRepository;
        this.sourceRepository = sourceRepository;
        this.auditService = auditService;
    }

    // Link a source to a population record
    public void linkSource(Long populationRecordId, Long sourceId) {

        if (!populationRepository.existsById(populationRecordId)) {
            throw new ResourceNotFoundException("PopulationRecord", populationRecordId);
        }

        if (!sourceRepository.existsById(sourceId)) {
            throw new ResourceNotFoundException("Source", sourceId);
        }

        if (linkRepository.existsByPopulationRecordIdAndSourceId(
                populationRecordId, sourceId)) {

            throw new IllegalStateException(
                    "This source is already linked to this population record");
        }

        ObjectNode before = sourcesSnapshot(populationRecordId);

        PopulationRecordSourceEntity link =
                new PopulationRecordSourceEntity(populationRecordId, sourceId);

        linkRepository.save(link);

        auditService.record(
                AuditEntityType.POPULATION_RECORD,
                populationRecordId,
                AuditAction.UPDATE,
                null,
                before,
                sourcesSnapshot(populationRecordId));
    }

    // Check whether a population record has at least one linked source
    @Transactional(readOnly = true)
    public boolean hasSources(Long populationRecordId) {

        if (!populationRepository.existsById(populationRecordId)) {
            throw new ResourceNotFoundException("PopulationRecord", populationRecordId);
        }

        return linkRepository.existsByPopulationRecordId(populationRecordId);
    }

    // Get all sources linked to a population record
    @Transactional(readOnly = true)
    public List<Source> getSources(Long populationRecordId) {

        if (!populationRepository.existsById(populationRecordId)) {
            throw new ResourceNotFoundException("PopulationRecord", populationRecordId);
        }

        List<PopulationRecordSourceEntity> links =
                linkRepository.findByPopulationRecordId(populationRecordId);

        List<Source> sources = new ArrayList<>();

        for (PopulationRecordSourceEntity link : links) {

            SourceEntity entity = sourceRepository.findById(link.getSourceId())
                    .orElseThrow(() ->
                            new IllegalStateException("Linked source not found"));

            sources.add(SourceMapper.toDomain(entity));
        }

        return sources;
    }

    // Remove a source link from a population record
    public void unlinkSource(Long populationRecordId, Long sourceId) {

        PopulationRecordEntity populationRecord =
                populationRepository.findById(populationRecordId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "PopulationRecord", populationRecordId));

        if (!sourceRepository.existsById(sourceId)) {
            throw new ResourceNotFoundException("Source", sourceId);
        }

        if (!linkRepository.existsByPopulationRecordIdAndSourceId(
                populationRecordId, sourceId)) {

            throw new IllegalArgumentException(
                    "This source is not linked to this population record");
        }

        // A verified record must always retain at least one source.
        if (populationRecord.getStatus() == PopulationStatus.VERIFIED
                && linkRepository.findByPopulationRecordId(populationRecordId).size() == 1) {

            throw new IllegalStateException(
                    "Cannot remove the last source from a verified population record");
        }

        ObjectNode before = sourcesSnapshot(populationRecordId);

        linkRepository.deleteByPopulationRecordIdAndSourceId(
                populationRecordId, sourceId);

        auditService.record(
                AuditEntityType.POPULATION_RECORD,
                populationRecordId,
                AuditAction.UPDATE,
                null,
                before,
                sourcesSnapshot(populationRecordId));
    }

    // The ids of the sources currently linked, used as the audit before/after
    private ObjectNode sourcesSnapshot(Long populationRecordId) {
        List<Long> ids = new ArrayList<>();
        for (PopulationRecordSourceEntity link :
                linkRepository.findByPopulationRecordId(populationRecordId)) {
            ids.add(link.getSourceId());
        }
        ids.sort(null);

        ArrayNode array = JsonNodeFactory.instance.arrayNode();
        for (Long id : ids) {
            array.add(id);
        }
        ObjectNode node = JsonNodeFactory.instance.objectNode();
        node.set("source_ids", array);
        return node;
    }
}