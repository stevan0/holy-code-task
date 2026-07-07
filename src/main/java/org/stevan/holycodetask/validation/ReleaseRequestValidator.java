package org.stevan.holycodetask.validation;

import org.springframework.stereotype.Component;
import org.stevan.holycodetask.dto.ReleaseRequest;
import org.stevan.holycodetask.model.Status;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Component
public class ReleaseRequestValidator implements Validator<ReleaseRequest> {

    static final int MIN_DESCRIPTION_LENGTH = 15;

    private static final Pattern STARTS_WITH_CAPITAL = Pattern.compile("^\\p{Lu}");
    private static final Pattern ENDS_WITH_DIGIT = Pattern.compile("\\d$");

    private static final String ALLOWED_STATUSES = Arrays.stream(Status.values())
            .map(Status::name)
            .collect(Collectors.joining(", "));

    public static final String STATUS_MESSAGE = "Release status must be one of: " + ALLOWED_STATUSES;

    @Override
    public List<String> validate(ReleaseRequest request) {
        if (request == null) {
            return List.of("Release request must not be null");
        }

        List<String> violations = new ArrayList<>();
        checkName(request.name(), violations);
        checkStatus(request.status(), violations);
        checkDescription(request.description(), violations);
        return List.copyOf(violations);
    }

    private void checkName(String name, List<String> violations) {
        if (name == null || !STARTS_WITH_CAPITAL.matcher(name).find()) {
            violations.add("Release name must start with a capital letter");
        }
        if (name == null || !ENDS_WITH_DIGIT.matcher(name).find()) {
            violations.add("Release name must end with a number");
        }
    }

    private void checkStatus(Status status, List<String> violations) {
        if (status == null) {
            violations.add(STATUS_MESSAGE);
        }
    }

    private void checkDescription(String description, List<String> violations) {
        if (description != null && description.length() < MIN_DESCRIPTION_LENGTH) {
            violations.add("Release description must be at least "
                    + MIN_DESCRIPTION_LENGTH + " characters when provided");
        }
    }
}
