package com.qaryati.map.infra;

import com.qaryati.heritage.domain.Landmark;
import com.qaryati.heritage.domain.LandmarkType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.util.List;

public interface MapLandmarkRepository
        extends JpaRepository<Landmark, Long> {

    interface MapLandmarkProjection {
        Long getId();
        Long getVillageId();
        String getNameAr();
        String getNameEn();
        LandmarkType getLandmarkType();
        BigDecimal getLatitude();
        BigDecimal getLongitude();
    }

    @Query("""
            SELECT l.id AS id,
                   l.villageId AS villageId,
                   l.nameAr AS nameAr,
                   l.nameEn AS nameEn,
                   l.landmarkType AS landmarkType,
                   l.latitude AS latitude,
                   l.longitude AS longitude
            FROM Landmark l
            WHERE l.deleted = false
              AND l.latitude IS NOT NULL
              AND l.longitude IS NOT NULL
              AND EXISTS (
                  SELECT v.id
                  FROM Village v
                  WHERE v.id = l.villageId
                    AND v.deleted = false
              )
            ORDER BY l.nameAr
            """)
    List<MapLandmarkProjection> findAllForMap();
}