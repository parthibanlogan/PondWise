package app.hydrology;

/**
 * SCS curve-number runoff in SI units (USDA SCS TR-55, 1986, Chapter 2):
 * <pre>
 *   S  = 25400 / CN - 254          potential maximum retention, mm
 *   Ia = 0.2 S                     initial abstraction, mm
 *   Q  = (P - Ia)^2 / (P - Ia + S) for P greater than Ia, otherwise 0   (P, Q in mm)
 * </pre>
 * P and Q are cumulative depths from the start of the storm, so the runoff of one time step is the
 * difference between two cumulative values.
 */
public final class CurveNumberRunoff {

    private CurveNumberRunoff() { }

    public static double retentionMm(double cn) {
        if (!(cn > 0) || cn > 100) {
            throw new IllegalArgumentException("curve number must be in (0, 100], got " + cn);
        }
        return 25400.0 / cn - 254.0;
    }

    /** Cumulative runoff depth (mm) for cumulative rainfall p (mm). */
    public static double runoffMm(double p, double cn) {
        double s = retentionMm(cn);
        double ia = 0.2 * s;
        if (p <= ia) {
            return 0.0;
        }
        return (p - ia) * (p - ia) / (p - ia + s);
    }

    /** Rainfall excess of every step (mm) for a series of step rainfall depths (mm). */
    public static double[] excessSeries(double[] stepRainMm, double cn) {
        double[] excess = new double[stepRainMm.length];
        double cumP = 0.0;
        double cumQ = 0.0;
        for (int i = 0; i < stepRainMm.length; i++) {
            cumP += stepRainMm[i];
            double q = runoffMm(cumP, cn);
            excess[i] = q - cumQ;
            cumQ = q;
        }
        return excess;
    }
}
