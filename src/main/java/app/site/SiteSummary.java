package app.site;

/** Facts about a site window read from the terrain grid. Produced by {@link SiteAnalyzer}. */
public final class SiteSummary {

    final SiteWindow window;
    final double areaM2;
    final double centreLat;
    final double centreLon;
    final int[] classCounts;          // parallel to CurveNumberTable.WORLD_COVER_CLASSES
    final int cellCount;
    final double minElevation;
    final double maxElevation;
    final double meanElevation;
    final int outletRow;
    final int outletCol;
    final int farRow;
    final int farCol;
    final double flowLengthM;
    final double rawSlope;

    SiteSummary(SiteWindow window, double areaM2, double centreLat, double centreLon,
                int[] classCounts, int cellCount, double minElevation, double maxElevation,
                double meanElevation, int outletRow, int outletCol, int farRow, int farCol,
                double flowLengthM, double rawSlope) {
        this.window = window;
        this.areaM2 = areaM2;
        this.centreLat = centreLat;
        this.centreLon = centreLon;
        this.classCounts = classCounts;
        this.cellCount = cellCount;
        this.minElevation = minElevation;
        this.maxElevation = maxElevation;
        this.meanElevation = meanElevation;
        this.outletRow = outletRow;
        this.outletCol = outletCol;
        this.farRow = farRow;
        this.farCol = farCol;
        this.flowLengthM = flowLengthM;
        this.rawSlope = rawSlope;
    }

    public SiteWindow window() { return window; }
    public double areaM2() { return areaM2; }
    public double areaHa() { return areaM2 / 1.0e4; }
    public double centreLat() { return centreLat; }
    public double centreLon() { return centreLon; }
    public int cellCount() { return cellCount; }
    public int classCount(int index) { return classCounts[index]; }
    public double classFraction(int index) { return classCounts[index] / (double) cellCount; }
    public double minElevation() { return minElevation; }
    public double maxElevation() { return maxElevation; }
    public double meanElevation() { return meanElevation; }
    public double reliefM() { return maxElevation - minElevation; }
    public int outletRow() { return outletRow; }
    public int outletCol() { return outletCol; }
    public int farRow() { return farRow; }
    public int farCol() { return farCol; }
    /** Straight-line distance from the outlet cell to the farthest cell edge (m). */
    public double flowLengthM() { return flowLengthM; }
    /** Fall from the farthest cell to the outlet divided by the flow length (may be below 0.005). */
    public double rawSlope() { return rawSlope; }
}
