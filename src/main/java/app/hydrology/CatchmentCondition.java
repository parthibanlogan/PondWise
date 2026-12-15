package app.hydrology;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The site in one state, for example "Pre-development" or "Post-development": its area, its
 * longest flow path and the surfaces that cover it. The surface fractions must add up to 1.
 */
public final class CatchmentCondition {

    private final String name;
    private final double areaM2;
    private final double flowLengthM;
    private final double slope;
    private final List<Surface> surfaces;
    private final double tcOverrideHours;

    public CatchmentCondition(String name, double areaM2, double flowLengthM, double slope,
                              List<Surface> surfaces) {
        this(name, areaM2, flowLengthM, slope, surfaces, 0.0);
    }

    /**
     * @param tcOverrideHours a time of concentration measured or computed elsewhere (for example
     *                        by the NRCS velocity method); 0 means "use Kirpich"
     */
    public CatchmentCondition(String name, double areaM2, double flowLengthM, double slope,
                              List<Surface> surfaces, double tcOverrideHours) {
        if (!(areaM2 > 0) || !(flowLengthM > 0)) {
            throw new IllegalArgumentException(name + ": area and flow length must be positive");
        }
        double sum = 0.0;
        for (Surface s : surfaces) {
            sum += s.fraction();
        }
        if (Math.abs(sum - 1.0) > 1e-6) {
            throw new IllegalArgumentException(name + ": surface fractions add up to " + sum
                    + ", not 1");
        }
        this.name = name;
        this.areaM2 = areaM2;
        this.flowLengthM = flowLengthM;
        this.slope = slope;
        if (tcOverrideHours < 0) {
            throw new IllegalArgumentException(name + ": Tc override must not be negative");
        }
        this.surfaces = Collections.unmodifiableList(new ArrayList<Surface>(surfaces));
        this.tcOverrideHours = tcOverrideHours;
    }

    public String name() { return name; }
    public double areaM2() { return areaM2; }
    public double areaKm2() { return areaM2 / 1.0e6; }
    public double areaHa() { return areaM2 / 1.0e4; }
    public double flowLengthM() { return flowLengthM; }
    public double slope() { return slope; }
    public List<Surface> surfaces() { return surfaces; }

    /** Area-weighted curve number (reported only; runoff is computed surface by surface). */
    public double weightedCurveNumber() {
        double cn = 0.0;
        for (Surface s : surfaces) {
            cn += s.fraction() * s.curveNumber();
        }
        return cn;
    }

    public double imperviousFraction() {
        double f = 0.0;
        for (Surface s : surfaces) {
            f += s.fraction() * s.imperviousShare();
        }
        return f;
    }

    /** Area-weighted Kirpich adjustment factor (assumption, see {@link Kirpich}). */
    public double kirpichFactor() {
        double k = 0.0;
        for (Surface s : surfaces) {
            k += s.fraction() * s.kirpichFactor();
        }
        return k;
    }

    public boolean tcOverridden() { return tcOverrideHours > 0; }

    public double tcHours() {
        if (tcOverrideHours > 0) {
            return Math.max(Kirpich.MIN_TC_HOURS, tcOverrideHours);
        }
        return Kirpich.tcHours(flowLengthM, slope, kirpichFactor());
    }

    /**
     * Rainfall excess of every step (mm over the whole site). Runoff is computed for each surface
     * with its own CN and then weighted by area. This avoids the error of a single composite CN,
     * which under-predicts runoff from impervious areas in small storms (TR-55, Chapter 2).
     */
    public double[] excessMm(double[] stepRainMm) {
        double[] total = new double[stepRainMm.length];
        for (Surface s : surfaces) {
            if (s.fraction() == 0.0) {
                continue;
            }
            double[] e = CurveNumberRunoff.excessSeries(stepRainMm, s.curveNumber());
            for (int i = 0; i < total.length; i++) {
                total[i] += s.fraction() * e[i];
            }
        }
        return total;
    }
}
