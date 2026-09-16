package com.ldyn.gemology.web.dto;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectReader;
import java.io.IOException;

/** Preserve extension measurements as decimal numbers before domain validation. */
public class ExactAttributesDeserializer extends JsonDeserializer<JsonNode> {
    private static final ObjectReader READER = new ObjectMapper().readerFor(JsonNode.class)
            .with(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);
    @Override public JsonNode deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        return READER.readValue(parser);
    }
}
