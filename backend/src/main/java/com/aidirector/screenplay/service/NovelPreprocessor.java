package com.aidirector.screenplay.service;

import com.aidirector.screenplay.api.dto.ChapterRequest;
import com.aidirector.screenplay.api.dto.ConversionRequest;

import java.util.ArrayList;
import java.util.List;

public class NovelPreprocessor {

    private static final int MAX_CHAPTER_CHARS_FOR_PROMPT = 7000;

    private NovelPreprocessor() {
    }

    public static List<PreparedChapter> prepare(ConversionRequest request) {
        if (request.chapters() == null || request.chapters().size() < 3) {
            throw new InvalidConversionRequestException("至少需要 3 个章节才能生成剧本初稿");
        }

        List<PreparedChapter> prepared = new ArrayList<>();
        for (int i = 0; i < request.chapters().size(); i++) {
            ChapterRequest chapter = request.chapters().get(i);
            String title = normalizeWhitespace(chapter.title());
            String content = normalizeWhitespace(chapter.content());
            if (content.length() < 20) {
                throw new InvalidConversionRequestException("第 " + (i + 1) + " 章内容过短，无法稳定改编");
            }

            String clippedContent = content.length() > MAX_CHAPTER_CHARS_FOR_PROMPT
                    ? content.substring(0, MAX_CHAPTER_CHARS_FOR_PROMPT) + "\n...[章节过长，已为 MVP 截断，生产版应改为分块摘要]..."
                    : content;
            prepared.add(new PreparedChapter(
                    "ch_" + String.format("%03d", i + 1),
                    title.isBlank() ? "第 " + (i + 1) + " 章" : title,
                    clippedContent,
                    summarize(content)
            ));
        }
        return prepared;
    }

    private static String normalizeWhitespace(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\r\n", "\n")
                .replace("\r", "\n")
                .replaceAll("[\\t ]+", " ")
                .replaceAll("\\n{3,}", "\n\n")
                .trim();
    }

    private static String summarize(String content) {
        String normalized = normalizeWhitespace(content);
        if (normalized.length() <= 160) {
            return normalized;
        }
        return normalized.substring(0, 160) + "...";
    }
}
