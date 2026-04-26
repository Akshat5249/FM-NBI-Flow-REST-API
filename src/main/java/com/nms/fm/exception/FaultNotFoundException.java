package com.nms.fm.exception;

/**
 * Custom exception thrown when a Fault with a given ID cannot be found.
 */
public class FaultNotFoundException extends RuntimeException {

    private final Long faultId;

    public FaultNotFoundException(Long faultId) {
        super("Fault not found with ID: " + faultId);
        this.faultId = faultId;
    }

    public Long getFaultId() {
        return faultId;
    }
}
