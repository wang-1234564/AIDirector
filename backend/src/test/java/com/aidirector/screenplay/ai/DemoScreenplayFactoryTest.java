package com.aidirector.screenplay.ai;

import com.aidirector.screenplay.api.dto.ChapterRequest;
import com.aidirector.screenplay.api.dto.ConversionOptionsRequest;
import com.aidirector.screenplay.api.dto.ConversionRequest;
import com.aidirector.screenplay.api.dto.ValidateYamlResponse;
import com.aidirector.screenplay.schema.ScreenplaySchemaService;
import com.aidirector.screenplay.service.NovelPreprocessor;
import com.aidirector.screenplay.service.PreparedChapter;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DemoScreenplayFactoryTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final DemoScreenplayFactory factory = new DemoScreenplayFactory(objectMapper);
    private final ScreenplaySchemaService schemaService = new ScreenplaySchemaService(objectMapper);

    @Test
    void createsSchemaValidDemoYaml() {
        ConversionRequest request = new ConversionRequest(
                "雾港来信",
                List.of(
                        new ChapterRequest("第一章", "林夏抵达雾港时发现一封没有署名的旧信，信中警告她不要相信灯塔上的人。"),
                        new ChapterRequest("第二章", "林夏遇见守塔人周砚，对方回避旧案真相，却在听到寄信日期时露出破绽。"),
                        new ChapterRequest("第三章", "林夏在旧仓库找到刻着父亲名字的怀表，确认当年失踪并不是意外。")
                ),
                new ConversionOptionsRequest("悬疑", "影视剧本初稿", "zh-CN", false)
        );
        List<PreparedChapter> chapters = NovelPreprocessor.prepare(request);

        String json = factory.createDemoJson(request, chapters);
        String yaml = schemaService.jsonToYaml(json);
        ValidateYamlResponse validation = schemaService.validateYaml(yaml);

        assertThat(validation.valid()).isTrue();
        assertThat(yaml).contains("schema_version", "quality_report", "chapter_coverage");
    }
}
