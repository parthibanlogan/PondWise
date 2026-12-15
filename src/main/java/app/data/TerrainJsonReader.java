package app.data;

/**
 * Reads the lab's terrain grid file (vellore_hills_grid.json) without any JSON library.
 *
 * <p>Only the keys PondWise needs are read: rows, cols, west, north, cellDeg, cellSizeX, cellSizeY
 * and the two arrays elevation and landCover. Keeping the original file unchanged means the web
 * page, the Android app and the tests all use exactly the data the lab published.
 */
public final class TerrainJsonReader {

    private final String text;

    private TerrainJsonReader(String text) {
        this.text = text;
    }

    public static TerrainGrid read(String json) throws InvalidInputException {
        if (json == null || json.trim().isEmpty()) {
            throw new InvalidInputException("terrain file is empty");
        }
        TerrainJsonReader r = new TerrainJsonReader(json);
        int rows = (int) r.number("rows");
        int cols = (int) r.number("cols");
        double[] elevation = r.numberArray("elevation", rows * cols);
        double[] lc = r.numberArray("landCover", rows * cols);
        int[] landCover = new int[lc.length];
        for (int i = 0; i < lc.length; i++) {
            landCover[i] = (int) Math.round(lc[i]);
        }
        return new TerrainGrid(rows, cols, r.number("west"), r.number("north"),
                r.number("cellDeg"), r.number("cellSizeX"), r.number("cellSizeY"),
                elevation, landCover);
    }

    /** Position just after the colon that follows "key". */
    private int valueStart(String key) throws InvalidInputException {
        String quoted = "\"" + key + "\"";
        int at = text.indexOf(quoted);
        if (at < 0) {
            throw new InvalidInputException("terrain file has no field '" + key + "'");
        }
        int colon = text.indexOf(':', at + quoted.length());
        if (colon < 0) {
            throw new InvalidInputException("terrain file: no value for '" + key + "'");
        }
        return colon + 1;
    }

    private double number(String key) throws InvalidInputException {
        int i = skipSpaces(valueStart(key));
        int end = i;
        while (end < text.length() && "+-0123456789.eE".indexOf(text.charAt(end)) >= 0) {
            end++;
        }
        try {
            return Double.parseDouble(text.substring(i, end));
        } catch (NumberFormatException e) {
            throw new InvalidInputException("terrain file: '" + key + "' is not a number");
        }
    }

    private double[] numberArray(String key, int expected) throws InvalidInputException {
        int i = skipSpaces(valueStart(key));
        if (i >= text.length() || text.charAt(i) != '[') {
            throw new InvalidInputException("terrain file: '" + key + "' is not an array");
        }
        double[] out = new double[expected];
        int n = 0;
        i++;
        while (true) {
            i = skipSpaces(i);
            if (i >= text.length()) {
                throw new InvalidInputException("terrain file: array '" + key + "' is not closed");
            }
            char c = text.charAt(i);
            if (c == ']') {
                break;
            }
            if (c == ',') {
                i++;
                continue;
            }
            int end = i;
            while (end < text.length() && ",] \n\r\t".indexOf(text.charAt(end)) < 0) {
                end++;
            }
            String token = text.substring(i, end);
            if (n >= expected) {
                throw new InvalidInputException("terrain file: '" + key + "' has more than "
                        + expected + " values");
            }
            if (token.equals("null")) {
                out[n++] = Double.NaN;
            } else {
                try {
                    out[n++] = Double.parseDouble(token);
                } catch (NumberFormatException e) {
                    throw new InvalidInputException("terrain file: bad number '" + token
                            + "' in '" + key + "'");
                }
            }
            i = end;
        }
        if (n != expected) {
            throw new InvalidInputException("terrain file: '" + key + "' has " + n
                    + " values, expected " + expected);
        }
        return out;
    }

    private int skipSpaces(int i) {
        while (i < text.length() && Character.isWhitespace(text.charAt(i))) {
            i++;
        }
        return i;
    }
}
