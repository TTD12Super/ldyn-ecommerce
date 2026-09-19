package com.ldyn.certificate.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.ldyn.certificate.domain.CertificateInput;
import java.time.LocalDate;

public record CertificateRequest(String laboratory, String reportNumber, LocalDate issueDate,
        String verificationUrl, String verificationReference, JsonNode reportedSnapshot, boolean publiclyVisible) {
    public CertificateInput input() { return new CertificateInput(laboratory, reportNumber, issueDate, verificationUrl, verificationReference, reportedSnapshot, publiclyVisible); }
}
