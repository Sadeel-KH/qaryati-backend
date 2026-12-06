package com.qaryati.heritage.application;

import com.qaryati.common.error.ResourceNotFoundException;
import com.qaryati.config.CacheConfig;
import com.qaryati.heritage.api.HistoricalEventRequest;
import com.qaryati.heritage.api.HistoricalEventResponse;
import com.qaryati.heritage.domain.HistoricalEvent;
import com.qaryati.heritage.infra.HistoricalEventRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HistoricalEventService {

    private final HistoricalEventRepository repository;

    public HistoricalEventService(HistoricalEventRepository repository) {
        this.repository = repository;
    }

    @Cacheable(cacheNames = CacheConfig.EVENTS_BY_VILLAGE, key = "#villageId + '-' + #pageable")
    @Transactional(readOnly = true)
    public Page<HistoricalEventResponse> listByVillage(Long villageId, Pageable pageable) {
        return repository.findByVillageIdAndDeletedFalse(villageId, pageable)
                .map(HistoricalEventResponse::from);
    }

    @Transactional(readOnly = true)
    public HistoricalEventResponse get(Long id) {
        return HistoricalEventResponse.from(findActive(id));
    }

    @CacheEvict(cacheNames = CacheConfig.EVENTS_BY_VILLAGE, allEntries = true)
    @Transactional
    public HistoricalEventResponse create(HistoricalEventRequest request, String username) {
        HistoricalEvent event = new HistoricalEvent();
        apply(event, request);
        event.setCreatedBy(username);
        return HistoricalEventResponse.from(repository.save(event));
    }

    @CacheEvict(cacheNames = CacheConfig.EVENTS_BY_VILLAGE, allEntries = true)
    @Transactional
    public HistoricalEventResponse update(Long id, HistoricalEventRequest request) {
        HistoricalEvent event = findActive(id);
        // optional check: a client that sends its version is protected from overwriting newer edits
        if (request.version() != null && !request.version().equals(event.getVersion())) {
            throw new OptimisticLockingFailureException(
                    "Historical event " + id + " was modified by someone else");
        }
        apply(event, request);
        HistoricalEvent saved = repository.save(event);
        repository.flush(); // so the response carries the new version
        return HistoricalEventResponse.from(saved);
    }

    @CacheEvict(cacheNames = CacheConfig.EVENTS_BY_VILLAGE, allEntries = true)
    @Transactional
    public void delete(Long id) {
        HistoricalEvent event = findActive(id);
        event.setDeleted(true);
        repository.save(event);
    }

    private HistoricalEvent findActive(Long id) {
        return repository.findById(id)
                .filter(e -> !e.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Historical event", id));
    }

    private void apply(HistoricalEvent event, HistoricalEventRequest r) {
        event.setVillageId(r.villageId());
        event.setTitle(r.title());
        event.setDescription(r.description());
        event.setEventYear(r.eventYear());
        event.setSourceId(r.sourceId());
    }
}