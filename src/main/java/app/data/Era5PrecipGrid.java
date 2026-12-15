package app.data;

/**
 * Hourly ERA5 total precipitation on a 0.25 degree grid around Vellore (lab file
 * era5_precip_grid.json; Hersbach et al., 2020, doi:10.24381/cds.adbb2d47). Each value is the
 * accumulation over the hour ENDING at its time stamp. The array order is [lat][lon][hour].
 *
 * <p>{@link #seriesAt} interpolates bilinearly between the four grid points around a site, the same
 * method the lab used to make rainfall_fengal_2024.csv for the catchment centre.
 */
public final class Era5PrecipGrid {

    private final double[] lats;      // north to south
    private final double[] lons;      // west to east
    private final int hours;
    private final double[] precip;    // flat [lat][lon][hour]
    private final int startDays;      // days since 1970-01-01 of the first time stamp (UTC)
    private final int startHour;      // hour of day of the first time stamp (UTC)

    private Era5PrecipGrid(double[] lats, double[] lons, int hours, double[] precip,
                           int startDays, int startHour) {
        this.lats = lats;
        this.lons = lons;
        this.hours = hours;
        this.precip = precip;
        this.startDays = startDays;
        this.startHour = startHour;
    }

    public static Era5PrecipGrid parse(String json) throws InvalidInputException {
        if (json == null || json.indexOf("\"precip\"") < 0) {
            throw new InvalidInputException("ERA5 file has no 'precip' field");
        }
        double[] lats = flatNumbers(json, "lats");
        double[] lons = flatNumbers(json, "lons");
        double[] p = flatNumbers(json, "precip");
        if (lats.length < 2 || lons.length < 2 || p.length % (lats.length * lons.length) != 0) {
            throw new InvalidInputException("ERA5 file: precip size does not match lats x lons");
        }
        int hours = p.length / (lats.length * lons.length);
        String start = stringValue(json, "start");          // e.g. 2024-11-16T07:00Z
        if (start.length() < 13 || start.charAt(4) != '-' || start.charAt(10) != 'T') {
            throw new InvalidInputException("ERA5 file: 'start' must look like 2024-11-16T07:00Z");
        }
        int y;
        int m;
        int d;
        int h;
        try {
            y = Integer.parseInt(start.substring(0, 4));
            m = Integer.parseInt(start.substring(5, 7));
            d = Integer.parseInt(start.substring(8, 10));
            h = Integer.parseInt(start.substring(11, 13));
        } catch (NumberFormatException e) {
            throw new InvalidInputException("ERA5 file: bad 'start' time " + start);
        }
        for (double v : p) {
            if (!(v >= 0)) {
                throw new InvalidInputException("ERA5 file contains a negative or missing value");
            }
        }
        return new Era5PrecipGrid(lats, lons, hours, p, daysFromCivil(y, m, d), h);
    }

    public int hours() { return hours; }

    public boolean covers(double lat, double lon) {
        return lat <= lats[0] && lat >= lats[lats.length - 1]
                && lon >= lons[0] && lon <= lons[lons.length - 1];
    }

    /** Index of the hour whose UTC end time is the given date and hour, or -1 if not stored. */
    public int indexOfUtc(int year, int month, int day, int hour) {
        int i = (daysFromCivil(year, month, day) - startDays) * 24 + hour - startHour;
        return i >= 0 && i < hours ? i : -1;
    }

    private double value(int iLat, int iLon, int t) {
        return precip[(iLat * lons.length + iLon) * hours + t];
    }

    /** Hourly rainfall at a point, bilinear between the four surrounding grid points. */
    public RainfallSeries seriesAt(double lat, double lon, int startIndex, int count)
            throws InvalidInputException {
        if (!covers(lat, lon)) {
            throw new InvalidInputException("site " + lat + " N " + lon + " E is outside the ERA5 grid");
        }
        if (startIndex < 0 || count < 1 || startIndex + count > hours) {
            throw new InvalidInputException("requested hours are outside the ERA5 record");
        }
        int i = 0;
        while (i < lats.length - 2 && lats[i + 1] >= lat) {
            i++;
        }
        int j = 0;
        while (j < lons.length - 2 && lons[j + 1] <= lon) {
            j++;
        }
        double fy = (lats[i] - lat) / (lats[i] - lats[i + 1]);
        double fx = (lon - lons[j]) / (lons[j + 1] - lons[j]);
        double[] depth = new double[count];
        String[] labels = new String[count];
        for (int k = 0; k < count; k++) {
            int t = startIndex + k;
            double v = (1 - fy) * (1 - fx) * value(i, j, t) + (1 - fy) * fx * value(i, j + 1, t)
                    + fy * (1 - fx) * value(i + 1, j, t) + fy * fx * value(i + 1, j + 1, t);
            depth[k] = Math.round(v * 1000.0) / 1000.0;     // 0.001 mm, as in the lab CSV files
            labels[k] = istLabel(t);
        }
        return new RainfallSeries(labels, depth, 1.0);
    }

    /** "2024-11-29 12:30 IST": end of hour t in Indian Standard Time (UTC + 5 h 30 min). */
    public String istLabel(int t) {
        int minutes = ((startDays * 24 + startHour + t) * 60) + 330;
        int days = floorDiv(minutes, 1440);
        int inDay = minutes - days * 1440;
        int[] ymd = civilFromDays(days);
        return ymd[0] + "-" + two(ymd[1]) + "-" + two(ymd[2]) + " " + two(inDay / 60) + ":"
                + two(inDay % 60) + " IST";
    }

    /** Floor division (TeaVM-safe replacement for Math.floorDiv). */
    static int floorDiv(int a, int b) {
        int q = a / b;
        if ((a % b != 0) && ((a < 0) != (b < 0))) {
            q--;
        }
        return q;
    }

    private static String two(int v) {
        return v < 10 ? "0" + v : String.valueOf(v);
    }

    /** Days since 1970-01-01 (proleptic Gregorian calendar; H. Hinnant's algorithm). */
    static int daysFromCivil(int y, int m, int d) {
        y -= m <= 2 ? 1 : 0;
        int era = floorDiv(y, 400);
        int yoe = y - era * 400;
        int doy = (153 * (m + (m > 2 ? -3 : 9)) + 2) / 5 + d - 1;
        int doe = yoe * 365 + yoe / 4 - yoe / 100 + doy;
        return era * 146097 + doe - 719468;
    }

    static int[] civilFromDays(int z) {
        z += 719468;
        int era = floorDiv(z, 146097);
        int doe = z - era * 146097;
        int yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365;
        int y = yoe + era * 400;
        int doy = doe - (365 * yoe + yoe / 4 - yoe / 100);
        int mp = (5 * doy + 2) / 153;
        int d = doy - (153 * mp + 2) / 5 + 1;
        int m = mp + (mp < 10 ? 3 : -9);
        return new int[] {m <= 2 ? y + 1 : y, m, d};
    }

    private static String stringValue(String json, String key) throws InvalidInputException {
        int at = json.indexOf("\"" + key + "\"");
        if (at < 0) {
            throw new InvalidInputException("ERA5 file has no '" + key + "'");
        }
        int q1 = json.indexOf('"', json.indexOf(':', at) + 1);
        int q2 = json.indexOf('"', q1 + 1);
        if (q1 < 0 || q2 < 0) {
            throw new InvalidInputException("ERA5 file: '" + key + "' is not text");
        }
        return json.substring(q1 + 1, q2);
    }

    /** All numbers inside the (possibly nested) array that follows "key", in reading order. */
    private static double[] flatNumbers(String json, String key) throws InvalidInputException {
        int at = json.indexOf("\"" + key + "\"");
        if (at < 0) {
            throw new InvalidInputException("ERA5 file has no '" + key + "'");
        }
        int i = json.indexOf('[', at);
        if (i < 0) {
            throw new InvalidInputException("ERA5 file: '" + key + "' is not an array");
        }
        double[] buf = new double[1024];
        int n = 0;
        int depth = 0;
        int len = json.length();
        while (i < len) {
            char c = json.charAt(i);
            if (c == '[') {
                depth++;
                i++;
            } else if (c == ']') {
                depth--;
                i++;
                if (depth == 0) {
                    break;
                }
            } else if (c == ',' || Character.isWhitespace(c)) {
                i++;
            } else {
                int end = i;
                while (end < len && ",] \n\r\t".indexOf(json.charAt(end)) < 0) {
                    end++;
                }
                if (n == buf.length) {
                    double[] bigger = new double[buf.length * 2];
                    System.arraycopy(buf, 0, bigger, 0, n);
                    buf = bigger;
                }
                try {
                    buf[n++] = Double.parseDouble(json.substring(i, end));
                } catch (NumberFormatException e) {
                    throw new InvalidInputException("ERA5 file: bad number in '" + key + "'");
                }
                i = end;
            }
        }
        if (depth != 0) {
            throw new InvalidInputException("ERA5 file: array '" + key + "' is not closed");
        }
        double[] out = new double[n];
        System.arraycopy(buf, 0, out, 0, n);
        return out;
    }
}
