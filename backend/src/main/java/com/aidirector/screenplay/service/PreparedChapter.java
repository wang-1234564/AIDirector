package com.aidirector.screenplay.service;

public record PreparedChapter(
        String chapterId,
        String title,
        String content,
        String summary
) {
}
