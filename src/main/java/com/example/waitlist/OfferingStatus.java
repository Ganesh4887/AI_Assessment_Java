package com.example.waitlist;

import java.util.List;

public record OfferingStatus(
        String offeringId,
        int capacity,
        int enrolledCount,
        List<String> enrolledLearners,
        List<String> waitlistedLearners) {
}
