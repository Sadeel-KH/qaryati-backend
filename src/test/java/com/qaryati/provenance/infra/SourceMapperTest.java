
package com.qaryati.provenance.infra;

import com.qaryati.provenance.domain.Source;
import com.qaryati.provenance.domain.SourceType;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class SourceMapperTest {

    @Test
    void toDomain_mapsAllFields() {
        SourceEntity entity = new SourceEntity();
        entity.setId(1L);
        entity.setTitle("Population Census");
        entity.setOrganization("Statistics Bureau");
        entity.setSourceType("CENSUS");
        entity.setUrl("https://example.com");
        entity.setPublicationDate(LocalDate.of(2020, 1, 1));
        entity.setDescription("Official census");
        entity.setCreatedBy(5L);

        LocalDateTime createdAt =
                LocalDateTime.of(2026, 1, 1, 10, 0);
        LocalDateTime updatedAt =
                LocalDateTime.of(2026, 1, 2, 10, 0);

        entity.setCreatedAt(createdAt);
        entity.setUpdatedAt(updatedAt);

        Source result = SourceMapper.toDomain(entity);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("Population Census", result.getTitle());
        assertEquals("Statistics Bureau", result.getOrganization());
        assertEquals(SourceType.CENSUS, result.getSourceType());
        assertEquals("https://example.com", result.getUrl());
        assertEquals(LocalDate.of(2020, 1, 1), result.getPublicationDate());
        assertEquals("Official census", result.getDescription());
        assertEquals(5L, result.getCreatedBy());
        assertEquals(createdAt, result.getCreatedAt());
        assertEquals(updatedAt, result.getUpdatedAt());
    }

    @Test
    void toDomain_returnsNullWhenEntityIsNull() {
        assertNull(SourceMapper.toDomain(null));
    }

    @Test
    void toDomain_handlesNullSourceType() {
        SourceEntity entity = new SourceEntity();
        entity.setTitle("Unknown source");
        entity.setSourceType(null);

        Source result = SourceMapper.toDomain(entity);

        assertNotNull(result);
        assertNull(result.getSourceType());
    }

    @Test
    void toEntity_mapsAllFields() {
        Source source = new Source(
                1L,
                "Population Census",
                "Statistics Bureau",
                SourceType.CENSUS,
                "https://example.com",
                LocalDate.of(2020, 1, 1),
                "Official census",
                5L
        );

        SourceEntity result = SourceMapper.toEntity(source);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("Population Census", result.getTitle());
        assertEquals("Statistics Bureau", result.getOrganization());
        assertEquals("CENSUS", result.getSourceType());
        assertEquals("https://example.com", result.getUrl());
        assertEquals(LocalDate.of(2020, 1, 1), result.getPublicationDate());
        assertEquals("Official census", result.getDescription());
        assertEquals(5L, result.getCreatedBy());
    }

    @Test
    void toEntity_returnsNullWhenSourceIsNull() {
        assertNull(SourceMapper.toEntity(null));
    }

    @Test
    void toEntity_handlesNullSourceType() {
        Source source = new Source(
                null,
                "Unknown source",
                "Organization",
                null,
                null,
                null,
                null,
                null
        );

        SourceEntity result = SourceMapper.toEntity(source);

        assertNotNull(result);
        assertNull(result.getSourceType());
    }
}
