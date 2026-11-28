/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.qaryati.common.ratelimit;

import org.junit.jupiter.api.Test;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TokenBucketTest {

    private final AtomicLong nanos = new AtomicLong();

    @Test
    void allowsUpToCapacityThenRejects() {
        TokenBucket bucket = new TokenBucket(3, 1.0, nanos::get);

        assertThat(bucket.tryConsume()).isTrue();
        assertThat(bucket.tryConsume()).isTrue();
        assertThat(bucket.tryConsume()).isTrue();
        assertThat(bucket.tryConsume()).isFalse();
    }

    @Test
    void refillsAsTimePasses() {
        TokenBucket bucket = new TokenBucket(1, 1.0, nanos::get);
        assertThat(bucket.tryConsume()).isTrue();
        assertThat(bucket.tryConsume()).isFalse();

        nanos.addAndGet(TimeUnit.MILLISECONDS.toNanos(1_100));

        assertThat(bucket.tryConsume()).isTrue();
    }

    @Test
    void neverHoldsMoreThanCapacity() {
        TokenBucket bucket = new TokenBucket(2, 1.0, nanos::get);
        nanos.addAndGet(TimeUnit.HOURS.toNanos(1));

        assertThat(bucket.tryConsume()).isTrue();
        assertThat(bucket.tryConsume()).isTrue();
        assertThat(bucket.tryConsume()).isFalse();
    }

    @Test
    void reportsSecondsUntilNextToken() {
        TokenBucket bucket = new TokenBucket(1, 0.5, nanos::get);
        bucket.tryConsume();

        assertThat(bucket.secondsUntilNextToken()).isEqualTo(2);
    }

    @Test
    void rejectsInvalidConfiguration() {
        assertThatThrownBy(() -> new TokenBucket(0, 1.0, nanos::get))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new TokenBucket(1, 0, nanos::get))
                .isInstanceOf(IllegalArgumentException.class);
    }
}