package org.delcom.ifs25051springbootcashflow.adapter.ai;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MiniJsonTest {

    @Test
    void parsesScalarsObjectsAndArrays() {
        Map<?, ?> map = (Map<?, ?>) MiniJson.parse(" {\"a\": [1, 2.5, -3e2], \"b\": {\"c\": true, \"d\": false, \"e\": null}} ");
        List<?> a = (List<?>) map.get("a");
        assertEquals(new BigDecimal("1"), a.get(0));
        assertEquals(new BigDecimal("2.5"), a.get(1));
        assertEquals(new BigDecimal("-3e2"), a.get(2));
        Map<?, ?> b = (Map<?, ?>) map.get("b");
        assertEquals(Boolean.TRUE, b.get("c"));
        assertEquals(Boolean.FALSE, b.get("d"));
        assertTrue(b.containsKey("e"));
        assertNull(b.get("e"));
        assertTrue(((Map<?, ?>) MiniJson.parse("{}")).isEmpty());
        assertTrue(((List<?>) MiniJson.parse("[ ]")).isEmpty());
    }

    @Test
    void parsesStringEscapes() {
        // Teks JSON: "\" \\ \/ \b \f \n \r \t A"
        String json = "\"\\\" \\\\ \\/ \\b \\f \\n \\r \\t \\u0041\"";
        assertEquals("\" \\ / \b \f \n \r \t A", MiniJson.parse(json));
    }

    @Test
    void quoteEscapesSpecialCharacters() {
        assertEquals("\"a\\\"b\\\\c\\n\\r\\t\\u0001\u00e9\"", MiniJson.quote("a\"b\\c\n\r\t\u0001\u00e9"));
    }

    @Test
    void rejectsMalformedJson() {
        String[] bad = {
                "", "{", "[", "{1:2}", "{\"a\" 1}", "{\"a\":1 \"b\":2}", "{\"a\":1,}", "[1 2]",
                "\"abc", "\"\\", "\"\\q\"", "\"\\u12", "\"\\uZZZZ\"", "tru", "-", "x", "[] extra"
        };
        for (String text : bad) {
            assertThrows(IllegalArgumentException.class, () -> MiniJson.parse(text), text);
        }
    }
}
