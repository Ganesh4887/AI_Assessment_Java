package com.example.waitlist;

import java.util.List;

public record EnrollmentResult(
        Status status,
        String learnerId,
        int enrolledCount,
        int capacity,
        Integer waitlistPosition,
        String promotedLearnerId,
        List<String> skippedIneligibleLearners,
        String message) {

    public enum Status {
        ENROLLED,
        WAITLISTED,
        ALREADY_ENROLLED,
        ALREADY_WAITLISTED,
        PREREQUISITE_NOT_MET,
        DROPPED,
        NOT_ENROLLED,
        INVALID_REQUEST
    }
}
