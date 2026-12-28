# Course-registration assessment scorecard

The starter repository did not include the referenced `Course-Registration-Rubric-Score.md`. To avoid inventing its categories or weights, this scope-based evidence scorecard rates only the assessment outcomes described in the supplied task.

| Area | Rating | Evidence |
|---|---|---|
| Bounded service slice and stated assumptions | Meets | One configured offering; prerequisite roster and skip-and-remove eligibility policy are documented in the design. |
| Enrollment, capacity, and duplicate handling | Meets | Service enforces capacity, prerequisite eligibility, one record per learner, and explicit duplicate outcomes. |
| Drop and FIFO promotion | Meets | A valid drop frees one seat and promotes the first currently eligible learner; tests cover ordering and skipping a newly ineligible front entry. |
| Invalid requests and state integrity | Meets | Invalid IDs, unknown offerings, non-enrolled drops, and repeated drops have clear outcomes; state-preservation cases are tested. |
| Automated verification | Meets | `mvn test`: 7 tests passed, including concurrent enrollment. HTTP smoke checks covered enrollment, full waitlist, duplicate waitlist request, promotion, invalid request, and state. |
| AI use and independent review | Meets | See [AI-use record](AI-USE-RECORD.md) for the recorded task prompt, design contributions, disposition, and verification. |
| Persistence and multi-instance operation | Partial by design | State is in-memory and synchronized only within one JVM, as allowed for a starter with no persistence; durable multi-instance coordination is a documented follow-up. |
| Production readiness outside feature scope | Not assessed | Authentication, identity integration, deployment, and broader registration workflows were intentionally excluded. |

These are evidence ratings, not a numeric score for the absent rubric.
