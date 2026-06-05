package com.aidirector.screenplay.api.dto;

import jakarta.validation.constraints.NotBlank;

public record ValidateYamlRequest(
        @NotBlank String yaml
) {
}
