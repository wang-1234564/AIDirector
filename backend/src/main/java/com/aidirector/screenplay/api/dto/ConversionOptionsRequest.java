package com.aidirector.screenplay.api.dto;

public record ConversionOptionsRequest(
        String genre,
        String adaptationStyle,
        String language,
        Boolean useFastModel
) {
    public String safeGenre() {
        return isBlank(genre) ? "剧情" : genre.trim();
    }

    public String safeAdaptationStyle() {
        return isBlank(adaptationStyle) ? "影视剧本初稿" : adaptationStyle.trim();
    }

    public String safeLanguage() {
        return isBlank(language) ? "zh-CN" : language.trim();
    }

    public boolean safeUseFastModel() {
        return Boolean.TRUE.equals(useFastModel);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
