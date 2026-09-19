package com.ldyn.certificate.web;

import com.ldyn.certificate.application.CertificateService;
import com.ldyn.certificate.domain.CertificateRecord;
import com.ldyn.identity.domain.CustomerPrincipal;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/products/{product}/certificates")
public class CertificateController {
    private final CertificateService service;
    public CertificateController(CertificateService service) { this.service=service; }
    @GetMapping public java.util.List<CertificateRecord> list(@PathVariable UUID product) { return service.list(product,false); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public CertificateRecord create(@PathVariable UUID product,@RequestBody CertificateRequest request) { return service.create(product,request.input()); }
    @PutMapping("/{certificate}")
    public CertificateRecord update(@PathVariable UUID product,@PathVariable UUID certificate,@RequestBody CertificateRequest request) { return service.update(product,certificate,request.input()); }
    @DeleteMapping("/{certificate}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID product,@PathVariable UUID certificate) { service.delete(product,certificate); }
}
