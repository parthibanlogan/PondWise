package app.pond;

import app.hydrology.Hydrograph;

/**
 * Storage-indication (modified Puls) level-pool routing. For every step dt the continuity
 * equation, averaged over the step, is
 * <pre>
 *   (I1 + I2) + (2 S1 / dt - O1) = 2 S2 / dt + O2
 * </pre>
 * The left side is known. The right side N(h) = 2 S(h) / dt + O(h) rises with the stage h, so it
 * can be inverted: a table of N against h is built once, and h2 is found by interpolation. The
 * new storage S2 = S(h2) and the outflow O2 = (left side) - 2 S2 / dt then satisfy the continuity
 * equation exactly, so no water is created or lost by the numerical method.
 */
public final class PulsRouter {

    /** Stage spacing of the lookup table (m). */
    public static final double TABLE_STEP_M = 0.002;

    private PulsRouter() { }

    public static RoutingResult route(Hydrograph inflow, Pond pond, Outlet outlet,
                                      double maxStageM) {
        double dt = inflow.stepHours() * 3600.0;
        int n = inflow.size();

        // Lookup table N(h) = 2S/dt + O, from the floor up to maxStageM.
        int rows = (int) Math.ceil(maxStageM / TABLE_STEP_M) + 1;
        double[] th = new double[rows];
        double[] tn = new double[rows];
        for (int i = 0; i < rows; i++) {
            th[i] = i * TABLE_STEP_M;
            tn[i] = 2.0 * pond.storage(th[i]) / dt + outlet.discharge(th[i]);
        }

        double[] out = new double[n];
        double[] stage = new double[n];
        double[] store = new double[n];
        double peakIn = Math.max(inflow.peak(), 1e-12);
        double mismatch = 0.0;
        for (int t = 1; t < n; t++) {
            double rhs = inflow.at(t - 1) + inflow.at(t) + 2.0 * store[t - 1] / dt - out[t - 1];
            if (rhs > tn[rows - 1]) {
                throw new IllegalStateException("water level would rise above "
                        + maxStageM + " m: the pond and spillway are too small for this storm");
            }
            double h = interpolate(tn, th, rhs);
            double s = pond.storage(h);
            double o = rhs - 2.0 * s / dt;
            if (o < 0) {                  // rounding at the floor: keep continuity, no negative flow
                o = 0.0;
                s = rhs * dt / 2.0;
            }
            stage[t] = h;
            store[t] = s;
            out[t] = o;
            mismatch = Math.max(mismatch, Math.abs(o - outlet.discharge(h)) / peakIn);
        }

        Hydrograph outflow = new Hydrograph("Outflow", out, inflow.stepHours());
        double balance = inflow.volumeM3() - outflow.volumeM3() - store[n - 1];
        return new RoutingResult(inflow, outflow, stage, store, balance, mismatch);
    }

    /** Stage h for which N(h) = target, by binary search and linear interpolation. */
    static double interpolate(double[] tn, double[] th, double target) {
        if (target <= tn[0]) {
            return 0.0;
        }
        int lo = 0;
        int hi = tn.length - 1;
        while (hi - lo > 1) {
            int mid = (lo + hi) >>> 1;
            if (tn[mid] <= target) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        double f = (target - tn[lo]) / (tn[hi] - tn[lo]);
        return th[lo] + f * (th[hi] - th[lo]);
    }
}
