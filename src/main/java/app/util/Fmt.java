package app.util;

/**
 * Number formatting that gives the same text on the JVM, in the browser (TeaVM) and on Android.
 * String.format is avoided on purpose: its rounding and locale rules differ between platforms.
 */
public final class Fmt {

    private static final long[] POW10 = {1L, 10L, 100L, 1000L, 10000L, 100000L, 1000000L};

    private Fmt() { }

    /** x rounded half away from zero to the given number of decimals (0 to 6); "null" for NaN. */
    public static String fixed(double x, int decimals) {
        if (Double.isNaN(x) || Double.isInfinite(x)) {
            return "null";
        }
        if (decimals < 0 || decimals >= POW10.length) {
            throw new IllegalArgumentException("decimals must be 0 to 6");
        }
        long scale = POW10[decimals];
        long v = Math.round(Math.abs(x) * scale);
        boolean negative = x < 0 && v != 0;
        String whole = Long.toString(v / scale);
        String sign = negative ? "-" : "";
        if (decimals == 0) {
            return sign + whole;
        }
        String frac = Long.toString(v % scale + scale).substring(1);
        return sign + whole + "." + frac;
    }

    /** Text safe to put between double quotes in JSON. */
    public static String jsonEscape(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder b = new StringBuilder(s.length() + 8);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"' || c == '\\') {
                b.append('\\').append(c);
            } else if (c == '\n') {
                b.append("\\n");
            } else if (c == '\r') {
                b.append("\\r");
            } else if (c == '\t') {
                b.append("\\t");
            } else if (c < 0x20) {
                b.append(' ');
            } else {
                b.append(c);
            }
        }
        return b.toString();
    }
}
