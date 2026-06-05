package com.aidirector.screenplay.api.dto;

public record ConversionCreateResponse(
        String conversionId,
        String status,
        String statusUrl
) {
}
