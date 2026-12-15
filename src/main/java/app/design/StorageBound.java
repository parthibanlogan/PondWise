package app.design;

import app.hydrology.Hydrograph;

/**
 * A lower bound on the storage any pond needs, used to check the routed result.
 *
 * <p>No outlet can do better than one that releases the full allowable outflow q whenever water
 * is stored (and the inflow itself when the inflow is smaller and the pond is empty). The storage
 * that this ideal outlet needs follows from the running sum
 * <pre>
 *   S(t) = max(0, S(t - dt) + (I_avg - q) dt),     minimum storage = largest S
 * </pre>
 * (the sequent-peak idea used for reservoir yield). A real orifice releases less than q until the
 * pond is full, so the routed storage must be at least this bound; the ratio between the two shows
 * how much storage the orifice shape costs.
 */
public final class StorageBound {

    private StorageBound() { }

    public static double minimumStorageM3(Hydrograph inflow, double maxOutflow) {
        double dt = inflow.stepHours() * 3600.0;
        double s = 0.0;
        double best = 0.0;
        for (int i = 1; i < inflow.size(); i++) {
            double iAvg = 0.5 * (inflow.at(i - 1) + inflow.at(i));
            s = Math.max(0.0, s + (iAvg - maxOutflow) * dt);
            best = Math.max(best, s);
        }
        return best;
    }
}
