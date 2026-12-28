package com.example.waitlist;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class EnrollmentService {

    private final String offeringId;
    private final int capacity;
    private final PrerequisitePolicy prerequisitePolicy;
    private final Set<String> enrolled = new LinkedHashSet<>();
    private final Set<String> waitlist = new LinkedHashSet<>();

    public EnrollmentService(CourseProperties properties, PrerequisitePolicy prerequisitePolicy) {
        if (properties.offeringId() == null || properties.offeringId().isBlank()) {
            throw new IllegalArgumentException("course.offering-id must not be blank");
        }
        if (properties.capacity() < 1) {
            throw new IllegalArgumentException("course.capacity must be at least 1");
        }
        if (properties.prerequisiteEligibleLearners() == null) {
            throw new IllegalArgumentException("course.prerequisite-eligible-learners must be configured");
        }
        this.offeringId = properties.offeringId();
        this.capacity = properties.capacity();
        this.prerequisitePolicy = prerequisitePolicy;
    }

    public synchronized EnrollmentResult enroll(String requestedOfferingId, String learnerId) {
        if (!offeringId.equals(requestedOfferingId)) {
            throw new UnknownOfferingException(requestedOfferingId);
        }
        if (!isValidLearnerId(learnerId)) {
            return result(EnrollmentResult.Status.INVALID_REQUEST, learnerId, null, List.of(),
                    "learnerId must contain 1 to 100 non-whitespace characters");
        }
        if (enrolled.contains(learnerId)) {
            return result(EnrollmentResult.Status.ALREADY_ENROLLED, learnerId, null, List.of(),
                    "Learner is already enrolled");
        }
        if (waitlist.contains(learnerId)) {
            return result(EnrollmentResult.Status.ALREADY_WAITLISTED, learnerId,
                    waitlistPosition(learnerId), List.of(), "Learner is already waitlisted");
        }
        if (!prerequisitePolicy.satisfiesPrerequisites(learnerId)) {
            return result(EnrollmentResult.Status.PREREQUISITE_NOT_MET, learnerId, null, List.of(),
                    "Learner does not satisfy the offering prerequisites");
        }
        if (enrolled.size() < capacity) {
            enrolled.add(learnerId);
            return result(EnrollmentResult.Status.ENROLLED, learnerId, null, List.of(),
                    "Enrollment confirmed");
        }
        waitlist.add(learnerId);
        return result(EnrollmentResult.Status.WAITLISTED, learnerId,
                waitlist.size(), List.of(), "Offering is full; learner added to waitlist");
    }

    public synchronized EnrollmentResult drop(String requestedOfferingId, String learnerId) {
        if (!offeringId.equals(requestedOfferingId)) {
            throw new UnknownOfferingException(requestedOfferingId);
        }
        if (!isValidLearnerId(learnerId)) {
            return result(EnrollmentResult.Status.INVALID_REQUEST, learnerId, null, List.of(),
                    "learnerId must contain 1 to 100 non-whitespace characters");
        }
        if (!enrolled.remove(learnerId)) {
            return result(EnrollmentResult.Status.NOT_ENROLLED, learnerId, null, List.of(),
                    "Learner is not enrolled");
        }

        List<String> skippedLearners = new ArrayList<>();
        String promotedLearner = promoteNextEligible(skippedLearners);
        String message = promotedLearner == null
                ? "Enrollment dropped; no eligible learner was available to promote"
                : "Enrollment dropped and the next eligible learner was promoted";
        return result(EnrollmentResult.Status.DROPPED, learnerId, null, skippedLearners,
                message, promotedLearner);
    }

    public synchronized OfferingStatus status(String requestedOfferingId) {
        if (!offeringId.equals(requestedOfferingId)) {
            throw new UnknownOfferingException(requestedOfferingId);
        }
        return new OfferingStatus(offeringId, capacity, enrolled.size(),
                List.copyOf(enrolled), List.copyOf(waitlist));
    }

    private String promoteNextEligible(List<String> skippedLearners) {
        while (!waitlist.isEmpty()) {
            String nextLearner = waitlist.iterator().next();
            waitlist.remove(nextLearner);
            if (prerequisitePolicy.satisfiesPrerequisites(nextLearner)) {
                enrolled.add(nextLearner);
                return nextLearner;
            }
            skippedLearners.add(nextLearner);
        }
        return null;
    }

    private Integer waitlistPosition(String learnerId) {
        int position = 1;
        for (String queuedLearner : waitlist) {
            if (queuedLearner.equals(learnerId)) {
                return position;
            }
            position++;
        }
        return null;
    }

    private EnrollmentResult result(
            EnrollmentResult.Status status,
            String learnerId,
            Integer waitlistPosition,
            List<String> skippedLearners,
            String message) {
        return result(status, learnerId, waitlistPosition, skippedLearners, message, null);
    }

    private EnrollmentResult result(
            EnrollmentResult.Status status,
            String learnerId,
            Integer waitlistPosition,
            List<String> skippedLearners,
            String message,
            String promotedLearnerId) {
        return new EnrollmentResult(status, learnerId, enrolled.size(), capacity,
                waitlistPosition, promotedLearnerId, List.copyOf(skippedLearners), message);
    }

    private boolean isValidLearnerId(String learnerId) {
        return learnerId != null && !learnerId.isBlank()
                && learnerId.length() <= 100 && learnerId.equals(learnerId.trim());
    }
}
