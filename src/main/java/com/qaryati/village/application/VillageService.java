package com.qaryati.village.application;
import com.qaryati.village.api.VillagePageResponse;
import com.qaryati.village.infra.VillageSpecifications;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import com.qaryati.village.api.NearbyVillageResponse;
import java.util.List;
import java.util.Set;
import com.qaryati.config.CacheConfig;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;

import com.qaryati.common.error.ResourceNotFoundException;
import com.qaryati.village.api.VillageCreateRequest;
import com.qaryati.village.api.VillageResponse;
import com.qaryati.village.api.VillageUpdateRequest;
import com.qaryati.village.domain.Governorate;
import com.qaryati.village.domain.LocalAuthority;
import com.qaryati.village.domain.Village;
import com.qaryati.village.infra.GovernorateRepository;
import com.qaryati.village.infra.LocalAuthorityRepository;
import com.qaryati.village.infra.VillageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VillageService {

    private final VillageRepository villages;
    private final GovernorateRepository governorates;
    private final LocalAuthorityRepository authorities;

    public VillageService(VillageRepository villages,
                          GovernorateRepository governorates,
                          LocalAuthorityRepository authorities) {
        this.villages = villages;
        this.governorates = governorates;
        this.authorities = authorities;
    }
        @CacheEvict(value = CacheConfig.VILLAGE_SEARCH, allEntries = true)

    @Transactional
    public VillageResponse create(VillageCreateRequest r) {
        Village v = new Village();
        v.setNameAr(r.nameAr().trim());
        v.setNameEn(r.nameEn());
        v.setNameOrigin(r.nameOrigin());
        v.setNameOriginSource(r.nameOriginSource());
        Governorate governorate = findGovernorate(r.governorateId());
LocalAuthority authority = findAuthority(r.localAuthorityId());

validateAuthorityGovernorate(governorate, authority);

v.setGovernorate(governorate);
v.setLocalAuthority(authority);
        v.setLatitude(r.latitude());
        v.setLongitude(r.longitude());
        v.setLocationDescription(r.locationDescription());
        v.setElevationM(r.elevationM());
        v.setAreaDunums(r.areaDunums());
        v.setOverview(r.overview());
        requireCoordinatePair(v);
        return toResponse(villages.save(v));
    }

    @Transactional(readOnly = true)
    public VillageResponse get(Long id) {
        return toResponse(findActive(id));
    }
        private static final Set<String> SORTABLE = Set.of("nameAr", "nameEn", "createdAt", "updatedAt");
    private static final int MAX_PAGE_SIZE = 100;
        @Cacheable(value = CacheConfig.VILLAGE_SEARCH,
            key = "T(java.util.Objects).hash(#q, #governorateId, #page, #size, #sortBy, #direction)")

    @Transactional(readOnly = true)
    public VillagePageResponse search(String q, Long governorateId,
                                      int page, int size, String sortBy, String direction) {
        if (page < 0) throw new IllegalArgumentException("page must be >= 0");
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("size must be between 1 and " + MAX_PAGE_SIZE);
        }
        if (!SORTABLE.contains(sortBy)) {
            throw new IllegalArgumentException("sortBy must be one of " + SORTABLE);
        }
        Sort.Direction dir = "desc".equalsIgnoreCase(direction) ? Sort.Direction.DESC : Sort.Direction.ASC;

        Specification<Village> spec = Specification.where(VillageSpecifications.notDeleted())
                .and(VillageSpecifications.governorate(governorateId))
                .and(VillageSpecifications.nameContains(q));

        Page<Village> result = villages.findAll(spec, PageRequest.of(page, size, Sort.by(dir, sortBy)));
        return new VillagePageResponse(
                result.getContent().stream().map(this::toResponse).toList(),
                result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }
        @CacheEvict(value = CacheConfig.VILLAGE_SEARCH, allEntries = true)

    @Transactional
    public VillageResponse update(Long id, VillageUpdateRequest r) {
        Village v = findActive(id);
        if (!v.getVersion().equals(r.version())) {
            throw new org.springframework.dao.OptimisticLockingFailureException(
                    "Village " + id + " was modified by someone else");
        }
        v.setNameAr(r.nameAr().trim());
        v.setNameEn(r.nameEn());
        v.setNameOrigin(r.nameOrigin());
        v.setNameOriginSource(r.nameOriginSource());
       Governorate governorate = findGovernorate(r.governorateId());
LocalAuthority authority = findAuthority(r.localAuthorityId());

validateAuthorityGovernorate(governorate, authority);

v.setGovernorate(governorate);
v.setLocalAuthority(authority);
        v.setLatitude(r.latitude());
        v.setLongitude(r.longitude());
        v.setLocationDescription(r.locationDescription());
        v.setElevationM(r.elevationM());
        v.setAreaDunums(r.areaDunums());
        v.setOverview(r.overview());
        requireCoordinatePair(v);
        return toResponse(villages.saveAndFlush(v));
    }
        @CacheEvict(value = CacheConfig.VILLAGE_SEARCH, allEntries = true)

    @Transactional
    public void delete(Long id) {
        Village v = findActive(id);
        v.setDeleted(true);
    }

    // ---- helpers ----

    private Village findActive(Long id) {
        return villages.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Village", id));
    }

    private Governorate findGovernorate(Long id) {
        return governorates.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Governorate", id));
    }

    private LocalAuthority findAuthority(Long id) {
        if (id == null) return null;
        return authorities.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("LocalAuthority", id));
    }
    private void validateAuthorityGovernorate(Governorate governorate, LocalAuthority authority) {
    if (authority != null &&
            !authority.getGovernorate().getId().equals(governorate.getId())) {
        throw new IllegalArgumentException(
                "Local authority must belong to the same governorate as the village");
    }
}

    private void requireCoordinatePair(Village v) {
        if ((v.getLatitude() == null) != (v.getLongitude() == null)) {
            throw new IllegalArgumentException("latitude and longitude must be provided together");
        }
    }

    private VillageResponse toResponse(Village v) {
        return new VillageResponse(
                v.getId(), v.getNameAr(), v.getNameEn(), v.getNameOrigin(), v.getNameOriginSource(),
                v.getGovernorate().getId(), v.getGovernorate().getNameAr(),
                v.getLocalAuthority() == null ? null : v.getLocalAuthority().getId(),
                v.getLatitude(), v.getLongitude(), v.getLocationDescription(),
                v.getElevationM(), v.getAreaDunums(), v.getOverview(),
                v.getVersion(), v.getCreatedAt(), v.getUpdatedAt());
    }
        @Transactional(readOnly = true)
    public List<NearbyVillageResponse> nearby(Long id, double radiusKm, int limit) {
        if (radiusKm <= 0 || radiusKm > 200) throw new IllegalArgumentException("radiusKm must be in (0, 200]");
        if (limit < 1 || limit > 50) throw new IllegalArgumentException("limit must be in [1, 50]");
        Village v = findActive(id);
        if (v.getLatitude() == null || v.getLongitude() == null) {
            throw new IllegalArgumentException("Village has no coordinates");
        }
        return villages.findNearby(id, v.getLatitude().doubleValue(), v.getLongitude().doubleValue(),
                        radiusKm, limit).stream()
                .map(p -> new NearbyVillageResponse(p.getId(), p.getNameAr(), p.getNameEn(), p.getDistanceKm()))
                .toList();
    }
}