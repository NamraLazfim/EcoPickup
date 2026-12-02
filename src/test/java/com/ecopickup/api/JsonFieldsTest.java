package com.ecopickup.api;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/**
 * The small JSON reader used for Nominatim responses.
 */
class JsonFieldsTest {

    // UT-54
    @Test
    void firstString_escapedAndMissing_returnsDecodedTextOrNull() {
        // "\\" + "u0053" keeps the JSON unicode escape intact. A single "\\u0053" literal
        // is rewritten by the Java compiler before the test runs.
        String json = "{\"display_name\":\"Jalan\\nSS2\\tPetaling\\\"Jaya " + "\\" + "u0053elangor\",\"lat\":\"3.1\"}";
        assertAll(
                () -> assertEquals("Jalan\nSS2\tPetaling\"Jaya Selangor",
                        JsonFields.firstString(json, "display_name")),
                () -> assertEquals("3.1", JsonFields.firstString(json, "lat")),
                () -> assertNull(JsonFields.firstString(json, "missing"))
        );
    }
}
