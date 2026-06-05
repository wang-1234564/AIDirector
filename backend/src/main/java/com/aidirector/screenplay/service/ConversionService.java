package com.aidirector.screenplay.service;

import com.aidirector.screenplay.ai.DeepSeekClient;
import com.aidirector.screenplay.ai.DeepSeekException;
import com.aidirector.screenplay.api.dto.ConversionCreateResponse;
import com.aidirector.screenplay.api.dto.ConversionRequest;
import com.aidirector.screenplay.api.dto.ConversionStatusResponse;
import com.aidirector.screenplay.api.dto.ValidateYamlResponse;
import com.aidirector.screenplay.config.ConversionProperties;
import com.aidirector.screenplay.schema.ScreenplaySchemaService;
import com.aidirector.screenplay.schema.ScreenplaySchemaValidationException;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
public class ConversionService {

    private final DeepSeekClient deepSeekClient;
    private final ScreenplaySchemaService schemaService;
    private final ExecutorService executor;
    private final Map<String, ConversionTask> tasks = new ConcurrentHashMap<>();

    public ConversionService(
            DeepSeekClient deepSeekClient,
            ScreenplaySchemaService schemaService,
            ConversionProperties conversionProperties
    ) {
        this.deepSeekClient = deepSeekClient;
        this.schemaService = schemaService;
        this.executor = Executors.newFixedThreadPool(conversionProperties.getMaxParallelism());
    }

    public ConversionCreateResponse createConversion(ConversionRequest request) {
        List<PreparedChapter> chapters = NovelPreprocessor.prepare(request);
        String id = UUID.randomUUID().toString();
        ConversionTask task = new ConversionTask(id, request.title().trim());
        tasks.put(id, task);

        CompletableFuture.runAsync(() -> runConversion(task, request, chapters), executor);
        return new ConversionCreateResponse(id, task.getStatus().name().toLowerCase(), "/api/conversions/" + id);
    }

    public ConversionStatusResponse getConversion(String id) {
        ConversionTask task = tasks.get(id);
        if (task == null) {
            throw new ConversionNotFoundException(id);
        }

        return new ConversionStatusResponse(
                task.getId(),
                task.getStatus().name().toLowerCase(),
                task.getTitle(),
                task.getStage(),
                task.getProgress(),
                task.getScreenplayYaml(),
                task.getValidation(),
                task.getError(),
                task.getCreatedAt(),
                task.getUpdatedAt()
        );
    }

    private void runConversion(ConversionTask task, ConversionRequest request, List<PreparedChapter> chapters) {
        try {
            task.running("preprocessing", 10);
            task.updateProgress("chapter_analysis", 25);
            task.updateProgress("scene_planning", 45);

            task.updateProgress("deepseek_generation", 60);
            String modelJson = deepSeekClient.generateScreenplayJson(request, chapters);

            task.updateProgress("schema_validation", 78);
            String screenplayYaml = convertWithOneRepairAttempt(modelJson);
            ValidateYamlResponse validation = schemaService.validateYaml(screenplayYaml);
            if (!validation.valid()) {
                throw new ScreenplaySchemaValidationException(validation.errors());
            }

            task.succeeded(validation.normalizedYaml() == null ? screenplayYaml : validation.normalizedYaml(), validation);
        } catch (ScreenplaySchemaValidationException ex) {
            task.failed("剧本结构未通过 Schema 校验: " + schemaService.summarizeErrors(ex.getIssues()));
        } catch (DeepSeekException ex) {
            task.failed(ex.getMessage());
        } catch (Exception ex) {
            task.failed("转换失败: " + ex.getMessage());
        }
    }

    private String convertWithOneRepairAttempt(String modelJson) {
        try {
            return schemaService.jsonToYaml(modelJson);
        } catch (ScreenplaySchemaValidationException ex) {
            String repairedJson = deepSeekClient.repairScreenplayJson(modelJson, schemaService.summarizeErrors(ex.getIssues()));
            return schemaService.jsonToYaml(repairedJson);
        }
    }

    @PreDestroy
    public void shutdown() {
        executor.shutdownNow();
    }
}
