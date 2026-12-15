package app.data;

import java.util.HashMap;
import java.util.Map;

/**
 * Design settings as "key = value" lines, the same text whether it comes from the web form,
 * the Android app or a file on the command line. Lines starting with '#' are comments.
 */
public final class Settings {

    private final Map<String, String> values = new HashMap<String, String>();

    public static Settings parse(String text) throws InvalidInputException {
        Settings s = new Settings();
        if (text == null) {
            return s;
        }
        String[] lines = text.split("\\r?\\n");
        for (int n = 0; n < lines.length; n++) {
            String line = lines[n].trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            int eq = line.indexOf('=');
            if (eq <= 0) {
                throw new InvalidInputException("settings line " + (n + 1)
                        + " is not 'key = value': " + line);
            }
            s.values.put(line.substring(0, eq).trim(), line.substring(eq + 1).trim());
        }
        return s;
    }

    public Settings put(String key, String value) {
        values.put(key, value);
        return this;
    }

    public boolean has(String key) {
        return values.containsKey(key);
    }

    public String text(String key, String fallback) {
        String v = values.get(key);
        return v == null || v.isEmpty() ? fallback : v;
    }

    /** A number in [min, max]; the fallback is used when the key is absent. */
    public double number(String key, double fallback, double min, double max)
            throws InvalidInputException {
        String v = values.get(key);
        double x;
        if (v == null || v.isEmpty()) {
            x = fallback;
        } else {
            try {
                x = Double.parseDouble(v);
            } catch (NumberFormatException e) {
                throw new InvalidInputException("'" + key + "' must be a number, got '" + v + "'");
            }
        }
        if (Double.isNaN(x) || x < min || x > max) {
            throw new InvalidInputException("'" + key + "' must be between " + min + " and "
                    + max + ", got " + x);
        }
        return x;
    }

    public int integer(String key, int fallback, int min, int max) throws InvalidInputException {
        double x = number(key, fallback, min, max);
        if (x != Math.rint(x)) {
            throw new InvalidInputException("'" + key + "' must be a whole number, got " + x);
        }
        return (int) x;
    }
}
