
package com.qaryati.provenance.application;

import com.qaryati.common.error.ResourceNotFoundException;
import com.qaryati.provenance.domain.Source;
import com.qaryati.provenance.infra.SourceEntity;
import com.qaryati.provenance.infra.SourceMapper;
import com.qaryati.provenance.infra.SourceRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

@Service
@Transactional
public class SourceService {

    private final SourceRepository sourceRepository;

    public SourceService(SourceRepository sourceRepository) {
        this.sourceRepository = sourceRepository;
    }

    public Source create(Source source) {
        SourceEntity entity = SourceMapper.toEntity(source);
        entity.setId(null);
        entity.setCreatedBy(source.getCreatedBy());

        SourceEntity saved = sourceRepository.save(entity);

        return SourceMapper.toDomain(saved);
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
    @Transactional(readOnly = true)
public Page<Source> getAll(Pageable pageable) {
    return sourceRepository.findAll(pageable)
            .map(SourceMapper::toDomain);
}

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

    public void delete(Long id) {
        SourceEntity existing = sourceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Source", id));
        sourceRepository.delete(existing);
    }
}
