package com.qaryati.heritage.application;

import com.qaryati.common.error.ResourceNotFoundException;
import com.qaryati.config.CacheConfig;
import com.qaryati.heritage.api.HeritageItemRequest;
import com.qaryati.heritage.api.HeritageItemResponse;
import com.qaryati.heritage.domain.HeritageItem;
import com.qaryati.heritage.infra.HeritageItemRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HeritageItemService {

    private final HeritageItemRepository repository;

    public HeritageItemService(HeritageItemRepository repository) {
        this.repository = repository;
    }

    @Cacheable(cacheNames = CacheConfig.HERITAGE_ITEMS_BY_VILLAGE, key = "#villageId + '-' + #pageable")
    @Transactional(readOnly = true)
    public Page<HeritageItemResponse> listByVillage(Long villageId, Pageable pageable) {
        return repository.findByVillageIdAndDeletedFalse(villageId, pageable)
                .map(HeritageItemResponse::from);
    }

    @Transactional(readOnly = true)
    public HeritageItemResponse get(Long id) {
        return HeritageItemResponse.from(findActive(id));
    }

    @CacheEvict(cacheNames = CacheConfig.HERITAGE_ITEMS_BY_VILLAGE, allEntries = true)
    @Transactional
    public HeritageItemResponse create(HeritageItemRequest request, String username) {
        HeritageItem item = new HeritageItem();
        apply(item, request);
        item.setCreatedBy(username);
        return HeritageItemResponse.from(repository.save(item));
    }

    @CacheEvict(cacheNames = CacheConfig.HERITAGE_ITEMS_BY_VILLAGE, allEntries = true)
    @Transactional
    public HeritageItemResponse update(Long id, HeritageItemRequest request) {
        HeritageItem item = findActive(id);
        // optional check: a client that sends its version is protected from overwriting newer edits
        if (request.version() != null && !request.version().equals(item.getVersion())) {
            throw new OptimisticLockingFailureException(
                    "Heritage item " + id + " was modified by someone else");
        }
        apply(item, request);
        HeritageItem saved = repository.save(item);
        repository.flush(); // so the response carries the new version
        return HeritageItemResponse.from(saved);
    }

    @CacheEvict(cacheNames = CacheConfig.HERITAGE_ITEMS_BY_VILLAGE, allEntries = true)
    @Transactional
    public void delete(Long id) {
        HeritageItem item = findActive(id);
        item.setDeleted(true);
        repository.save(item);
    }

    private HeritageItem findActive(Long id) {
        return repository.findById(id)
                .filter(h -> !h.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Heritage item", id));
    }

    private void apply(HeritageItem item, HeritageItemRequest r) {
        item.setVillageId(r.villageId());
        item.setCategory(r.category());
        item.setName(r.name());
        item.setDescription(r.description());
        item.setSourceId(r.sourceId());
    }
}