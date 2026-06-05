package com.aidirector.screenplay.api.dto;

import java.time.Instant;

public record ConversionStatusResponse(
        String conversionId,
        String status,
        String title,
        String stage,
        int progress,
        String screenplayYaml,
        ValidateYamlResponse validation,
        String error,
        Instant createdAt,
        Instant updatedAt
) {
}
