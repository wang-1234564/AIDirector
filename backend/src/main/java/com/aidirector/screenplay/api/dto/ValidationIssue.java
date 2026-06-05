package com.aidirector.screenplay.api.dto;

public record ValidationIssue(
        String path,
        String message
) {
}
