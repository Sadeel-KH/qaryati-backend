package com.qaryati.economy.application;

import com.qaryati.economy.api.EconomicActivityRequest;
import com.qaryati.economy.api.EconomicActivityResponse;
import com.qaryati.economy.domain.EconomicActivity;
import com.qaryati.economy.infra.EconomicActivityRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.NoSuchElementException;

@Service
public class EconomicActivityService {

    private final EconomicActivityRepository repository;

    public EconomicActivityService(EconomicActivityRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public Page<EconomicActivityResponse> listByVillage(Long villageId, Pageable pageable) {
        return repository.findByVillageIdAndDeletedFalse(villageId, pageable)
                .map(EconomicActivityResponse::from);
    }

    @Transactional(readOnly = true)
    public EconomicActivityResponse get(Long id) {
        return EconomicActivityResponse.from(findActive(id));
    }

    @Transactional
    public EconomicActivityResponse create(EconomicActivityRequest request, String username) {
        EconomicActivity activity = new EconomicActivity();
        apply(activity, request);
        activity.setCreatedBy(username);
        return EconomicActivityResponse.from(repository.save(activity));
    }

    @Transactional
    public EconomicActivityResponse update(Long id, EconomicActivityRequest request) {
        EconomicActivity activity = findActive(id);
        apply(activity, request);
        return EconomicActivityResponse.from(repository.save(activity));
    }

    @Transactional
    public void delete(Long id) {
        EconomicActivity activity = findActive(id);
        activity.setDeleted(true);
        repository.save(activity);
    }

    private EconomicActivity findActive(Long id) {
        return repository.findById(id)
                .filter(a -> !a.isDeleted())
                .orElseThrow(() -> new NoSuchElementException("Economic activity with id " + id + " was not found"));
    }

    private void apply(EconomicActivity activity, EconomicActivityRequest r) {
        activity.setVillageId(r.villageId());
        activity.setCategory(r.category());
        activity.setName(r.name());
        activity.setDescription(r.description());
        activity.setSourceId(r.sourceId());
    }
}