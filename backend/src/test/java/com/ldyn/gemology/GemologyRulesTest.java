package com.ldyn.gemology;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ldyn.gemology.domain.*;
import com.ldyn.gemology.web.dto.*;
import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.assertj.core.api.Assertions.*;

class GemologyRulesTest {
    private final ObjectMapper mapper = new ObjectMapper();
    private ProductGemology model(String json) throws Exception { return mapper.readValue(json, GemologyRequest.class).toDomain(); }

    @Test void normalizesBoundedSearchableValuesWithoutInventingUnknownFacts() throws Exception {
        var value = model("""
                {"gemology":{"species":"  FEI   CUI ", "primaryColor":" Green ", "comments":"Context only"}}
                """);
        assertThat(value.gemology().species()).isEqualTo("jadeite");
        assertThat(value.gemology().primaryColor()).isEqualTo("green");
        assertThat(value.gemology().origin()).isNull();
        assertThat(value.gemology().treatment()).isNull();
        assertThat(value.gemology().additionalAttributes()).isEmpty();
        assertThat(value.jewelry()).isNull();
        assertThatThrownBy(() -> GemologyRules.text("x".repeat(81), "species", 80, true)).isInstanceOf(GemologyFailure.class);
    }
    @ParameterizedTest @ValueSource(strings = {"A", "B", "C", "B+C"})
    void acceptsOnlyApplicableJadeClasses(String classification) throws Exception {
        var value = model("{\"gemology\":{\"species\":\"jadeite\",\"jadeTreatmentClassification\":\"" + classification + "\"}}");
        assertThat(value.gemology().jadeTreatmentClassification()).isEqualTo(classification);
        assertThatThrownBy(() -> model("{\"gemology\":{\"species\":\"ruby\",\"jadeTreatmentClassification\":\"" + classification + "\"}}"))
                .isInstanceOf(GemologyFailure.class);
    }
    @ParameterizedTest @ValueSource(strings = {
            "{\"gemology\":{\"jadeTreatmentClassification\":\"A\"}}",
            "{\"gemology\":{\"species\":\"jadeite\",\"jadeTreatmentClassification\":\"a\"}}",
            "{\"gemology\":{\"transparency\":\"not-known\"}}",
            "{\"jewelry\":{}}",
            "{\"jewelry\":{\"jewelryType\":\"NECKLACE\",\"innerDiameterMm\":56}}",
            "{\"jewelry\":{\"jewelryType\":\"BANGLE\",\"innerDiameterMm\":56,\"outerDiameterMm\":55}}",
            "{\"jewelry\":{\"jewelryType\":\"RING\",\"beadCount\":12}}",
            "{\"jewelry\":{\"jewelryType\":\"BEAD_BRACELET\",\"beadCount\":0}}"})
    void rejectsInvalidDomainCombinations(String json) {
        assertThatThrownBy(() -> model(json)).isInstanceOf(GemologyFailure.class);
    }
    @ParameterizedTest @ValueSource(strings = {"0", "-0.001", "1000000000", "0.0001"})
    void rejectsNonpositiveOutOfRangeAndExcessPrecision(String value) {
        assertThatThrownBy(() -> GemologyRules.measurement(new BigDecimal(value), "lengthMm")).isInstanceOf(GemologyFailure.class);
    }
    @Test void preservesDecimalPrecisionAndNullableTypeSpecificFields() throws Exception {
        for (JewelryType type : JewelryType.values()) {
            var value = model("{\"jewelry\":{\"jewelryType\":\"" + type + "\",\"jewelryWeightG\":48.125,\"adjustable\":false}}");
            assertThat(value.jewelry().jewelryWeightG()).isEqualByComparingTo("48.125");
            assertThat(value.jewelry().innerDiameterMm()).isNull();
            assertThat(value.jewelry().adjustable()).isFalse();
        }
        assertThat(GemologyRules.measurement(new BigDecimal("0.001000"), "lengthMm")).isEqualByComparingTo("0.001");
    }
    @ParameterizedTest @ValueSource(strings = {
            "{\"jewelry\":{\"jewelryType\":\"UNKNOWN\"}}",
            "{\"jewelry\":{\"jewelryType\":0}}",
            "{\"jewelry\":{\"jewelryType\":\"BANGLE\",\"widthMm\":\"12\"}}",
            "{\"jewelry\":{\"jewelryType\":\"BEAD_BRACELET\",\"beadCount\":1.5}}",
            "{\"gemology\":{\"stoneWeightCt\":\"about 5 cm\"}}",
            "{\"gemology\":{\"price\":1}}",
            "{\"internalNote\":\"not allowed\"}"})
    void rejectsCoercedNumbersUnsupportedTypesAndUnknownFields(String json) {
        assertThatThrownBy(() -> model(json)).isInstanceOf(com.fasterxml.jackson.core.JsonProcessingException.class);
    }
    @Test void supportsOnlyBoundedNumericExtensionFields() throws Exception {
        var value = model("""
                {"gemology":{"additionalAttributes":{"refractiveIndex":1.66,"specificGravity":3.33}},
                 "jewelry":{"jewelryType":"OTHER","additionalAttributes":{"pendantLengthMm":25.125}}}
                """);
        assertThat(value.gemology().additionalAttributes()).containsEntry("refractiveIndex", new BigDecimal("1.66"));
        assertThatThrownBy(() -> value.gemology().additionalAttributes().put("specificGravity", BigDecimal.ONE)).isInstanceOf(UnsupportedOperationException.class);
        for (String invalid : new String[]{"[]", "{\"credential\":1}", "{\"refractiveIndex\":\"<script/>\"}",
                "{\"refractiveIndex\":{\"nested\":1}}", "{\"refractiveIndex\":0}", "{\"refractiveIndex\":1000000}",
                "{\"refractiveIndex\":0.0000001}", "{\"refractiveIndex\":1.2345670000000001}"}) {
            assertThatThrownBy(() -> model("{\"gemology\":{\"additionalAttributes\":" + invalid + "}}")).isInstanceOf(GemologyFailure.class);
        }
        assertThatThrownBy(() -> GemologyRules.extensions(Map.of("secret", BigDecimal.ONE), GemologyRules.STONE_EXTENSIONS))
                .isInstanceOf(GemologyFailure.class);
    }
    @Test void publicMappingExcludesAdminContextAndExtensionFields() throws Exception {
        var profile = model("""
                {"gemology":{"species":"jadeite","comments":"LDYN context","additionalAttributes":{"specificGravity":3.33}}}
                """).gemology();
        var publicJson = mapper.valueToTree(PublicProfileResponse.from(profile));
        assertThat(publicJson.has("comments")).isFalse();
        assertThat(publicJson.has("additionalAttributes")).isFalse();
        assertThat(publicJson.has("createdAt")).isFalse();
        assertThat(publicJson.get("species").asText()).isEqualTo("jadeite");
        assertThat(AdminProfileResponse.from(profile).comments()).isEqualTo("LDYN context");
    }
}
