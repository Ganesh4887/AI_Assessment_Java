package com.example.waitlist;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestController
@RequestMapping("/api/offerings/{offeringId}")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    public EnrollmentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @PostMapping("/enrollments")
    public ResponseEntity<EnrollmentResult> enroll(
            @PathVariable String offeringId,
            @RequestBody(required = false) EnrollmentRequest request) {
        EnrollmentResult result = enrollmentService.enroll(
                offeringId, request == null ? null : request.learnerId());
        HttpStatus status = switch (result.status()) {
            case ENROLLED -> HttpStatus.CREATED;
            case INVALID_REQUEST -> HttpStatus.BAD_REQUEST;
            default -> HttpStatus.OK;
        };
        return ResponseEntity.status(status).body(result);
    }

    @DeleteMapping("/enrollments/{learnerId}")
    public ResponseEntity<EnrollmentResult> drop(
            @PathVariable String offeringId,
            @PathVariable String learnerId) {
        EnrollmentResult result = enrollmentService.drop(offeringId, learnerId);
        HttpStatus status = result.status() == EnrollmentResult.Status.INVALID_REQUEST
                ? HttpStatus.BAD_REQUEST : HttpStatus.OK;
        return ResponseEntity.status(status).body(result);
    }

    @GetMapping("/status")
    public OfferingStatus status(@PathVariable String offeringId) {
        return enrollmentService.status(offeringId);
    }

    public record EnrollmentRequest(String learnerId) {
    }
}

@RestControllerAdvice
class EnrollmentExceptionHandler {

    @ExceptionHandler(UnknownOfferingException.class)
    public ResponseEntity<ApiError> handleUnknownOffering(UnknownOfferingException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiError("UNKNOWN_OFFERING", exception.getMessage()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleUnreadableRequest() {
        return ResponseEntity.badRequest()
                .body(new ApiError("INVALID_REQUEST", "Request body must be valid JSON"));
    }

    public record ApiError(String error, String message) {
    }
}
