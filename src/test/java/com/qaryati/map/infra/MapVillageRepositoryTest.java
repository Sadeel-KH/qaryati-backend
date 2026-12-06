package com.qaryati.map.infra;

import com.qaryati.village.domain.Governorate;
import com.qaryati.village.domain.Village;
import com.qaryati.village.infra.VillageRepository;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class MapVillageRepositoryTest {

    @Autowired
    private VillageRepository villageRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void findAllForMapReturnsOnlyActiveVillagesWithCoordinates() {

        Governorate governorate = new Governorate();
        governorate.setNameAr("Test Governorate");

        entityManager.persist(governorate);

        Village active = createVillage(
                "Active Village",
                governorate,
                false,
                true
        );

        Village deleted = createVillage(
                "Deleted Village",
                governorate,
                true,
                true
        );

        Village withoutCoordinates = createVillage(
                "Village Without Coordinates",
                governorate,
                false,
                false
        );

        entityManager.flush();
        entityManager.clear();

        var results = villageRepository.findAllForMap();

        assertThat(results)
                .extracting(VillageRepository.MapVillageProjection::getId)
                .contains(active.getId())
                .doesNotContain(
                        deleted.getId(),
                        withoutCoordinates.getId()
                );
    }

    private Village createVillage(
            String name,
            Governorate governorate,
            boolean deleted,
            boolean hasCoordinates
    ) {

        Village village = new Village();

        village.setNameAr(name);
        village.setGovernorate(governorate);
        village.setDeleted(deleted);

        if (hasCoordinates) {
            village.setLatitude(new BigDecimal("32.460000"));
            village.setLongitude(new BigDecimal("35.270000"));
        }

        entityManager.persist(village);

        return village;
    }
}