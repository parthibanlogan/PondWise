package app.hydrology;

/**
 * One kind of surface inside a catchment: its share of the area, its curve number and the
 * Kirpich adjustment factor for water flowing over it. Immutable.
 */
public final class Surface {

    private final String label;
    private final double fraction;
    private final double curveNumber;
    private final double kirpichFactor;
    private final double imperviousShare;

    /**
     * @param imperviousShare part of this surface that is sealed (1 for roofs and roads, 0.65 for
     *                        TR-55 1/8-acre residential land, 0 for lawns and fields)
     */
    public Surface(String label, double fraction, double curveNumber, double kirpichFactor,
                   double imperviousShare) {
        if (fraction < 0 || fraction > 1) {
            throw new IllegalArgumentException(label + ": fraction must be in [0, 1]");
        }
        if (!(curveNumber > 0) || curveNumber > 100) {
            throw new IllegalArgumentException(label + ": curve number must be in (0, 100]");
        }
        if (!(kirpichFactor > 0)) {
            throw new IllegalArgumentException(label + ": Kirpich factor must be positive");
        }
        this.label = label;
        this.fraction = fraction;
        this.curveNumber = curveNumber;
        this.kirpichFactor = kirpichFactor;
        if (imperviousShare < 0 || imperviousShare > 1) {
            throw new IllegalArgumentException(label + ": impervious share must be in [0, 1]");
        }
        this.imperviousShare = imperviousShare;
    }

    public String label() { return label; }
    public double fraction() { return fraction; }
    public double curveNumber() { return curveNumber; }
    public double kirpichFactor() { return kirpichFactor; }
    public double imperviousShare() { return imperviousShare; }
}
