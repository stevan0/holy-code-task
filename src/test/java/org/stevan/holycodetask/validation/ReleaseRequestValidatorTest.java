package org.stevan.holycodetask.validation;

import org.junit.jupiter.api.Test;
import org.stevan.holycodetask.dto.ReleaseRequest;
import org.stevan.holycodetask.model.Status;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatCode;

class ReleaseRequestValidatorTest {

    private static final String STATUS_MESSAGE =
            "Release status must be one of: CREATED, IN_DEVELOPMENT, ON_DEV, "
                    + "QA_DONE_ON_DEV, ON_STAGING, QA_DONE_ON_STAGING, ON_PROD, DONE";

    private final ReleaseRequestValidator validator = new ReleaseRequestValidator();

    private ReleaseRequest request(String name, String description) {
        return request(name, description, Status.CREATED);
    }

    private ReleaseRequest request(String name, String description, Status status) {
        return new ReleaseRequest(name, description, status, LocalDate.of(2026, 7, 1));
    }

    @Test
    void acceptsNameStartingWithCapitalEndingWithNumberAndLongEnoughDescription() {
        assertThat(validator.validate(request("Spring 1.0", "First public release"))).isEmpty();
    }

    @Test
    void acceptsNullDescription() {
        assertThat(validator.validate(request("Release 1", null))).isEmpty();
    }

    @Test
    void acceptsDescriptionOfExactlyMinimumLength() {
        String exactly15 = "x".repeat(ReleaseRequestValidator.MIN_DESCRIPTION_LENGTH);
        assertThat(validator.validate(request("Release 1", exactly15))).isEmpty();
    }

    @Test
    void rejectsNameNotStartingWithCapital() {
        assertThat(validator.validate(request("spring 1", null)))
                .containsExactly("Release name must start with a capital letter");
    }

    @Test
    void rejectsNameNotEndingWithNumber() {
        assertThat(validator.validate(request("Spring", null)))
                .containsExactly("Release name must end with a number");
    }

    @Test
    void reportsBothNameViolationsAtOnce() {
        assertThat(validator.validate(request("spring", null)))
                .containsExactly(
                        "Release name must start with a capital letter",
                        "Release name must end with a number");
    }

    @Test
    void rejectsMissingStatus() {
        assertThat(validator.validate(request("Release 1", null, null)))
                .containsExactly(STATUS_MESSAGE);
    }

    @Test
    void acceptsAnyValidStatus() {
        assertThat(validator.validate(request("Release 1", null, Status.ON_PROD))).isEmpty();
    }

    @Test
    void rejectsDescriptionShorterThanMinimum() {
        assertThat(validator.validate(request("Release 1", "too short")))
                .containsExactly(
                        "Release description must be at least 15 characters when provided");
    }

    @Test
    void reportsEveryViolationInOnePass() {
        assertThat(validator.validate(request("spring", "too short")))
                .containsExactly(
                        "Release name must start with a capital letter",
                        "Release name must end with a number",
                        "Release description must be at least 15 characters when provided");
    }

    @Test
    void reportsNameStatusAndDescriptionViolationsTogether() {
        assertThat(validator.validate(request("spring", "too short", null)))
                .containsExactly(
                        "Release name must start with a capital letter",
                        "Release name must end with a number",
                        STATUS_MESSAGE,
                        "Release description must be at least 15 characters when provided");
    }

    @Test
    void validateAndThrowConcatenatesAllMessagesIntoSingleString() {
        assertThatThrownBy(() -> validator.validateAndThrow(request("spring", "too short", null)))
                .isInstanceOf(ValidationException.class)
                .hasMessage("Release name must start with a capital letter; "
                        + "Release name must end with a number; "
                        + STATUS_MESSAGE + "; "
                        + "Release description must be at least 15 characters when provided");
    }

    @Test
    void validateAndThrowDoesNothingForValidRequest() {
        assertThatCode(() -> validator.validateAndThrow(request("Release 1", "First public release")))
                .doesNotThrowAnyException();
    }

    @Test
    void nullRequestIsReportedRatherThanThrowingNpe() {
        assertThat(validator.validate(null)).containsExactly("Release request must not be null");
    }
}
