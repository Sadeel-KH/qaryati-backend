
package com.qaryati.population.infra;

import com.qaryati.population.domain.Source;
import com.qaryati.population.domain.SourceType;

public class SourceMapper {

    private SourceMapper() {
    }

    public static Source toDomain(SourceEntity entity) {

        if (entity == null) {
            return null;
        }

        SourceType sourceType = entity.getSourceType() == null
                ? null
                : SourceType.valueOf(entity.getSourceType());

        return new Source(
                entity.getId(),
                entity.getTitle(),
                entity.getOrganization(),
                sourceType,
                entity.getUrl(),
                entity.getPublicationDate(),
                entity.getDescription(),
                entity.getCreatedBy()
        );
    }

    public static SourceEntity toEntity(Source source) {

        if (source == null) {
            return null;
        }

        SourceEntity entity = new SourceEntity();

        entity.setId(source.getId());
        entity.setTitle(source.getTitle());
        entity.setOrganization(source.getOrganization());

        entity.setSourceType(
                source.getSourceType() == null
                        ? null
                        : source.getSourceType().name()
        );

        entity.setUrl(source.getUrl());
        entity.setPublicationDate(source.getPublicationDate());
        entity.setDescription(source.getDescription());
        entity.setCreatedBy(source.getCreatedBy());

        return entity;
    }
}
