package org.stevan.holycodetask.validation;

import java.util.List;

public interface Validator<T> {

    List<String> validate(T target);

    default void validateAndThrow(T target) {
        List<String> violations = validate(target);
        if (!violations.isEmpty()) {
            throw new ValidationException(String.join("; ", violations));
        }
    }
}
