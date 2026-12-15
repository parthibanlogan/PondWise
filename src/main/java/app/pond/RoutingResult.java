package app.pond;

import app.hydrology.Hydrograph;

/** Everything the storage-indication routing produced, step by step and in summary. */
public final class RoutingResult {

    private final Hydrograph inflow;
    private final Hydrograph outflow;
    private final double[] stage;
    private final double[] storage;
    private final double massBalanceErrorM3;
    private final double maxTableMismatch;

    RoutingResult(Hydrograph inflow, Hydrograph outflow, double[] stage, double[] storage,
                  double massBalanceErrorM3, double maxTableMismatch) {
        this.inflow = inflow;
        this.outflow = outflow;
        this.stage = stage;
        this.storage = storage;
        this.massBalanceErrorM3 = massBalanceErrorM3;
        this.maxTableMismatch = maxTableMismatch;
    }

    public Hydrograph inflow() { return inflow; }
    public Hydrograph outflow() { return outflow; }
    public double[] stage() { return stage.clone(); }
    public double[] storage() { return storage.clone(); }

    public double peakOutflow() { return outflow.peak(); }

    public double maxStage() {
        double m = 0.0;
        for (double h : stage) {
            m = Math.max(m, h);
        }
        return m;
    }

    public double maxStorage() {
        double m = 0.0;
        for (double s : storage) {
            m = Math.max(m, s);
        }
        return m;
    }

    public double finalStorage() {
        return storage[storage.length - 1];
    }

    /** Inflow volume minus outflow volume minus storage left at the end (m3); ideally 0. */
    public double massBalanceErrorM3() { return massBalanceErrorM3; }

    /**
     * Largest difference between the outflow found by the routing and the rating curve at the
     * routed stage, as a fraction of peak outflow. It measures the error of the lookup table.
     */
    public double maxTableMismatch() { return maxTableMismatch; }
}
