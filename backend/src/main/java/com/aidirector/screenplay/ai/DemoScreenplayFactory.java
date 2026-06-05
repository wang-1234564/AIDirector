package com.aidirector.screenplay.ai;

import com.aidirector.screenplay.api.dto.ConversionOptionsRequest;
import com.aidirector.screenplay.api.dto.ConversionRequest;
import com.aidirector.screenplay.service.PreparedChapter;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class DemoScreenplayFactory {

    private final ObjectMapper objectMapper;

    public DemoScreenplayFactory(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String createDemoJson(ConversionRequest request, List<PreparedChapter> chapters) {
        ConversionOptionsRequest options = request.safeOptions();
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("schema_version", "1.0.0");
        root.put("metadata", metadata(request, options));
        root.put("source", source(chapters));
        root.put("characters", characters());
        root.put("locations", locations());
        root.put("structure", structure(chapters));
        root.put("scenes", scenes(chapters));
        root.put("continuity", continuity());
        root.put("quality_report", qualityReport(chapters));

        try {
            return objectMapper.writeValueAsString(root);
        } catch (JsonProcessingException ex) {
            throw new DeepSeekException("生成本地演示剧本失败", ex);
        }
    }

    private Map<String, Object> metadata(ConversionRequest request, ConversionOptionsRequest options) {
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("title", request.title().trim());
        metadata.put("author", "");
        metadata.put("language", options.safeLanguage());
        metadata.put("genre", options.safeGenre());
        metadata.put("adaptation_style", options.safeAdaptationStyle());
        metadata.put("logline", "主角在连续事件中发现关键线索，并被迫做出改变故事走向的选择。");
        metadata.put("themes", List.of("选择", "秘密", "成长"));
        return metadata;
    }

    private Map<String, Object> source(List<PreparedChapter> chapters) {
        Map<String, Object> source = new LinkedHashMap<>();
        source.put("chapter_count", chapters.size());
        List<Map<String, Object>> chapterNodes = new ArrayList<>();
        for (int i = 0; i < chapters.size(); i++) {
            PreparedChapter chapter = chapters.get(i);
            Map<String, Object> node = new LinkedHashMap<>();
            node.put("chapter_id", chapter.chapterId());
            node.put("title", chapter.title());
            node.put("summary", chapter.summary());
            node.put("source_range", "输入章节 " + (i + 1));
            chapterNodes.add(node);
        }
        source.put("chapters", chapterNodes);
        return source;
    }

    private List<Map<String, Object>> characters() {
        Map<String, Object> protagonist = new LinkedHashMap<>();
        protagonist.put("character_id", "char_protagonist");
        protagonist.put("name", "主角");
        protagonist.put("aliases", List.of());
        protagonist.put("dramatic_function", "主角");
        protagonist.put("goal", "理解章节中的关键变化并采取行动");
        protagonist.put("voice", "克制、直接，情绪在关键处爆发");
        protagonist.put("relationships", List.of());

        Map<String, Object> counterpart = new LinkedHashMap<>();
        counterpart.put("character_id", "char_counterpart");
        counterpart.put("name", "对手角色");
        counterpart.put("aliases", List.of());
        counterpart.put("dramatic_function", "制造阻力的人");
        counterpart.put("goal", "阻止主角接近真相");
        counterpart.put("voice", "含蓄、试探，常用反问回避问题");
        counterpart.put("relationships", List.of(Map.of(
                "target_character_id", "char_protagonist",
                "relationship", "推动主角改变的冲突对象"
        )));

        return List.of(protagonist, counterpart);
    }

    private List<Map<String, Object>> locations() {
        Map<String, Object> location = new LinkedHashMap<>();
        location.put("location_id", "loc_main");
        location.put("name", "主要场景");
        location.put("type", "复合");
        location.put("visual_description", "根据原小说章节凝练出的核心空间，可在正式改编时替换为具体地点。");
        return List.of(location);
    }

    private Map<String, Object> structure(List<PreparedChapter> chapters) {
        List<String> sceneIds = new ArrayList<>();
        for (int i = 0; i < chapters.size(); i++) {
            sceneIds.add("sc_" + String.format("%03d", i + 1));
        }
        Map<String, Object> act = new LinkedHashMap<>();
        act.put("act_id", "act_1");
        act.put("title", "第一幕");
        act.put("purpose", "建立人物目标、主要冲突和初步转折");
        act.put("scene_ids", sceneIds);
        return Map.of("acts", List.of(act));
    }

    private List<Map<String, Object>> scenes(List<PreparedChapter> chapters) {
        List<Map<String, Object>> scenes = new ArrayList<>();
        for (int i = 0; i < chapters.size(); i++) {
            PreparedChapter chapter = chapters.get(i);
            String sceneId = "sc_" + String.format("%03d", i + 1);

            Map<String, Object> setting = new LinkedHashMap<>();
            setting.put("location_id", "loc_main");
            setting.put("time_of_day", i == 0 ? "傍晚" : "夜");
            setting.put("weather", "");

            Map<String, Object> action = new LinkedHashMap<>();
            action.put("type", "action");
            action.put("text", "画面从章节核心事件展开：%s".formatted(chapter.summary()));
            action.put("source_chapter_ids", List.of(chapter.chapterId()));

            Map<String, Object> dialogue = new LinkedHashMap<>();
            dialogue.put("type", "dialogue");
            dialogue.put("character_id", "char_protagonist");
            dialogue.put("text", "这件事不能再按原来的方式继续下去了。");

            Map<String, Object> scene = new LinkedHashMap<>();
            scene.put("scene_id", sceneId);
            scene.put("title", chapter.title());
            scene.put("source_chapter_ids", List.of(chapter.chapterId()));
            scene.put("setting", setting);
            scene.put("characters_present", List.of("char_protagonist", "char_counterpart"));
            scene.put("dramatic_purpose", "把 %s 的小说内容转化为可拍摄的冲突场面".formatted(chapter.title()));
            scene.put("beats", List.of("人物进入新局面", "冲突被激活", "留下下一场戏的悬念"));
            scene.put("script_blocks", List.of(action, dialogue));
            scenes.add(scene);
        }
        return scenes;
    }

    private Map<String, Object> continuity() {
        Map<String, Object> continuity = new LinkedHashMap<>();
        continuity.put("timeline", List.of("MVP 演示稿按章节顺序推进时间线。"));
        continuity.put("props", List.of());
        continuity.put("open_threads", List.of("正式接入 DeepSeek 后应根据原文提取伏笔。"));
        return continuity;
    }

    private Map<String, Object> qualityReport(List<PreparedChapter> chapters) {
        List<Map<String, Object>> coverage = new ArrayList<>();
        for (PreparedChapter chapter : chapters) {
            Map<String, Object> node = new LinkedHashMap<>();
            node.put("chapter_id", chapter.chapterId());
            node.put("covered", true);
            node.put("notes", "已生成对应演示场景。");
            coverage.add(node);
        }
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("chapter_coverage", coverage);
        report.put("model_assumptions", List.of("当前未配置 DEEPSEEK_API_KEY，因此返回本地演示剧本。"));
        report.put("possible_omissions", List.of("演示结果不代表真实模型改编质量。"));
        report.put("author_questions", List.of("配置 DeepSeek API Key 后是否需要增加分幕、分集或对白风格选项？"));
        return report;
    }
}
