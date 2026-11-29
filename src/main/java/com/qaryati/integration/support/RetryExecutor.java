/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.qaryati.integration.support;

import com.qaryati.common.error.ExternalServiceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

/**
 * Retries only failures marked as retryable, with exponential backoff + jitter.
 * Used only for idempotent calls (GET geocoding), so retrying is safe.
 */
public class RetryExecutor {

    private static final Logger log = LoggerFactory.getLogger(RetryExecutor.class);

    @FunctionalInterface
    public interface Sleeper {
        void sleep(long millis) throws InterruptedException;
    }

    public static final Sleeper THREAD_SLEEP = Thread::sleep;

    private final int maxAttempts;
    private final Duration initialBackoff;
    private final double multiplier;
    private final Sleeper sleeper;

    public RetryExecutor(int maxAttempts, Duration initialBackoff, double multiplier, Sleeper sleeper) {
        this.maxAttempts = maxAttempts;
        this.initialBackoff = initialBackoff;
        this.multiplier = multiplier;
        this.sleeper = sleeper;
    }

    public <T> T execute(Supplier<T> action) {
        long delayMs = initialBackoff.toMillis();
        for (int attempt = 1; ; attempt++) {
            try {
                return action.get();
            } catch (ExternalServiceException ex) {
                if (!ex.isRetryable() || attempt >= maxAttempts) {
                    throw ex;
                }
                long wait = delayMs + ThreadLocalRandom.current().nextLong(delayMs / 5 + 1); // up to 20% jitter
                log.warn("External call failed (attempt {}/{}), retrying in {} ms: {}",
                        attempt, maxAttempts, wait, ex.getMessage());
                pause(wait);
                delayMs = (long) (delayMs * multiplier);
            }
        }
    }

    private void pause(long millis) {
        try {
            sleeper.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ExternalServiceException("Interrupted while waiting to retry", e, false);
        }
    }
}