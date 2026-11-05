package com.qaryati.population.application;

import com.qaryati.population.domain.Source;
import com.qaryati.population.infra.PopulationRecordSourceEntity;
import com.qaryati.population.infra.PopulationRecordSourceRepository;
import com.qaryati.population.infra.PopulationRecordJpaRepository;
import com.qaryati.population.infra.SourceEntity;
import com.qaryati.population.infra.SourceMapper;
import com.qaryati.population.infra.SourceRepository;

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

    public PopulationRecordSourceService(
            PopulationRecordSourceRepository linkRepository,
            PopulationRecordJpaRepository populationRepository,
            SourceRepository sourceRepository) {

        this.linkRepository = linkRepository;
        this.populationRepository = populationRepository;
        this.sourceRepository = sourceRepository;
    }

    // Link a source to a population record
    public void linkSource(Long populationRecordId, Long sourceId) {

        if (!populationRepository.existsById(populationRecordId)) {
            throw new IllegalArgumentException(
                    "Population record not found: " + populationRecordId);
        }

        if (!sourceRepository.existsById(sourceId)) {
            throw new IllegalArgumentException(
                    "Source not found: " + sourceId);
        }

        if (linkRepository.existsByPopulationRecordIdAndSourceId(
                populationRecordId, sourceId)) {

            throw new IllegalStateException(
                    "This source is already linked to this population record");
        }

        PopulationRecordSourceEntity link =
                new PopulationRecordSourceEntity(populationRecordId, sourceId);

        linkRepository.save(link);
    }

    // Get all sources linked to a population record
    @Transactional(readOnly = true)
    public List<Source> getSources(Long populationRecordId) {

        if (!populationRepository.existsById(populationRecordId)) {
            throw new IllegalArgumentException(
                    "Population record not found: " + populationRecordId);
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

        if (!populationRepository.existsById(populationRecordId)) {
            throw new IllegalArgumentException(
                    "Population record not found: " + populationRecordId);
        }

        if (!sourceRepository.existsById(sourceId)) {
            throw new IllegalArgumentException(
                    "Source not found: " + sourceId);
        }

        if (!linkRepository.existsByPopulationRecordIdAndSourceId(
                populationRecordId, sourceId)) {

            throw new IllegalArgumentException(
                    "This source is not linked to this population record");
        }

        linkRepository.deleteByPopulationRecordIdAndSourceId(
                populationRecordId, sourceId);
    }
}