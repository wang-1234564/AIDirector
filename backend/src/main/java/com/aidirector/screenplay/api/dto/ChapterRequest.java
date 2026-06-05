package com.aidirector.screenplay.api.dto;

import jakarta.validation.constraints.NotBlank;

public record ChapterRequest(
        @NotBlank String title,
        @NotBlank String content
) {
}
