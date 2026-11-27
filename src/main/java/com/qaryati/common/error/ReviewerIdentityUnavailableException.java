package com.qaryati.common.error;

public class ReviewerIdentityUnavailableException extends RuntimeException {

    public ReviewerIdentityUnavailableException() {
        super("Reviewer identity and review authorization are not configured");
    }
}
