package com.qaryati.provenance.infra;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class SourceEntityTest {

    @Test
    void persistenceCallbacksMaintainCreationAndUpdateTimestamps() {
        SourceEntity entity = new SourceEntity();
        entity.onCreate();

        LocalDateTime createdAt = entity.getCreatedAt();
        assertThat(createdAt).isNotNull();
        assertThat(entity.getUpdatedAt()).isEqualTo(createdAt);

        entity.onUpdate();

        assertThat(entity.getCreatedAt()).isEqualTo(createdAt);
        assertThat(entity.getUpdatedAt()).isAfterOrEqualTo(createdAt);
    }
}
