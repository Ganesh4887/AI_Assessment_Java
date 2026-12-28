# Course waitlist design

## Boundary and data/API design

This service manages a single configured offering. `EnrollmentController` exposes enrollment, drop, and state inspection; `EnrollmentService` owns all state transitions; `PrerequisitePolicy` is the eligibility boundary. The service uses learner IDs, an enrolled insertion-ordered set, and an insertion-ordered waitlist. Responses identify the outcome, counts, promotion, skipped learners, and waitlist position where relevant.

- `POST /api/offerings/{offeringId}/enrollments` with `{"learnerId":"..."}` enrolls or queues a learner.
- `DELETE /api/offerings/{offeringId}/enrollments/{learnerId}` drops only an active enrollment.
- `GET /api/offerings/{offeringId}/status` returns counts and learner IDs.
- Unknown offering IDs are 404; invalid learner IDs are 400; expected duplicate/prerequisite/drop outcomes have explicit result statuses.

The default prerequisite policy is a configuration-backed roster (`course.prerequisite-eligible-learners`): members are assumed to have completed this offering's prerequisite. This avoids trusting an eligibility assertion from an API caller. A real system should replace this adapter with an authoritative academic-records lookup. The configured roster is static for the process lifetime.

## Invariants and transitions

1. Enrolled count is always between zero and capacity, inclusive.
2. A learner appears at most once and cannot be both enrolled and waitlisted.
3. Only eligible learners may enroll or enter the waitlist. Repeated requests return `ALREADY_ENROLLED` or `ALREADY_WAITLISTED` without changing state.
4. A drop of a non-enrolled learner (including a repeated drop) changes nothing.
5. On a valid drop, remove the earliest queued learner. If their prerequisite eligibility has changed since queue entry, remove them from the queue and continue to the next entry until the first currently eligible learner is promoted. Skipped IDs are returned in the drop response. Skipping is permanent; re-enrollment requires a new eligible request.
6. If no eligible learner remains, the seat stays open.

## Flow

```mermaid
flowchart TD
    A[Enroll request] --> B{Valid offering and learner ID?}
    B -- No --> X[Return clear error; no state change]
    B -- Yes --> C{Already enrolled or queued?}
    C -- Yes --> Y[Return duplicate result]
    C -- No --> D{Prerequisites satisfied?}
    D -- No --> Z[Reject; do not queue]
    D -- Yes --> E{Seat available?}
    E -- Yes --> F[Enroll]
    E -- No --> G[Append once to FIFO waitlist]
    H[Drop request] --> I{Currently enrolled?}
    I -- No --> J[Return NOT_ENROLLED]
    I -- Yes --> K[Remove enrollment]
    K --> L{Waitlist non-empty?}
    L -- No --> M[Leave seat open]
    L -- Yes --> N{Front learner still eligible?}
    N -- Yes --> O[Promote front learner]
    N -- No --> P[Remove and record skipped learner]
    P --> L
```

## Concurrency and persistence

The service synchronizes each state-changing and state-reading operation on the singleton service instance. The enrollment check plus insert, and drop plus promotion loop, are therefore atomic within one JVM. A concurrency test submits competing requests and verifies capacity and uniqueness invariants.

State is deliberately in memory and is lost on restart. A multi-instance or durable deployment would require a transactional store and database-level protection (for example a capacity-guarded update/locking strategy, unique constraint per offering/learner, and an ordered waitlist sequence). The current synchronization does not coordinate across processes.

## Setup and verification

Install Java 17+ and Maven 3.8+. Run `mvn test` for unit and concurrency tests. Start the API using `mvn spring-boot:run`. See the repository README for sample requests.

## In-scope limitations and follow-up risks

- Eligibility is a configured roster, not a live transcript check; changes apply only if the policy implementation can observe them (the service does re-check at promotion).
- Memory-only state cannot survive restarts, coordinate multiple instances, or provide a durable audit trail.
- There is no authentication/authorization layer; this is an isolated feature assessment, not an internet-facing deployment.
- The single-offering scope intentionally excludes registration windows, course catalog lookup, and learner identity integration.
