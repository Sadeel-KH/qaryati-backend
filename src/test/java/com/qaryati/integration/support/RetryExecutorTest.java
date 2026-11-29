/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.qaryati.integration.support;

import com.qaryati.common.error.ExternalServiceException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RetryExecutorTest {

    private final List<Long> sleeps = new ArrayList<>();
    private final RetryExecutor executor =
            new RetryExecutor(3, Duration.ofMillis(100), 2.0, sleeps::add);

    @Test
    void returnsImmediatelyOnSuccess() {
        AtomicInteger calls = new AtomicInteger();

        String result = executor.execute(() -> {
            calls.incrementAndGet();
            return "ok";
        });

        assertThat(result).isEqualTo("ok");
        assertThat(calls).hasValue(1);
        assertThat(sleeps).isEmpty();
    }

    @Test
    void retriesRetryableFailuresWithGrowingBackoff() {
        AtomicInteger calls = new AtomicInteger();

        String result = executor.execute(() -> {
            if (calls.incrementAndGet() < 3) {
                throw new ExternalServiceException("temporary", true);
            }
            return "ok";
        });

        assertThat(result).isEqualTo("ok");
        assertThat(calls).hasValue(3);
        assertThat(sleeps).hasSize(2);
        assertThat(sleeps.get(0)).isBetween(100L, 120L);   // base + up to 20% jitter
        assertThat(sleeps.get(1)).isBetween(200L, 240L);   // doubled
    }

    @Test
    void givesUpAfterMaxAttempts() {
        AtomicInteger calls = new AtomicInteger();

        assertThatThrownBy(() -> executor.execute(() -> {
            calls.incrementAndGet();
            throw new ExternalServiceException("still down", true);
        })).isInstanceOf(ExternalServiceException.class).hasMessage("still down");

        assertThat(calls).hasValue(3);
    }

    @Test
    void doesNotRetryPermanentFailures() {
        AtomicInteger calls = new AtomicInteger();

        assertThatThrownBy(() -> executor.execute(() -> {
            calls.incrementAndGet();
            throw new ExternalServiceException("bad request", false);
        })).isInstanceOf(ExternalServiceException.class);

        assertThat(calls).hasValue(1);
        assertThat(sleeps).isEmpty();
    }
}