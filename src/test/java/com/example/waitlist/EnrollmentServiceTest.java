package com.example.waitlist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;

class EnrollmentServiceTest {

    private static final String OFFERING = "CS101";

    @Test
    void enrollsWhileCapacityRemainsAndRejectsDuplicateEnrollment() {
        EnrollmentService service = service(2, Set.of("a", "b", "c"));

        assertEquals(EnrollmentResult.Status.ENROLLED, service.enroll(OFFERING, "a").status());
        assertEquals(EnrollmentResult.Status.ALREADY_ENROLLED, service.enroll(OFFERING, "a").status());
        assertEquals(List.of("a"), service.status(OFFERING).enrolledLearners());
    }

    @Test
    void waitlistsEligibleLearnerOnlyOnceWhenOfferingIsFull() {
        EnrollmentService service = service(1, Set.of("a", "b"));
        service.enroll(OFFERING, "a");

        EnrollmentResult first = service.enroll(OFFERING, "b");
        EnrollmentResult duplicate = service.enroll(OFFERING, "b");

        assertEquals(EnrollmentResult.Status.WAITLISTED, first.status());
        assertEquals(1, first.waitlistPosition());
        assertEquals(EnrollmentResult.Status.ALREADY_WAITLISTED, duplicate.status());
        assertEquals(List.of("b"), service.status(OFFERING).waitlistedLearners());
    }

    @Test
    void promotesWaitlistInFifoOrder() {
        EnrollmentService service = service(1, Set.of("a", "b", "c"));
        service.enroll(OFFERING, "a");
        service.enroll(OFFERING, "b");
        service.enroll(OFFERING, "c");

        EnrollmentResult drop = service.drop(OFFERING, "a");

        assertEquals("b", drop.promotedLearnerId());
        assertEquals(List.of("b"), service.status(OFFERING).enrolledLearners());
        assertEquals(List.of("c"), service.status(OFFERING).waitlistedLearners());
    }

    @Test
    void rejectsLearnerWithoutPrerequisiteAndSkipsNewlyIneligibleWaitlistEntry() {
        Set<String> eligible = new java.util.HashSet<>(Set.of("a", "b", "c"));
        EnrollmentService service = service(1, eligible::contains);
        service.enroll(OFFERING, "a");
        service.enroll(OFFERING, "b");
        service.enroll(OFFERING, "c");
        assertEquals(EnrollmentResult.Status.PREREQUISITE_NOT_MET,
                service.enroll(OFFERING, "not-eligible").status());

        eligible.remove("b");
        EnrollmentResult drop = service.drop(OFFERING, "a");

        assertEquals("c", drop.promotedLearnerId());
        assertEquals(List.of("b"), drop.skippedIneligibleLearners());
        assertEquals(List.of("c"), service.status(OFFERING).enrolledLearners());
        assertTrue(service.status(OFFERING).waitlistedLearners().isEmpty());
    }

    @Test
    void invalidAndRepeatedDropsDoNotChangeState() {
        EnrollmentService service = service(1, Set.of("a"));
        service.enroll(OFFERING, "a");
        OfferingStatus before = service.status(OFFERING);

        assertEquals(EnrollmentResult.Status.NOT_ENROLLED, service.drop(OFFERING, "missing").status());
        assertEquals(EnrollmentResult.Status.INVALID_REQUEST, service.drop(OFFERING, " ").status());
        assertEquals(EnrollmentResult.Status.DROPPED, service.drop(OFFERING, "a").status());
        assertEquals(EnrollmentResult.Status.NOT_ENROLLED, service.drop(OFFERING, "a").status());
        assertEquals(EnrollmentResult.Status.ENROLLED, service.enroll(OFFERING, "a").status());
        assertEquals(List.of("a"), before.enrolledLearners());
        assertEquals(1, service.status(OFFERING).enrolledCount());
    }

    @Test
    void rejectsUnknownOfferingWithoutChangingState() {
        EnrollmentService service = service(1, Set.of("a"));

        assertThrows(UnknownOfferingException.class, () -> service.enroll("OTHER", "a"));
        assertTrue(service.status(OFFERING).enrolledLearners().isEmpty());
    }

    @Test
    void concurrentRequestsNeverExceedCapacityOrDuplicateLearners() throws Exception {
        EnrollmentService service = service(1, Set.of("a", "b", "c", "d", "e"));
        int requestCount = 20;
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(8);
        try {
            List<Future<EnrollmentResult>> results = java.util.stream.IntStream.range(0, requestCount)
                    .mapToObj(index -> executor.submit(() -> {
                        start.await();
                        return service.enroll(OFFERING, switch (index % 5) {
                            case 0 -> "a";
                            case 1 -> "b";
                            case 2 -> "c";
                            case 3 -> "d";
                            default -> "a";
                        });
                    }))
                    .toList();
            start.countDown();
            for (Future<EnrollmentResult> result : results) {
                result.get();
            }
        } finally {
            executor.shutdownNow();
        }

        OfferingStatus status = service.status(OFFERING);
        assertTrue(status.enrolledCount() <= status.capacity());
        assertEquals(status.enrolledCount(), status.enrolledLearners().stream().distinct().count());
        assertFalse(status.enrolledLearners().stream().anyMatch(status.waitlistedLearners()::contains));
        assertEquals(1, status.enrolledCount());
    }

    private EnrollmentService service(int capacity, Set<String> eligibleLearners) {
        return service(capacity, eligibleLearners::contains);
    }

    private EnrollmentService service(int capacity, PrerequisitePolicy policy) {
        return new EnrollmentService(new CourseProperties(OFFERING, capacity, List.of()), policy);
    }
}
