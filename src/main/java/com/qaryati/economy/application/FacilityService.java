package com.qaryati.economy.application;

import com.qaryati.economy.api.FacilityRequest;
import com.qaryati.economy.api.FacilityResponse;
import com.qaryati.economy.domain.Facility;
import com.qaryati.economy.infra.FacilityRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.NoSuchElementException;

@Service
public class FacilityService {

    private final FacilityRepository repository;

    public FacilityService(FacilityRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public Page<FacilityResponse> listByVillage(Long villageId, Pageable pageable) {
        return repository.findByVillageIdAndDeletedFalse(villageId, pageable)
                .map(FacilityResponse::from);
    }

    @Transactional(readOnly = true)
    public FacilityResponse get(Long id) {
        return FacilityResponse.from(findActive(id));
    }

    @Transactional
    public FacilityResponse create(FacilityRequest request, String username) {
        Facility facility = new Facility();
        apply(facility, request);
        facility.setCreatedBy(username);
        return FacilityResponse.from(repository.save(facility));
    }

    @Transactional
    public FacilityResponse update(Long id, FacilityRequest request) {
        Facility facility = findActive(id);
        apply(facility, request);
        return FacilityResponse.from(repository.save(facility));
    }

    @Transactional
    public void delete(Long id) {
        Facility facility = findActive(id);
        facility.setDeleted(true);
        repository.save(facility);
    }

    private Facility findActive(Long id) {
        return repository.findById(id)
                .filter(f -> !f.isDeleted())
                .orElseThrow(() -> new NoSuchElementException("Facility with id " + id + " was not found"));
    }

    private void apply(Facility facility, FacilityRequest r) {
        facility.setVillageId(r.villageId());
        facility.setFacilityType(r.facilityType());
        facility.setName(r.name());
        facility.setDescription(r.description());
        facility.setSourceId(r.sourceId());
    }
}