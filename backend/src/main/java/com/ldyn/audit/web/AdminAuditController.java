package com.ldyn.audit.web;

import com.ldyn.audit.infrastructure.AdminAuditRepository;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/audit-events")
public class AdminAuditController {
    private final AdminAuditRepository repository;
    public AdminAuditController(AdminAuditRepository repository) { this.repository = repository; }
    @GetMapping public List<AdminAuditRepository.Event> recent(@RequestParam(defaultValue = "50") int limit) {
        if (limit < 1 || limit > 200) throw new IllegalArgumentException("limit must be between 1 and 200");
        return repository.recent(limit);
    }
}
