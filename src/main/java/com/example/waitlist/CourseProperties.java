package com.example.waitlist;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "course")
public record CourseProperties(
        String offeringId,
        int capacity,
        List<String> prerequisiteEligibleLearners) {
}
