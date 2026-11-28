package com.qaryati.heritage.application;

import com.qaryati.config.CacheConfig;
import com.qaryati.heritage.api.LandmarkRequest;
import com.qaryati.heritage.api.LandmarkResponse;
import com.qaryati.heritage.domain.Landmark;
import com.qaryati.heritage.infra.LandmarkRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.NoSuchElementException;

@Service
public class LandmarkService {

    private final LandmarkRepository repository;

    public LandmarkService(LandmarkRepository repository) {
        this.repository = repository;
    }

    @Cacheable(cacheNames = CacheConfig.LANDMARKS_BY_VILLAGE, key = "#villageId + '-' + #pageable")
    @Transactional(readOnly = true)
    public Page<LandmarkResponse> listByVillage(Long villageId, Pageable pageable) {
        return repository.findByVillageIdAndDeletedFalse(villageId, pageable)
                .map(LandmarkResponse::from);
    }

    @Transactional(readOnly = true)
    public LandmarkResponse get(Long id) {
        return LandmarkResponse.from(findActive(id));
    }

    @CacheEvict(cacheNames = CacheConfig.LANDMARKS_BY_VILLAGE, allEntries = true)
    @Transactional
    public LandmarkResponse create(LandmarkRequest request, String username) {
        Landmark landmark = new Landmark();
        apply(landmark, request);
        landmark.setCreatedBy(username);
        return LandmarkResponse.from(repository.save(landmark));
    }

    @CacheEvict(cacheNames = CacheConfig.LANDMARKS_BY_VILLAGE, allEntries = true)
    @Transactional
    public LandmarkResponse update(Long id, LandmarkRequest request) {
        Landmark landmark = findActive(id);
        apply(landmark, request);
        return LandmarkResponse.from(repository.save(landmark));
    }

    @CacheEvict(cacheNames = CacheConfig.LANDMARKS_BY_VILLAGE, allEntries = true)
    @Transactional
    public void delete(Long id) {
        Landmark landmark = findActive(id);
        landmark.setDeleted(true); // soft delete
        repository.save(landmark);
    }

    private Landmark findActive(Long id) {
        return repository.findById(id)
                .filter(l -> !l.isDeleted())
                .orElseThrow(() -> new NoSuchElementException("Landmark with id " + id + " was not found"));
    }

    private void apply(Landmark landmark, LandmarkRequest r) {
        landmark.setVillageId(r.villageId());
        landmark.setNameAr(r.nameAr());
        landmark.setNameEn(r.nameEn());
        landmark.setLandmarkType(r.landmarkType());
        landmark.setDescription(r.description());
        landmark.setLatitude(r.latitude());
        landmark.setLongitude(r.longitude());
        landmark.setSourceId(r.sourceId());
    }
}