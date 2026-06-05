package com.aidirector.screenplay.service;

import com.aidirector.screenplay.api.dto.ValidateYamlResponse;

import java.time.Instant;

public class ConversionTask {

    private final String id;
    private final String title;
    private final Instant createdAt;
    private volatile ConversionStatus status;
    private volatile String stage;
    private volatile int progress;
    private volatile String screenplayYaml;
    private volatile ValidateYamlResponse validation;
    private volatile String error;
    private volatile Instant updatedAt;

    public ConversionTask(String id, String title) {
        this.id = id;
        this.title = title;
        this.createdAt = Instant.now();
        this.updatedAt = createdAt;
        this.status = ConversionStatus.QUEUED;
        this.stage = "queued";
        this.progress = 0;
    }

    public void running(String stage, int progress) {
        this.status = ConversionStatus.RUNNING;
        updateProgress(stage, progress);
    }

    public void updateProgress(String stage, int progress) {
        this.stage = stage;
        this.progress = Math.max(0, Math.min(100, progress));
        this.updatedAt = Instant.now();
    }

    public void succeeded(String screenplayYaml, ValidateYamlResponse validation) {
        this.status = ConversionStatus.SUCCEEDED;
        this.stage = "completed";
        this.progress = 100;
        this.screenplayYaml = screenplayYaml;
        this.validation = validation;
        this.updatedAt = Instant.now();
    }

    public void failed(String message) {
        this.status = ConversionStatus.FAILED;
        this.stage = "failed";
        this.error = message;
        this.updatedAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public ConversionStatus getStatus() {
        return status;
    }

    public String getStage() {
        return stage;
    }

    public int getProgress() {
        return progress;
    }

    public String getScreenplayYaml() {
        return screenplayYaml;
    }

    public ValidateYamlResponse getValidation() {
        return validation;
    }

    public String getError() {
        return error;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
