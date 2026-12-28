package com.example.waitlist;

public class UnknownOfferingException extends RuntimeException {

    public UnknownOfferingException(String offeringId) {
        super("Unknown offering: " + offeringId);
    }
}
