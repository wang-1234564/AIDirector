package com.aidirector.screenplay.schema;

import com.aidirector.screenplay.api.dto.ValidateYamlResponse;
import com.aidirector.screenplay.api.dto.ValidationIssue;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.fasterxml.jackson.dataformat.yaml.YAMLGenerator;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StreamUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

@Service
public class ScreenplaySchemaService {

    private final ObjectMapper jsonMapper;
    private final ObjectMapper yamlMapper;
    private final String schemaText;
    private final JsonSchema schema;

    public ScreenplaySchemaService(ObjectMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
        YAMLFactory yamlFactory = YAMLFactory.builder()
                .disable(YAMLGenerator.Feature.WRITE_DOC_START_MARKER)
                .build();
        this.yamlMapper = new ObjectMapper(yamlFactory);
        this.schemaText = loadSchemaText();
        this.schema = createSchema(schemaText);
    }

    public String getSchemaText() {
        return schemaText;
    }

    public String jsonToYaml(String modelOutput) {
        try {
            JsonNode node = jsonMapper.readTree(extractJson(modelOutput));
            ValidateYamlResponse validation = validateNode(node);
            if (!validation.valid()) {
                throw new ScreenplaySchemaValidationException(validation.errors());
            }
            return yamlMapper.writerWithDefaultPrettyPrinter().writeValueAsString(node);
        } catch (ScreenplaySchemaValidationException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ScreenplaySchemaParseException("模型输出不是合法 JSON", ex);
        }
    }

    public ValidateYamlResponse validateYaml(String yaml) {
        try {
            JsonNode node = yamlMapper.readTree(yaml);
            return validateNode(node);
        } catch (Exception ex) {
            return new ValidateYamlResponse(false, List.of(new ValidationIssue("$", "YAML 解析失败: " + ex.getMessage())), null);
        }
    }

    public ValidateYamlResponse validateNode(JsonNode node) {
        Set<ValidationMessage> messages = schema.validate(node);
        List<ValidationIssue> errors = messages.stream()
                .sorted(Comparator.comparing(message -> message.getInstanceLocation().toString()))
                .map(message -> new ValidationIssue(message.getInstanceLocation().toString(), message.getMessage()))
                .toList();
        String normalizedYaml = errors.isEmpty() ? writeYaml(node) : null;
        return new ValidateYamlResponse(errors.isEmpty(), errors, normalizedYaml);
    }

    public String summarizeErrors(List<ValidationIssue> issues) {
        return issues.stream()
                .map(issue -> issue.path() + ": " + issue.message())
                .reduce("", (left, right) -> left + "\n" + right)
                .trim();
    }

    private String writeYaml(JsonNode node) {
        try {
            return yamlMapper.writerWithDefaultPrettyPrinter().writeValueAsString(node);
        } catch (JsonProcessingException ex) {
            throw new ScreenplaySchemaParseException("YAML 序列化失败", ex);
        }
    }

    private String loadSchemaText() {
        try {
            ClassPathResource resource = new ClassPathResource("schemas/screenplay.schema.json");
            return StreamUtils.copyToString(resource.getInputStream(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new IllegalStateException("无法加载剧本 JSON Schema", ex);
        }
    }

    private JsonSchema createSchema(String text) {
        try {
            JsonNode schemaNode = jsonMapper.readTree(text);
            JsonSchemaFactory factory = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V202012);
            return factory.getSchema(schemaNode);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("剧本 JSON Schema 不是合法 JSON", ex);
        }
    }

    private String extractJson(String value) {
        String trimmed = value == null ? "" : value.trim();
        if (trimmed.startsWith("```")) {
            trimmed = trimmed.replaceFirst("^```(?:json)?\\s*", "");
            trimmed = trimmed.replaceFirst("\\s*```$", "");
        }
        int firstObject = trimmed.indexOf('{');
        int lastObject = trimmed.lastIndexOf('}');
        if (firstObject >= 0 && lastObject > firstObject) {
            return trimmed.substring(firstObject, lastObject + 1);
        }
        return trimmed;
    }
}
