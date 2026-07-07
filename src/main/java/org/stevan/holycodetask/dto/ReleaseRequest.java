package org.stevan.holycodetask.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import org.stevan.holycodetask.model.Status;

import java.time.LocalDate;

public record ReleaseRequest(

        @NotBlank(message = "name must not be blank")
        @Schema(description = "Release name", example = "Spring 1.0", requiredMode = Schema.RequiredMode.REQUIRED)
        String name,

        @Schema(description = "Free-text description of the release", example = "First public release")
        String description,

        @Schema(description = "Current status in the release lifecycle", example = "IN_DEVELOPMENT",
                requiredMode = Schema.RequiredMode.REQUIRED)
        Status status,

        @Schema(description = "Planned or actual release date", example = "2026-07-01")
        LocalDate releaseDate
) {
}
