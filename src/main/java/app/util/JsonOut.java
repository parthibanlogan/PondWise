package app.util;

/**
 * A small JSON writer. Commas are inserted automatically, so the calling code reads like the
 * structure it produces:
 * <pre>
 *   JsonOut j = new JsonOut().beginObject();
 *   j.key("peak").num(1.234, 3).key("unit").str("m3/s");
 *   String text = j.endObject().toString();     // {"peak":1.234,"unit":"m3/s"}
 * </pre>
 */
public final class JsonOut {

    private final StringBuilder b = new StringBuilder(4096);
    private boolean[] first = new boolean[32];
    private int depth = 0;
    private boolean afterKey = false;

    private void beforeValue() {
        if (afterKey) {
            afterKey = false;
            return;
        }
        if (depth > 0) {
            if (!first[depth]) {
                b.append(',');
            }
            first[depth] = false;
        }
    }

    private void push() {
        depth++;
        if (depth >= first.length) {
            boolean[] bigger = new boolean[first.length * 2];
            System.arraycopy(first, 0, bigger, 0, first.length);
            first = bigger;
        }
        first[depth] = true;
    }

    public JsonOut beginObject() {
        beforeValue();
        b.append('{');
        push();
        return this;
    }

    public JsonOut endObject() {
        depth--;
        b.append('}');
        return this;
    }

    public JsonOut beginArray() {
        beforeValue();
        b.append('[');
        push();
        return this;
    }

    public JsonOut endArray() {
        depth--;
        b.append(']');
        return this;
    }

    public JsonOut key(String name) {
        beforeValue();
        b.append('"').append(Fmt.jsonEscape(name)).append("\":");
        afterKey = true;
        return this;
    }

    public JsonOut str(String value) {
        beforeValue();
        b.append('"').append(Fmt.jsonEscape(value)).append('"');
        return this;
    }

    public JsonOut num(double value, int decimals) {
        beforeValue();
        b.append(Fmt.fixed(value, decimals));
        return this;
    }

    public JsonOut integer(long value) {
        beforeValue();
        b.append(value);
        return this;
    }

    public JsonOut bool(boolean value) {
        beforeValue();
        b.append(value ? "true" : "false");
        return this;
    }

    public JsonOut nums(double[] values, int decimals) {
        beginArray();
        for (double v : values) {
            num(v, decimals);
        }
        return endArray();
    }

    public JsonOut strs(String[] values) {
        beginArray();
        for (String v : values) {
            str(v);
        }
        return endArray();
    }

    @Override
    public String toString() {
        return b.toString();
    }
}
