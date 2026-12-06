package com.qaryati.map.infra;

import com.qaryati.heritage.domain.Landmark;
import com.qaryati.heritage.domain.LandmarkType;
import com.qaryati.village.domain.Governorate;
import com.qaryati.village.domain.Village;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class MapLandmarkRepositoryTest {

    @Autowired
    private MapLandmarkRepository landmarkRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void findAllForMapReturnsOnlyValidLandmarks() {

        Governorate governorate = new Governorate();
        governorate.setNameAr("Test Governorate");
        entityManager.persist(governorate);

        Village activeVillage = createVillage(
                "Active Village", governorate, false
        );

        Village deletedVillage = createVillage(
                "Deleted Village", governorate, true
        );

        Landmark active = createLandmark(
                activeVillage.getId(), "Active Landmark",
                false, true
        );

        Landmark deleted = createLandmark(
                activeVillage.getId(), "Deleted Landmark",
                true, true
        );

        Landmark withoutCoordinates = createLandmark(
                activeVillage.getId(), "No Coordinates",
                false, false
        );

        Landmark inDeletedVillage = createLandmark(
                deletedVillage.getId(), "Deleted Village Landmark",
                false, true
        );

        entityManager.flush();
        entityManager.clear();

        var results = landmarkRepository.findAllForMap();

        assertThat(results)
                .extracting(
                        MapLandmarkRepository.MapLandmarkProjection::getId
                )
                .contains(active.getId())
                .doesNotContain(
                        deleted.getId(),
                        withoutCoordinates.getId(),
                        inDeletedVillage.getId()
                );
    }

    private Village createVillage(
            String name,
            Governorate governorate,
            boolean deleted
    ) {
        Village village = new Village();
        village.setNameAr(name);
        village.setGovernorate(governorate);
        village.setDeleted(deleted);

        entityManager.persist(village);
        entityManager.flush();

        return village;
    }

    private Landmark createLandmark(
            Long villageId,
            String name,
            boolean deleted,
            boolean hasCoordinates
    ) {
        Landmark landmark = new Landmark();

        landmark.setVillageId(villageId);
        landmark.setNameAr(name);
        landmark.setLandmarkType(LandmarkType.values()[0]);
        landmark.setDeleted(deleted);

        if (hasCoordinates) {
            landmark.setLatitude(new BigDecimal("32.460000"));
            landmark.setLongitude(new BigDecimal("35.270000"));
        }

        entityManager.persist(landmark);

        return landmark;
    }
}