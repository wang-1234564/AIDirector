package com.aidirector.screenplay.prompt;

import com.aidirector.screenplay.api.dto.ConversionOptionsRequest;
import com.aidirector.screenplay.api.dto.ConversionRequest;
import com.aidirector.screenplay.service.PreparedChapter;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
public class PromptBuilder {

    public String systemPrompt() {
        return """
                你是专业中文影视编剧和剧本统筹。你的任务是把小说章节改编为结构化剧本初稿。

                必须遵守：
                1. 只输出合法 JSON，不要 Markdown，不要解释，不要 YAML。
                2. JSON 顶层必须是 ScreenplayDocument。
                3. schema_version 必须是 "1.0.0"。
                4. 所有 ID 必须使用小写字母、数字和下划线，且以字母开头。
                5. 至少覆盖用户提供的每个章节，并在 quality_report.chapter_coverage 中逐章说明。
                6. dialogue 类型的 script_blocks 必须包含 character_id。
                7. 不要编造与原文冲突的关键事实；必要补全应写入 quality_report.model_assumptions。
                """;
    }

    public String screenplayGenerationPrompt(ConversionRequest request, List<PreparedChapter> chapters) {
        ConversionOptionsRequest options = request.safeOptions();
        return """
                请把以下小说章节改编为可继续打磨的影视剧本初稿。

                输出必须严格符合这个 JSON 结构：
                {
                  "schema_version": "1.0.0",
                  "metadata": {
                    "title": "作品标题",
                    "author": "",
                    "language": "zh-CN",
                    "genre": "类型",
                    "adaptation_style": "影视剧本初稿",
                    "logline": "一句话梗概",
                    "themes": ["主题"]
                  },
                  "source": {
                    "chapter_count": 3,
                    "chapters": [{"chapter_id": "ch_001", "title": "第一章", "summary": "摘要", "source_range": "输入章节 1"}]
                  },
                  "characters": [{
                    "character_id": "char_name",
                    "name": "角色名",
                    "aliases": [],
                    "dramatic_function": "主角/反派/盟友等",
                    "goal": "角色目标",
                    "voice": "说话方式",
                    "relationships": []
                  }],
                  "locations": [{
                    "location_id": "loc_main",
                    "name": "地点名",
                    "type": "内景/外景/复合",
                    "visual_description": "视觉描述"
                  }],
                  "structure": {
                    "acts": [{"act_id": "act_1", "title": "第一幕", "purpose": "戏剧目的", "scene_ids": ["sc_001"]}]
                  },
                  "scenes": [{
                    "scene_id": "sc_001",
                    "title": "场景标题",
                    "source_chapter_ids": ["ch_001"],
                    "setting": {"location_id": "loc_main", "time_of_day": "夜", "weather": ""},
                    "characters_present": ["char_name"],
                    "dramatic_purpose": "这场戏推动什么",
                    "beats": ["节拍"],
                    "script_blocks": [
                      {"type": "action", "text": "动作描写", "source_chapter_ids": ["ch_001"]},
                      {"type": "dialogue", "character_id": "char_name", "text": "对白"}
                    ]
                  }],
                  "continuity": {"timeline": [], "props": [], "open_threads": []},
                  "quality_report": {
                    "chapter_coverage": [{"chapter_id": "ch_001", "covered": true, "notes": "覆盖说明"}],
                    "model_assumptions": [],
                    "possible_omissions": [],
                    "author_questions": []
                  }
                }

                改编要求：
                - 标题：%s
                - 类型：%s
                - 语言：%s
                - 风格：%s
                - 场景数量控制在 4 到 9 场，优先保留冲突、选择、转折和可视化动作。
                - 小说心理描写应转成动作、对白、环境或可拍摄的细节。
                - 如果章节信息不足以命名角色，可以使用“主角”等临时名，并在 author_questions 中提示作者确认。

                小说章节：
                %s
                """.formatted(
                request.title().trim(),
                options.safeGenre(),
                options.safeLanguage(),
                options.safeAdaptationStyle(),
                formatChapters(chapters)
        );
    }

    public String repairPrompt(String invalidJson, String errors) {
        return """
                下面的 JSON 没有通过剧本 Schema 校验。请只修复结构和字段，不要改写剧情，不要输出解释，不要 Markdown。

                校验错误：
                %s

                待修复 JSON：
                %s
                """.formatted(errors, invalidJson);
    }

    private String formatChapters(List<PreparedChapter> chapters) {
        return chapters.stream()
                .map(chapter -> """
                        [%s] %s
                        %s
                        """.formatted(chapter.chapterId(), chapter.title(), chapter.content()))
                .collect(Collectors.joining("\n---\n"));
    }
}
