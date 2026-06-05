package com.aidirector.screenplay.api.dto;

import java.util.List;

public record ValidateYamlResponse(
        boolean valid,
        List<ValidationIssue> errors,
        String normalizedYaml
) {
}
