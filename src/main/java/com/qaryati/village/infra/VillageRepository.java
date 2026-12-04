package com.qaryati.village.infra;

import com.qaryati.village.domain.Village;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface VillageRepository
        extends JpaRepository<Village, Long>, JpaSpecificationExecutor<Village> {

    @EntityGraph(attributePaths = {"governorate", "localAuthority"})
    Optional<Village> findByIdAndDeletedFalse(Long id);

    @Override
    @EntityGraph(attributePaths = {"governorate", "localAuthority"})
    Page<Village> findAll(Specification<Village> spec, Pageable pageable);

    interface NearbyProjection {
        Long getId();
        String getNameAr();
        String getNameEn();
        BigDecimal getDistanceKm();
    }

    @Query(value = """
            SELECT id, nameAr, nameEn, distanceKm FROM (
                SELECT v.id AS id, v.name_ar AS nameAr, v.name_en AS nameEn,
                       ROUND((6371 * acos(LEAST(1.0,
                           cos(radians(:lat)) * cos(radians(v.latitude))
                           * cos(radians(v.longitude) - radians(:lon))
                           + sin(radians(:lat)) * sin(radians(v.latitude)))))::numeric, 2) AS distanceKm
                FROM village v
                WHERE v.deleted = FALSE
                  AND v.id <> :id
                  AND v.latitude IS NOT NULL AND v.longitude IS NOT NULL
            ) t
            WHERE distanceKm <= :radiusKm
            ORDER BY distanceKm
            LIMIT :limit
            """, nativeQuery = true)
    List<NearbyProjection> findNearby(@Param("id") Long id, @Param("lat") double lat,
                                      @Param("lon") double lon, @Param("radiusKm") double radiusKm,
                                      @Param("limit") int limit);
                                          interface MapVillageProjection {
        Long getId();
        String getNameAr();
        String getNameEn();
        Long getGovernorateId();
        String getGovernorateNameAr();
        BigDecimal getLatitude();
        BigDecimal getLongitude();
    }

    @Query("""
            SELECT v.id AS id,
                   v.nameAr AS nameAr,
                   v.nameEn AS nameEn,
                   g.id AS governorateId,
                   g.nameAr AS governorateNameAr,
                   v.latitude AS latitude,
                   v.longitude AS longitude
            FROM Village v
            JOIN v.governorate g
            WHERE v.deleted = false
              AND v.latitude IS NOT NULL
              AND v.longitude IS NOT NULL
            ORDER BY v.nameAr
            """)
    List<MapVillageProjection> findAllForMap();
}