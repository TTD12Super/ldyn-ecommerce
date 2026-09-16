package com.ldyn.gemology.web;

import com.ldyn.gemology.application.GemologyService;
import com.ldyn.gemology.web.dto.GemologyRequest;
import com.ldyn.gemology.web.dto.GemologyResponse;
import java.util.UUID;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/products/{productId}/gemology")
public class AdminGemologyController {
    private final GemologyService service;
    public AdminGemologyController(GemologyService service) { this.service = service; }
    @GetMapping public GemologyResponse read(@PathVariable UUID productId) {
        return GemologyResponse.from(service.adminRead(productId));
    }
    @PutMapping public GemologyResponse replace(@PathVariable UUID productId, @RequestBody GemologyRequest request) {
        return GemologyResponse.from(service.replace(productId, request.toDomain()));
    }
}
