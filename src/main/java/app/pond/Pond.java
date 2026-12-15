package app.pond;

/**
 * A detention basin with a rectangular floor (length L, width W) and side slopes of z horizontal
 * to 1 vertical. At depth h the water surface is (L + 2zh) by (W + 2zh), and the stored volume is
 * the exact integral of that area:
 * <pre>
 *   V(h) = L W h + (L + W) z h^2 + (4/3) z^2 h^3
 * </pre>
 */
public final class Pond {

    private final double floorLengthM;
    private final double floorWidthM;
    private final double sideSlope;

    public Pond(double floorLengthM, double floorWidthM, double sideSlope) {
        if (!(floorLengthM > 0) || !(floorWidthM > 0) || sideSlope < 0) {
            throw new IllegalArgumentException("pond floor must be positive and side slope at least 0");
        }
        this.floorLengthM = floorLengthM;
        this.floorWidthM = floorWidthM;
        this.sideSlope = sideSlope;
    }

    public double floorLengthM() { return floorLengthM; }
    public double floorWidthM() { return floorWidthM; }
    public double sideSlope() { return sideSlope; }

    /** Water-surface area (m2) at depth h. */
    public double surfaceArea(double h) {
        if (h <= 0) {
            return floorLengthM * floorWidthM;
        }
        return (floorLengthM + 2 * sideSlope * h) * (floorWidthM + 2 * sideSlope * h);
    }

    /** Stored volume (m3) at depth h. */
    public double storage(double h) {
        if (h <= 0) {
            return 0.0;
        }
        double z = sideSlope;
        return floorLengthM * floorWidthM * h + (floorLengthM + floorWidthM) * z * h * h
                + (4.0 / 3.0) * z * z * h * h * h;
    }

    /** Outer length (m) of the excavation at depth h (top of water or top of bank). */
    public double lengthAt(double h) {
        return floorLengthM + 2 * sideSlope * h;
    }

    public double widthAt(double h) {
        return floorWidthM + 2 * sideSlope * h;
    }
}
