package com.ldyn.gemology.web.dto;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.ldyn.gemology.domain.JewelryType;
import java.io.IOException;

/** JSON enum ordinals must never become catalog identities. */
public class StrictJewelryTypeDeserializer extends JsonDeserializer<JewelryType> {
    @Override public JewelryType deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        if (parser.currentToken() != JsonToken.VALUE_STRING)
            return (JewelryType) context.handleUnexpectedToken(JewelryType.class, parser);
        try { return JewelryType.valueOf(parser.getText()); }
        catch (IllegalArgumentException exception) {
            return (JewelryType) context.handleWeirdStringValue(JewelryType.class, parser.getText(), "Unsupported jewelry type");
        }
    }
}
