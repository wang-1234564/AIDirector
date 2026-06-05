package com.aidirector.screenplay.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ConversionRequest(
        @NotBlank String title,
        @Valid @NotNull @Size(min = 3, message = "至少需要 3 个章节") List<ChapterRequest> chapters,
        ConversionOptionsRequest options
) {
    public ConversionOptionsRequest safeOptions() {
        return options == null ? new ConversionOptionsRequest(null, null, null, false) : options;
    }
}
