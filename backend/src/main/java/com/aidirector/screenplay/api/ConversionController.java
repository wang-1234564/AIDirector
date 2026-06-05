package com.aidirector.screenplay.api;

import com.aidirector.screenplay.api.dto.ConversionCreateResponse;
import com.aidirector.screenplay.api.dto.ConversionRequest;
import com.aidirector.screenplay.api.dto.ConversionStatusResponse;
import com.aidirector.screenplay.api.dto.ValidateYamlRequest;
import com.aidirector.screenplay.api.dto.ValidateYamlResponse;
import com.aidirector.screenplay.schema.ScreenplaySchemaService;
import com.aidirector.screenplay.service.ConversionService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@CrossOrigin(origins = {"http://localhost:5173", "http://127.0.0.1:5173"})
@RestController
@RequestMapping("/api")
public class ConversionController {

    private final ConversionService conversionService;
    private final ScreenplaySchemaService schemaService;

    public ConversionController(ConversionService conversionService, ScreenplaySchemaService schemaService) {
        this.conversionService = conversionService;
        this.schemaService = schemaService;
    }

    @PostMapping("/conversions")
    public ConversionCreateResponse createConversion(@Valid @RequestBody ConversionRequest request) {
        return conversionService.createConversion(request);
    }

    @GetMapping("/conversions/{id}")
    public ConversionStatusResponse getConversion(@PathVariable String id) {
        return conversionService.getConversion(id);
    }

    @PostMapping("/validate-yaml")
    public ValidateYamlResponse validateYaml(@Valid @RequestBody ValidateYamlRequest request) {
        return schemaService.validateYaml(request.yaml());
    }

    @GetMapping(value = "/schema", produces = MediaType.APPLICATION_JSON_VALUE)
    public String getSchema() {
        return schemaService.getSchemaText();
    }
}
