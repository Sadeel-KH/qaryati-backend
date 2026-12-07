package com.qaryati.village.infra;

import com.qaryati.village.domain.Governorate;
import com.qaryati.village.domain.Village;
import com.qaryati.village.domain.VillageName;
import com.qaryati.village.domain.VillageNameType;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class VillageSpecificationsTest {

    @Autowired
    private VillageRepository villages;

    @Autowired
    private EntityManager entityManager;

    private Governorate createGovernorate(String name) {
        Governorate governorate = new Governorate();
        governorate.setNameAr(name);
        entityManager.persist(governorate);
        return governorate;
    }

    private Village createVillage(
            String nameAr,
            String nameEn,
            Governorate governorate,
            boolean deleted) {

        Village village = new Village();
        village.setNameAr(nameAr);
        village.setNameEn(nameEn);
        village.setGovernorate(governorate);
        village.setDeleted(deleted);

        entityManager.persist(village);
        return village;
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void searchMatchesArabicAndEnglishNames() {
        Governorate g = createGovernorate("Test Governorate");

        Village village = createVillage(
                "برقين", "Burqin", g, false);

        flushAndClear();

        assertThat(villages.findAll(
                VillageSpecifications.notDeleted()
                    .and(VillageSpecifications.nameContains("برقين"))))
                .extracting(Village::getId)
                .containsExactly(village.getId());

        assertThat(villages.findAll(
                VillageSpecifications.notDeleted()
                    .and(VillageSpecifications.nameContains("BURQIN"))))
                .extracting(Village::getId)
                .containsExactly(village.getId());
    }

    @Test
    void searchMatchesAlternativeNames() {
        Governorate g = createGovernorate("Test Governorate");

        Village village = createVillage(
                "برقين", "Burqin", g, false);

        VillageName alternative = new VillageName();
        alternative.setVillage(village);
        alternative.setName("Burqeen");
        alternative.setNameType(VillageNameType.TRANSLITERATION);
        alternative.setLanguage("en");

        entityManager.persist(alternative);
        flushAndClear();

        assertThat(villages.findAll(
                VillageSpecifications.notDeleted()
                    .and(VillageSpecifications.nameContains("Burqeen"))))
                .extracting(Village::getId)
                .containsExactly(village.getId());
    }

    @Test
    void searchExcludesDeletedVillages() {
        Governorate g = createGovernorate("Test Governorate");

        Village active = createVillage(
                "Active Test", "Test Village", g, false);

        Village deleted = createVillage(
                "Deleted Test", "Test Village", g, true);

        flushAndClear();

        assertThat(villages.findAll(
                VillageSpecifications.notDeleted()
                    .and(VillageSpecifications.nameContains("Test Village"))))
                .extracting(Village::getId)
                .containsExactly(active.getId())
                .doesNotContain(deleted.getId());
    }

    @Test
    void searchFiltersByGovernorate() {
        Governorate first = createGovernorate("First Governorate");
        Governorate second = createGovernorate("Second Governorate");

        Village expected = createVillage(
                "First Village", "Shared Name", first, false);

        createVillage(
                "Second Village", "Shared Name", second, false);

        flushAndClear();

        assertThat(villages.findAll(
                VillageSpecifications.notDeleted()
                    .and(VillageSpecifications.governorate(first.getId()))
                    .and(VillageSpecifications.nameContains("Shared Name"))))
                .extracting(Village::getId)
                .containsExactly(expected.getId());
    }

    @Test
    void searchTreatsSpecialCharactersAsLiteralText() {
        Governorate g = createGovernorate("Test Governorate");

        Village percent = createVillage(
                "Percent Village", "Test%Name", g, false);

        Village underscore = createVillage(
                "Underscore Village", "Test_Name", g, false);

        Village backslash = createVillage(
                "Backslash Village", "Test\\Name", g, false);

        createVillage(
                "Normal Village", "TestXName", g, false);

        flushAndClear();

        assertThat(villages.findAll(
                VillageSpecifications.nameContains("Test%Name")))
                .extracting(Village::getId)
                .containsExactly(percent.getId());

        assertThat(villages.findAll(
                VillageSpecifications.nameContains("Test_Name")))
                .extracting(Village::getId)
                .containsExactly(underscore.getId());

        assertThat(villages.findAll(
                VillageSpecifications.nameContains("Test\\Name")))
                .extracting(Village::getId)
                .containsExactly(backslash.getId());
    }
}