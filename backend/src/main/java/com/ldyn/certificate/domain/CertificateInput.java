package com.ldyn.certificate.domain;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.ldyn.media.domain.MediaFailure;
import com.ldyn.media.domain.MediaRules;
import java.net.URI;
import java.time.LocalDate;
import java.util.Set;

/** Certificate-reported values only; never updates or derives the normalized gemology profile. */
public record CertificateInput(String laboratory, String reportNumber, LocalDate issueDate,
        String verificationUrl, String verificationReference, JsonNode reportedSnapshot, boolean publiclyVisible) {
    public CertificateInput {
        laboratory = MediaRules.text(laboratory, 160, true);
        reportNumber = MediaRules.text(reportNumber, 160, true);
        verificationReference = MediaRules.text(verificationReference, 240, false);
        verificationUrl = MediaRules.text(verificationUrl, 2048, false);
        if (verificationUrl != null) {
            try {
                URI uri = URI.create(verificationUrl);
                if (!"https".equals(uri.getScheme()) || uri.getHost() == null || uri.getRawUserInfo() != null || uri.getPort() != -1) throw MediaFailure.invalid();
            } catch (IllegalArgumentException exception) { throw MediaFailure.invalid(); }
        }
        if (issueDate != null && (issueDate.getYear() < 1900 || issueDate.getYear() > 9999)) throw MediaFailure.invalid();
        reportedSnapshot = reportedSnapshot == null ? JsonNodeFactory.instance.objectNode() : reportedSnapshot.deepCopy();
        validateSnapshot(reportedSnapshot);
    }
    private static void validateSnapshot(JsonNode snapshot) {
        if (!snapshot.isObject() || snapshot.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 8192) throw MediaFailure.invalid();
        Set<String> textFields = Set.of("species", "variety", "primaryColor", "colorDistribution", "transparency", "shape", "cut", "origin", "treatment", "jadeTreatmentClassification");
        Set<String> measurements = Set.of("stoneWeightCt", "lengthMm", "widthMm", "depthMm");
        snapshot.fields().forEachRemaining(entry -> {
            JsonNode value = entry.getValue(); String key = entry.getKey();
            if (textFields.contains(key)) {
                if (!value.isNull() && !value.isTextual()) throw MediaFailure.invalid();
                MediaRules.text(value.isNull() ? null : value.textValue(), 240, false);
            } else if (measurements.contains(key)) {
                if (!value.isNull() && (!value.isNumber() || value.decimalValue().signum() <= 0 || value.decimalValue().compareTo(new java.math.BigDecimal("1000000000")) >= 0 || value.decimalValue().scale() > 3)) throw MediaFailure.invalid();
            } else if (key.equals("additionalAttributes")) {
                if (!value.isObject() || value.size() > 12) throw MediaFailure.invalid();
                value.fields().forEachRemaining(attribute -> {
                    if (!attribute.getKey().matches("[A-Za-z][A-Za-z0-9_]{0,39}")) throw MediaFailure.invalid();
                    JsonNode content = attribute.getValue();
                    if (content.isTextual()) MediaRules.text(content.textValue(), 240, true);
                    else if (content.isNumber()) { if (content.asText().length() > 24) throw MediaFailure.invalid(); }
                    else if (!content.isBoolean() && !content.isNull()) throw MediaFailure.invalid();
                });
            } else throw MediaFailure.invalid();
        });
    }
}
