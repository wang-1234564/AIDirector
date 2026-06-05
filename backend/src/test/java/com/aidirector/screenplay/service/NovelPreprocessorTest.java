package com.aidirector.screenplay.service;

import com.aidirector.screenplay.api.dto.ChapterRequest;
import com.aidirector.screenplay.api.dto.ConversionOptionsRequest;
import com.aidirector.screenplay.api.dto.ConversionRequest;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NovelPreprocessorTest {

    @Test
    void rejectsRequestsWithFewerThanThreeChapters() {
        ConversionRequest request = new ConversionRequest(
                "测试小说",
                List.of(
                        new ChapterRequest("第一章", "这一章有足够长的内容用于预处理和校验。"),
                        new ChapterRequest("第二章", "这一章也有足够长的内容用于预处理和校验。")
                ),
                new ConversionOptionsRequest(null, null, null, false)
        );

        assertThatThrownBy(() -> NovelPreprocessor.prepare(request))
                .isInstanceOf(InvalidConversionRequestException.class)
                .hasMessageContaining("至少需要 3 个章节");
    }

    @Test
    void assignsStableChapterIds() {
        ConversionRequest request = new ConversionRequest(
                "测试小说",
                List.of(
                        new ChapterRequest("第一章", "第一章里，主角在雨夜发现关键线索，并决定独自追查事件背后的真相。"),
                        new ChapterRequest("第二章", "第二章里，冲突逐步升级，对手角色出现并试图阻止主角继续接近秘密。"),
                        new ChapterRequest("第三章", "第三章里，主角面对艰难选择，旧线索被重新解释并留下新的悬念。")
                ),
                new ConversionOptionsRequest(null, null, null, false)
        );

        List<PreparedChapter> chapters = NovelPreprocessor.prepare(request);

        assertThat(chapters).extracting(PreparedChapter::chapterId)
                .containsExactly("ch_001", "ch_002", "ch_003");
    }
}
