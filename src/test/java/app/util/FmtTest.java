package app.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class FmtTest {

    @Test
    void fixedDecimals() {
        assertEquals("1.235", Fmt.fixed(1.2346, 3));
        assertEquals("0.50", Fmt.fixed(0.5, 2));
        assertEquals("-2.10", Fmt.fixed(-2.1, 2));
        assertEquals("0.00", Fmt.fixed(-0.001, 2));
        assertEquals("12", Fmt.fixed(11.5, 0));
        assertEquals("null", Fmt.fixed(Double.NaN, 2));
    }

    @Test
    void jsonWriterPlacesCommasAndEscapes() {
        String s = new JsonOut().beginObject().key("a").num(1.5, 1).key("b").beginArray()
                .integer(1).integer(2).endArray().key("c").str("say \"hi\"\n").endObject().toString();
        assertEquals("{\"a\":1.5,\"b\":[1,2],\"c\":\"say \\\"hi\\\"\\n\"}", s);
    }
}
