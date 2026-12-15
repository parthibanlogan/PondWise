package app.pond;

import app.util.Fmt;

/**
 * Emergency spillway modelled as a broad-crested weir:
 * <pre>
 *   Q = C L H^1.5,   H = stage - crest
 * </pre>
 * With critical depth on the crest, the ideal coefficient is (2/3)^1.5 sqrt(g) = 1.705 m^0.5/s.
 * The default 1.70 is that value rounded; real crests lose a little energy, so a site rating or a
 * lower coefficient should be used for final design.
 */
public final class BroadCrestedWeir implements Outlet {

    public static final double IDEAL_C = Math.pow(2.0 / 3.0, 1.5) * Math.sqrt(9.81);

    private final double crestM;
    private final double lengthM;
    private final double coefficient;

    public BroadCrestedWeir(double crestM, double lengthM, double coefficient) {
        if (!(lengthM > 0) || !(coefficient > 0)) {
            throw new IllegalArgumentException("weir length and coefficient must be positive");
        }
        this.crestM = crestM;
        this.lengthM = lengthM;
        this.coefficient = coefficient;
    }

    @Override
    public double discharge(double stageM) {
        double h = stageM - crestM;
        return h <= 0 ? 0.0 : coefficient * lengthM * h * Math.sqrt(h);
    }

    public double crestM() { return crestM; }
    public double lengthM() { return lengthM; }

    @Override
    public String describe() {
        return "Broad-crested spillway " + Fmt.fixed(lengthM, 1) + " m long, crest "
                + Fmt.fixed(crestM, 2) + " m, C " + Fmt.fixed(coefficient, 2);
    }
}
