# Course Waitlist

A bounded Spring Boot service for enrolling, dropping, and FIFO waitlist promotion for one course offering. It intentionally uses in-memory state; this is a runnable service slice, not a production registration platform.

## Requirements and run

- Java 17+
- Maven 3.8+

Run the focused automated tests:

```sh
mvn test
```

Start the service:

```sh
mvn spring-boot:run
```

The default offering is `CS101-2026-SPRING` with capacity `2`. Its eligible prerequisite roster is configured in `src/main/resources/application.properties` and can be overridden with Spring properties/environment variables, for example `COURSE_CAPACITY=3`.

## HTTP API

Enroll or join the waitlist:

```sh
curl -i -X POST http://localhost:8080/api/offerings/CS101-2026-SPRING/enrollments \
  -H 'Content-Type: application/json' \
  -d '{"learnerId":"learner-001"}'
```

Drop an enrollment (and promote the next eligible learner if one exists):

```sh
curl -i -X DELETE http://localhost:8080/api/offerings/CS101-2026-SPRING/enrollments/learner-001
```

Inspect offering state:

```sh
curl http://localhost:8080/api/offerings/CS101-2026-SPRING/status
```

The API returns a result status and message for duplicate enrollment, prerequisite rejection, duplicate waitlist requests, and non-enrolled drops. An unknown offering returns HTTP 404; malformed learner IDs return HTTP 400.

## Design and AI-use record

See [the design specification](docs/COURSE-WAITLIST-DESIGN.md) for invariants, assumptions, flow chart, concurrency and persistence tradeoffs. See [the AI-use record](docs/AI-USE-RECORD.md) for the prompt, accepted/edited suggestions, independent review, and verification evidence.
The referenced rubric file was not present in the starter; [this evidence-based scorecard](docs/Course-Registration-Rubric-Score.md) rates only the supplied task outcomes and does not invent the missing rubric's weights.
