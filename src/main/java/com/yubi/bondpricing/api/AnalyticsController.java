package com.yubi.bondpricing.api;

import com.yubi.bondpricing.api.dto.ElasticityRequest;
import com.yubi.bondpricing.elasticity.DemandElasticityAnalyzer;
import com.yubi.bondpricing.elasticity.ElasticityResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/analytics")
@Tag(name = "Analytics", description = "Price elasticity of demand analysis")
public class AnalyticsController {

    private final DemandElasticityAnalyzer analyzer;

    public AnalyticsController(DemandElasticityAnalyzer analyzer) {
        this.analyzer = analyzer;
    }

    @PostMapping("/elasticity")
    @Operation(summary = "Compute midpoint arc price elasticity of demand")
    public ResponseEntity<ElasticityResult> computeElasticity(@Valid @RequestBody ElasticityRequest request) {
        return ResponseEntity.ok(analyzer.analyze(request.toDomain()));
    }
}
