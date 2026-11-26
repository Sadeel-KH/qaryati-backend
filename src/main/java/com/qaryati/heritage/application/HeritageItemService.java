package com.qaryati.heritage.application;

import com.qaryati.heritage.api.HeritageItemRequest;
import com.qaryati.heritage.api.HeritageItemResponse;
import com.qaryati.heritage.domain.HeritageItem;
import com.qaryati.heritage.infra.HeritageItemRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.NoSuchElementException;

@Service
public class HeritageItemService {

    private final HeritageItemRepository repository;

    public HeritageItemService(HeritageItemRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public Page<HeritageItemResponse> listByVillage(Long villageId, Pageable pageable) {
        return repository.findByVillageIdAndDeletedFalse(villageId, pageable)
                .map(HeritageItemResponse::from);
    }

    @Transactional(readOnly = true)
    public HeritageItemResponse get(Long id) {
        return HeritageItemResponse.from(findActive(id));
    }

    @Transactional
    public HeritageItemResponse create(HeritageItemRequest request, String username) {
        HeritageItem item = new HeritageItem();
        apply(item, request);
        item.setCreatedBy(username);
        return HeritageItemResponse.from(repository.save(item));
    }

    @Transactional
    public HeritageItemResponse update(Long id, HeritageItemRequest request) {
        HeritageItem item = findActive(id);
        apply(item, request);
        return HeritageItemResponse.from(repository.save(item));
    }

    @Transactional
    public void delete(Long id) {
        HeritageItem item = findActive(id);
        item.setDeleted(true);
        repository.save(item);
    }

    private HeritageItem findActive(Long id) {
        return repository.findById(id)
                .filter(h -> !h.isDeleted())
                .orElseThrow(() -> new NoSuchElementException("Heritage item with id " + id + " was not found"));
    }

    private void apply(HeritageItem item, HeritageItemRequest r) {
        item.setVillageId(r.villageId());
        item.setCategory(r.category());
        item.setName(r.name());
        item.setDescription(r.description());
        item.setSourceId(r.sourceId());
    }
}