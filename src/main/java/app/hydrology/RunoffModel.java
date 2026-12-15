package app.hydrology;

/**
 * Turns rainfall into a direct-runoff hydrograph for one catchment condition:
 * rainfall (mm per step) -> curve-number excess (mm per step) -> SCS unit hydrograph convolution.
 */
public final class RunoffModel {

    private final CatchmentCondition condition;
    private final double stepHours;
    private final UnitHydrograph unitHydrograph;

    public RunoffModel(CatchmentCondition condition, double stepHours) {
        this.condition = condition;
        this.stepHours = stepHours;
        this.unitHydrograph = new UnitHydrograph(condition.areaKm2(), condition.tcHours(), stepHours);
    }

    public UnitHydrograph unitHydrograph() { return unitHydrograph; }
    public CatchmentCondition condition() { return condition; }

    /**
     * @param stepRainMm rainfall per model step (already disaggregated to stepHours)
     * @param length     number of output ordinates (long enough to hold the recession)
     */
    public Hydrograph hydrograph(double[] stepRainMm, int length) {
        double[] excess = condition.excessMm(stepRainMm);
        return new Hydrograph(condition.name(), unitHydrograph.convolve(excess, length), stepHours);
    }

    /** Total rainfall excess (mm) for the storm. */
    public double runoffDepthMm(double[] stepRainMm) {
        double sum = 0.0;
        for (double e : condition.excessMm(stepRainMm)) {
            sum += e;
        }
        return sum;
    }
}
