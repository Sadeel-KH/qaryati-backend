package com.qaryati.village.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.qaryati.audit.application.AuditService;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.common.error.ResourceNotFoundException;
import com.qaryati.config.CacheConfig;
import com.qaryati.village.api.NearbyVillageResponse;
import com.qaryati.village.api.VillageCreateRequest;
import com.qaryati.village.api.VillagePageResponse;
import com.qaryati.village.api.VillageResponse;
import com.qaryati.village.api.VillageUpdateRequest;
import com.qaryati.village.domain.Governorate;
import com.qaryati.village.domain.LocalAuthority;
import com.qaryati.village.domain.Village;
import com.qaryati.village.infra.GovernorateRepository;
import com.qaryati.village.infra.LocalAuthorityRepository;
import com.qaryati.village.infra.VillageRepository;
import com.qaryati.village.infra.VillageSpecifications;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class VillageService {

    private static final Set<String> SORTABLE = Set.of("nameAr", "nameEn", "createdAt", "updatedAt");
    private static final int MAX_PAGE_SIZE = 100;

    private final VillageRepository villages;
    private final GovernorateRepository governorates;
    private final LocalAuthorityRepository authorities;
    private final AuditService auditService;

    public VillageService(VillageRepository villages,
                          GovernorateRepository governorates,
                          LocalAuthorityRepository authorities,
                          AuditService auditService) {
        this.villages = villages;
        this.governorates = governorates;
        this.authorities = authorities;
        this.auditService = auditService;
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
        Village saved = villages.save(v);

        auditService.record(
                AuditEntityType.VILLAGE,
                saved.getId(),
                AuditAction.CREATE,
                null,
                null,
                toAuditSnapshot(saved)
        );

        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public VillageResponse get(Long id) {
        return toResponse(findActive(id));
    }

    @Cacheable(value = CacheConfig.VILLAGE_SEARCH,
            key = "T(String).valueOf(#q) + '|' + #governorateId + '|' + #page + '|' + #size + '|' + #sortBy + '|' + #direction")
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
        ObjectNode before = toAuditSnapshot(v);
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
        Village saved = villages.saveAndFlush(v);

        ObjectNode after = toAuditSnapshot(saved);
        ObjectNode beforeChanges = JsonNodeFactory.instance.objectNode();
        ObjectNode afterChanges = JsonNodeFactory.instance.objectNode();

        copyChangedFields(before, after, beforeChanges, afterChanges);

        if (!afterChanges.isEmpty()) {
            auditService.record(
                    AuditEntityType.VILLAGE,
                    saved.getId(),
                    AuditAction.UPDATE,
                    null,
                    beforeChanges,
                    afterChanges
            );
        }

        return toResponse(saved);
    }

    @CacheEvict(value = CacheConfig.VILLAGE_SEARCH, allEntries = true)
    @Transactional
    public void delete(Long id) {
        Village v = findActive(id);

        ObjectNode before = toAuditSnapshot(v);

        v.setDeleted(true);
        villages.saveAndFlush(v);

        ObjectNode after = toAuditSnapshot(v);

        auditService.record(
                AuditEntityType.VILLAGE,
                v.getId(),
                AuditAction.DELETE,
                null,
                before,
                after
        );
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

    // ---- helpers ----

    private ObjectNode toAuditSnapshot(Village v) {
        ObjectNode snapshot = JsonNodeFactory.instance.objectNode();

        snapshot.put("name_ar", v.getNameAr());
        snapshot.put("name_en", v.getNameEn());
        snapshot.put("name_origin", v.getNameOrigin());
        snapshot.put("name_origin_source", v.getNameOriginSource());

        snapshot.put("governorate_id", v.getGovernorate().getId());
        snapshot.putPOJO("local_authority_id",
                v.getLocalAuthority() == null ? null : v.getLocalAuthority().getId());

        snapshot.putPOJO("latitude", v.getLatitude());
        snapshot.putPOJO("longitude", v.getLongitude());
        snapshot.put("location_description", v.getLocationDescription());
        snapshot.putPOJO("elevation_m", v.getElevationM());
        snapshot.putPOJO("area_dunums", v.getAreaDunums());
        snapshot.put("overview", v.getOverview());
        snapshot.put("deleted", v.isDeleted());

        return snapshot;
    }

    private static void copyChangedFields(
            ObjectNode before,
            ObjectNode after,
            ObjectNode beforeChanges,
            ObjectNode afterChanges) {

        before.fields().forEachRemaining(entry -> {
            String field = entry.getKey();
            JsonNode oldValue = entry.getValue();
            JsonNode newValue = after.get(field);

            if (!oldValue.equals(newValue)) {
                beforeChanges.set(field, oldValue);
                afterChanges.set(field, newValue);
            }
        });
    }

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
}