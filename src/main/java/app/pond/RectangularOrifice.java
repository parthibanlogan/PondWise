package app.pond;

import app.util.Fmt;

/**
 * A rectangular opening (width b, height d) whose bottom edge is at the invert level.
 * <pre>
 *   free-surface (weir) flow:  Qw = Cd (2/3) sqrt(2g) b h^1.5            h = stage - invert
 *   submerged orifice flow:    Qo = Cd b d sqrt(2g (h - d/2))             (head on the centre)
 *   discharge = Qw while h is at most d, then the smaller of Qw and Qo
 * </pre>
 * Taking the smaller of the two equations gives one curve that is continuous, starts as weir flow
 * while the opening is not full and becomes orifice flow once it is drowned. This blending rule is
 * a modelling choice of this project; a laboratory rating would replace it in a real design.
 */
public final class RectangularOrifice implements Outlet {

    public static final double G = 9.81;

    private final double invertM;
    private final double widthM;
    private final double heightM;
    private final double cd;

    public RectangularOrifice(double invertM, double widthM, double heightM, double cd) {
        if (!(widthM > 0) || !(heightM > 0) || !(cd > 0) || cd > 1) {
            throw new IllegalArgumentException("orifice width, height and Cd must be positive (Cd at most 1)");
        }
        this.invertM = invertM;
        this.widthM = widthM;
        this.heightM = heightM;
        this.cd = cd;
    }

    /** Discharge of an opening 1 m wide (m2/s), used to size the width for a target flow. */
    public static double unitDischarge(double headM, double heightM, double cd) {
        if (headM <= 0) {
            return 0.0;
        }
        double weir = cd * (2.0 / 3.0) * Math.sqrt(2.0 * G) * headM * Math.sqrt(headM);
        if (headM <= heightM) {
            return weir;                 // opening not yet full: free-surface flow
        }
        double orifice = cd * heightM * Math.sqrt(2.0 * G * (headM - heightM / 2.0));
        return Math.min(weir, orifice);
    }

    @Override
    public double discharge(double stageM) {
        return widthM * unitDischarge(stageM - invertM, heightM, cd);
    }

    public double invertM() { return invertM; }
    public double widthM() { return widthM; }
    public double heightM() { return heightM; }
    public double cd() { return cd; }

    @Override
    public String describe() {
        return "Rectangular orifice " + Fmt.fixed(widthM, 3) + " m wide x " + Fmt.fixed(heightM, 3)
                + " m high, invert " + Fmt.fixed(invertM, 2) + " m, Cd " + Fmt.fixed(cd, 2);
    }
}
