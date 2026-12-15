package app.data;

import java.util.ArrayList;
import java.util.List;

/**
 * A rainfall time series with a constant step (hourly for ERA5).
 *
 * <p>CSV format: optional comment lines starting with '#', one header line, then one row per
 * step. The first column is a time label and the LAST column is the depth in mm. This matches
 * the lab file rainfall_fengal_2024.csv and any spreadsheet export with the same layout.
 */
public final class RainfallSeries {

    private final String[] labels;
    private final double[] depthsMm;
    private final double stepHours;

    public RainfallSeries(String[] labels, double[] depthsMm, double stepHours)
            throws InvalidInputException {
        if (depthsMm == null || depthsMm.length == 0) {
            throw new InvalidInputException("rainfall series is empty");
        }
        if (labels == null || labels.length != depthsMm.length) {
            throw new InvalidInputException("one label is needed for every rainfall value");
        }
        if (!(stepHours > 0)) {
            throw new InvalidInputException("rainfall time step must be positive");
        }
        for (int i = 0; i < depthsMm.length; i++) {
            if (!(depthsMm[i] >= 0) || Double.isInfinite(depthsMm[i])) {
                throw new InvalidInputException("rainfall must be zero or positive (row "
                        + (i + 1) + ": " + depthsMm[i] + ")");
            }
        }
        this.labels = labels.clone();
        this.depthsMm = depthsMm.clone();
        this.stepHours = stepHours;
    }

    /** Parses hourly rainfall from CSV text (see the class comment for the format). */
    public static RainfallSeries parseCsv(String csv) throws InvalidInputException {
        if (csv == null) {
            throw new InvalidInputException("no rainfall data");
        }
        List<String> labels = new ArrayList<String>();
        List<Double> values = new ArrayList<Double>();
        boolean headerSeen = false;
        String[] lines = csv.split("\\r?\\n");
        for (int n = 0; n < lines.length; n++) {
            String line = lines[n].trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] parts = line.split(",");
            String last = parts[parts.length - 1].trim();
            double v;
            try {
                v = Double.parseDouble(last);
            } catch (NumberFormatException e) {
                if (!headerSeen && values.isEmpty()) {
                    headerSeen = true;          // the first non-numeric row is the header
                    continue;
                }
                throw new InvalidInputException("rainfall line " + (n + 1)
                        + " does not end with a number: " + line);
            }
            labels.add(parts.length > 1 ? parts[0].trim() : String.valueOf(values.size() + 1));
            values.add(v);
        }
        if (values.isEmpty()) {
            throw new InvalidInputException("no rainfall values found");
        }
        double[] d = new double[values.size()];
        String[] l = new String[values.size()];
        for (int i = 0; i < d.length; i++) {
            d[i] = values.get(i);
            l[i] = labels.get(i);
        }
        return new RainfallSeries(l, d, 1.0);
    }

    public int size() { return depthsMm.length; }
    public double stepHours() { return stepHours; }
    public double depth(int i) { return depthsMm[i]; }
    public String label(int i) { return labels[i]; }
    public double[] depths() { return depthsMm.clone(); }

    public double totalMm() {
        double s = 0;
        for (double d : depthsMm) {
            s += d;
        }
        return s;
    }

    public double maxMm() {
        double m = 0;
        for (double d : depthsMm) {
            m = Math.max(m, d);
        }
        return m;
    }

    /** A copy with every depth multiplied by factor (for example 1.2 for a 20% wetter storm). */
    public RainfallSeries scaled(double factor) throws InvalidInputException {
        if (!(factor > 0) || factor > 10) {
            throw new InvalidInputException("rainfall factor must be above 0 and at most 10");
        }
        double[] d = new double[depthsMm.length];
        for (int i = 0; i < d.length; i++) {
            d[i] = depthsMm[i] * factor;
        }
        return new RainfallSeries(labels, d, stepHours);
    }

    /**
     * Splits every step into subSteps equal parts (uniform intensity within the hour).
     * ERA5 gives hourly totals only, so this is the simplest assumption that keeps the volume.
     */
    public double[] disaggregate(int subSteps) {
        double[] out = new double[depthsMm.length * subSteps];
        for (int i = 0; i < depthsMm.length; i++) {
            double part = depthsMm[i] / subSteps;
            for (int k = 0; k < subSteps; k++) {
                out[i * subSteps + k] = part;
            }
        }
        return out;
    }
}
