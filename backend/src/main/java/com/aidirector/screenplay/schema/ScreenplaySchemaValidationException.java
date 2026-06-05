package com.aidirector.screenplay.schema;

import com.aidirector.screenplay.api.dto.ValidationIssue;

import java.util.List;

public class ScreenplaySchemaValidationException extends RuntimeException {

    private final List<ValidationIssue> issues;

    public ScreenplaySchemaValidationException(List<ValidationIssue> issues) {
        super("剧本结构未通过 Schema 校验");
        this.issues = issues;
    }

    public List<ValidationIssue> getIssues() {
        return issues;
    }
}
