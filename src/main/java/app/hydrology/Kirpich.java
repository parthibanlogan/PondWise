package app.hydrology;

/**
 * Kirpich (1940) time of concentration, metric form:
 * <pre>
 *   Tc [min] = 0.0195 L^0.77 S^-0.385 x k        L in m, S in m/m
 * </pre>
 * The equation was fitted on small rural catchments in Tennessee. The adjustment factor k is the
 * usual one for the surface the water flows over: 2.0 for general overland flow and grassed
 * channels, 1.0 for bare soil, 0.4 for concrete or asphalt (as tabulated from Chow et al., 1988,
 * Applied Hydrology). Mixing them by area is a modelling assumption of this project.
 */
public final class Kirpich {

    /** TR-55 does not use a time of concentration shorter than 0.1 h; neither does PondWise. */
    public static final double MIN_TC_HOURS = 0.1;
    /** Below this slope the equation gives unrealistically long times (assumption, 0.5%). */
    public static final double MIN_SLOPE = 0.005;

    private Kirpich() { }

    public static double tcMinutes(double lengthM, double slope, double k) {
        if (!(lengthM > 0) || !(k > 0)) {
            throw new IllegalArgumentException("length and adjustment factor must be positive");
        }
        double s = Math.max(slope, MIN_SLOPE);
        return 0.0195 * Math.pow(lengthM, 0.77) * Math.pow(s, -0.385) * k;
    }

    /** Time of concentration in hours, never below {@link #MIN_TC_HOURS}. */
    public static double tcHours(double lengthM, double slope, double k) {
        return Math.max(MIN_TC_HOURS, tcMinutes(lengthM, slope, k) / 60.0);
    }
}
