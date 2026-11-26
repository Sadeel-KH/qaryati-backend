package com.qaryati.heritage.application;

import com.qaryati.heritage.api.HistoricalEventRequest;
import com.qaryati.heritage.api.HistoricalEventResponse;
import com.qaryati.heritage.domain.HistoricalEvent;
import com.qaryati.heritage.infra.HistoricalEventRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.NoSuchElementException;

@Service
public class HistoricalEventService {

    private final HistoricalEventRepository repository;

    public HistoricalEventService(HistoricalEventRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public Page<HistoricalEventResponse> listByVillage(Long villageId, Pageable pageable) {
        return repository.findByVillageIdAndDeletedFalse(villageId, pageable)
                .map(HistoricalEventResponse::from);
    }

    @Transactional(readOnly = true)
    public HistoricalEventResponse get(Long id) {
        return HistoricalEventResponse.from(findActive(id));
    }

    @Transactional
    public HistoricalEventResponse create(HistoricalEventRequest request, String username) {
        HistoricalEvent event = new HistoricalEvent();
        apply(event, request);
        event.setCreatedBy(username);
        return HistoricalEventResponse.from(repository.save(event));
    }

    @Transactional
    public HistoricalEventResponse update(Long id, HistoricalEventRequest request) {
        HistoricalEvent event = findActive(id);
        apply(event, request);
        return HistoricalEventResponse.from(repository.save(event));
    }

    @Transactional
    public void delete(Long id) {
        HistoricalEvent event = findActive(id);
        event.setDeleted(true);
        repository.save(event);
    }

    private HistoricalEvent findActive(Long id) {
        return repository.findById(id)
                .filter(e -> !e.isDeleted())
                .orElseThrow(() -> new NoSuchElementException("Historical event with id " + id + " was not found"));
    }

    private void apply(HistoricalEvent event, HistoricalEventRequest r) {
        event.setVillageId(r.villageId());
        event.setTitle(r.title());
        event.setDescription(r.description());
        event.setEventYear(r.eventYear());
        event.setSourceId(r.sourceId());
    }
}