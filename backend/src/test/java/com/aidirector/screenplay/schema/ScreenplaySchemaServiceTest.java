package com.aidirector.screenplay.schema;

import com.aidirector.screenplay.api.dto.ValidateYamlResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ScreenplaySchemaServiceTest {

    private final ScreenplaySchemaService service = new ScreenplaySchemaService(new ObjectMapper());

    @Test
    void validatesMinimalScreenplayYaml() {
        ValidateYamlResponse response = service.validateYaml(validYaml());

        assertThat(response.valid()).isTrue();
        assertThat(response.errors()).isEmpty();
        assertThat(response.normalizedYaml()).contains("schema_version");
    }

    @Test
    void reportsPrecisePathForInvalidDialogueBlock() {
        String invalidYaml = validYaml().replace("        character_id: char_protagonist\n", "");

        ValidateYamlResponse response = service.validateYaml(invalidYaml);

        assertThat(response.valid()).isFalse();
        assertThat(response.errors()).anySatisfy(issue -> {
            assertThat(issue.path()).contains("script_blocks");
            assertThat(issue.message()).contains("character_id");
        });
    }

    private String validYaml() {
        return """
                schema_version: 1.0.0
                metadata:
                  title: 示例小说
                  author: ""
                  language: zh-CN
                  genre: 悬疑
                  adaptation_style: 影视剧本初稿
                  logline: 主角发现秘密并做出选择。
                  themes:
                    - 秘密
                source:
                  chapter_count: 3
                  chapters:
                    - chapter_id: ch_001
                      title: 第一章
                      summary: 主角发现线索。
                    - chapter_id: ch_002
                      title: 第二章
                      summary: 冲突升级。
                    - chapter_id: ch_003
                      title: 第三章
                      summary: 主角做出选择。
                characters:
                  - character_id: char_protagonist
                    name: 主角
                    aliases: []
                    dramatic_function: 主角
                    goal: 找到真相
                    voice: 克制、直接
                    relationships: []
                locations:
                  - location_id: loc_main
                    name: 主要地点
                    type: 内景
                    visual_description: 一个可继续细化的主要空间。
                structure:
                  acts:
                    - act_id: act_1
                      title: 第一幕
                      purpose: 建立冲突
                      scene_ids:
                        - sc_001
                scenes:
                  - scene_id: sc_001
                    title: 发现秘密
                    source_chapter_ids:
                      - ch_001
                    setting:
                      location_id: loc_main
                      time_of_day: 夜
                    characters_present:
                      - char_protagonist
                    dramatic_purpose: 推动主角进入冲突
                    beats:
                      - 主角发现线索
                    script_blocks:
                      - type: action
                        text: 主角站在昏暗房间里。
                      - type: dialogue
                        character_id: char_protagonist
                        text: 我终于明白了。
                continuity:
                  timeline:
                    - 第一晚
                  props: []
                  open_threads: []
                quality_report:
                  chapter_coverage:
                    - chapter_id: ch_001
                      covered: true
                      notes: 已覆盖。
                    - chapter_id: ch_002
                      covered: true
                      notes: 已覆盖。
                    - chapter_id: ch_003
                      covered: true
                      notes: 已覆盖。
                  model_assumptions: []
                  possible_omissions: []
                  author_questions: []
                """;
    }
}
