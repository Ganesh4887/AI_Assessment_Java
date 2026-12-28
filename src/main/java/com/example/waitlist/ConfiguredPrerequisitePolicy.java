package com.example.waitlist;

import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.util.Assert;
import org.springframework.stereotype.Component;

@Component
public class ConfiguredPrerequisitePolicy implements PrerequisitePolicy {

    private final Set<String> eligibleLearners;

    public ConfiguredPrerequisitePolicy(CourseProperties properties) {
        Assert.notNull(properties.prerequisiteEligibleLearners(),
                "course.prerequisite-eligible-learners must be configured");
        this.eligibleLearners = properties.prerequisiteEligibleLearners().stream()
                .map(String::trim)
                .collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public boolean satisfiesPrerequisites(String learnerId) {
        return eligibleLearners.contains(learnerId);
    }
}
