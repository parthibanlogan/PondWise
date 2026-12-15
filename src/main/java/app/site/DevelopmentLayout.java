package app.site;

import app.data.InvalidInputException;

/**
 * How the housing layout covers the site: roofs, paved roads and drives, and the rest as lawns
 * and parks. The default 40% roofs and 25% paving gives 65% sealed surface, the figure TR-55
 * Table 2-2a lists for residential lots of 1/8 acre (about 500 m2) or less.
 */
public final class DevelopmentLayout {

    private final double roofShare;
    private final double pavedShare;

    public DevelopmentLayout(double roofPercent, double pavedPercent) throws InvalidInputException {
        if (roofPercent < 0 || pavedPercent < 0 || roofPercent + pavedPercent > 95) {
            throw new InvalidInputException("roofs and paving must be at least 0% and together at most 95%"
                    + " (got " + roofPercent + "% + " + pavedPercent + "%)");
        }
        this.roofShare = roofPercent / 100.0;
        this.pavedShare = pavedPercent / 100.0;
    }

    public double roofShare() { return roofShare; }
    public double pavedShare() { return pavedShare; }
    public double lawnShare() { return 1.0 - roofShare - pavedShare; }
    public double imperviousShare() { return roofShare + pavedShare; }
}
