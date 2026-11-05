
package com.qaryati.population.application;

import com.qaryati.common.error.ResourceNotFoundException;
import com.qaryati.population.domain.Source;
import com.qaryati.population.infra.SourceEntity;
import com.qaryati.population.infra.SourceMapper;
import com.qaryati.population.infra.SourceRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class SourceService {

    private final SourceRepository sourceRepository;

    public SourceService(SourceRepository sourceRepository) {
        this.sourceRepository = sourceRepository;
    }

    // Create a new source
    public Source create(Source source) {
        SourceEntity entity = SourceMapper.toEntity(source);
        entity.setId(null);

        SourceEntity saved = sourceRepository.save(entity);

        return SourceMapper.toDomain(saved);
    }

    // Get source by ID
    @Transactional(readOnly = true)
    public Source getById(Long id) {
        SourceEntity entity = sourceRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Source", id));

        return SourceMapper.toDomain(entity);
    }

    // Get all sources
    @Transactional(readOnly = true)
    public List<Source> getAll() {
        return sourceRepository.findAll()
                .stream()
                .map(SourceMapper::toDomain)
                .toList();
    }

    // Update source
    public Source update(Long id, Source updatedSource) {
        SourceEntity existing = sourceRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Source", id));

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

        return SourceMapper.toDomain(saved);
    }

    // Delete source
    public void delete(Long id) {
        if (!sourceRepository.existsById(id)) {
            throw new ResourceNotFoundException("Source", id);
        }

        sourceRepository.deleteById(id);
    }
}
