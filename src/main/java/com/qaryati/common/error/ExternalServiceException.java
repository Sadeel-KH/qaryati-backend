/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.qaryati.common.error;

/**
 *
 * @author zaina
;

/** Failure of a call to an external system. "retryable" tells the retry logic if trying again makes sense. */
public class ExternalServiceException extends RuntimeException {

    private final boolean retryable;

    public ExternalServiceException(String message, boolean retryable) {
        super(message);
        this.retryable = retryable;
    }

    public ExternalServiceException(String message, Throwable cause, boolean retryable) {
        super(message, cause);
        this.retryable = retryable;
    }

    public boolean isRetryable() {
        return retryable;
    }
}
