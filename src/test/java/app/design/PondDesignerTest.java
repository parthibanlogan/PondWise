package app.design;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import app.hydrology.Hydrograph;
import app.pond.PulsRouter;

class PondDesignerTest {

    /** Triangular hydrograph: rises to qp at tp hours, back to zero at 2.67 tp (SCS triangle). */
    static Hydrograph triangle(double qp, double tp, double step, double scale) {
        int n = (int) Math.ceil(8 * tp / step);
        double[] q = new double[n];
        for (int i = 0; i < n; i++) {
            double t = i * step;
            double v = t <= tp ? qp * t / tp : qp * Math.max(0, 1 - (t - tp) / (1.67 * tp));
            q[i] = scale * v;
        }
        return new Hydrograph("triangle", q, step);
    }

    @Test
    void singleStageMeetsTheRuleWithTheSmallestPond() {
        DesignCriteria c = DesignCriteria.defaults();
        Hydrograph in = triangle(2.0, 0.5, 1.0 / 60, 1.0);
        PondDesign d = PondDesigner.design(in, 1.0, c);
        assertTrue(d.feasible);
        assertTrue(d.routing.maxStage() <= c.activeDepthM + 1e-9);
        assertTrue(d.routing.peakOutflow() <= 1.0 * 1.001);
        assertEquals(1.0, d.orifice.discharge(c.activeDepthM), 1e-9);
        // 0.02 m narrower must fail: the result is the smallest within the tolerance.
        double narrower = d.pond.floorWidthM() - 2 * PondDesigner.WIDTH_TOLERANCE_M;
        double stage = PulsRouter.route(in, PondDesigner.pondFor(narrower, c), d.outlet, 6).maxStage();
        assertTrue(stage > c.activeDepthM);
    }

    @Test
    void routedStorageIsNeverBelowTheIdealOutletBound() {
        Hydrograph in = triangle(3.0, 0.4, 1.0 / 60, 1.0);
        PondDesign d = PondDesigner.design(in, 1.2, DesignCriteria.defaults());
        double bound = StorageBound.minimumStorageM3(in, 1.2);
        assertTrue(d.routing.maxStorage() >= bound);
    }

    @Test
    void idealBoundEqualsTheTriangleAboveTheRelease() {
        double qp = 3.0;
        double tp = 0.5;
        double q = 1.0;
        Hydrograph in = triangle(qp, tp, 0.5 / 3600, 1.0);
        double base = 2.67 * tp * 3600;
        double exact = 0.5 * base * (1 - q / qp) * (qp - q);
        assertEquals(exact, StorageBound.minimumStorageM3(in, q), 1e-3 * exact);
    }

    @Test
    void twoStageAlsoControlsTheSmallStorm() {
        DesignCriteria c = DesignCriteria.defaults();
        Hydrograph big = triangle(2.0, 0.5, 1.0 / 60, 1.0);
        Hydrograph small = triangle(2.0, 0.5, 1.0 / 60, 0.45);
        PondDesign d = PondDesigner.designTwoStage(small, 0.4, big, 1.0, c);
        assertTrue(d.feasible && d.twoStage);
        assertTrue(d.smallStormRouting.peakOutflow() <= 0.4 * 1.001);
        assertTrue(d.smallStormRouting.maxStage() <= d.upperOrifice.invertM() + 1e-9);
        assertTrue(d.routing.peakOutflow() <= 1.0 * 1.001);
        assertTrue(d.routing.maxStage() <= c.activeDepthM + 1e-9);
        assertEquals(1.0, d.outlet.discharge(c.activeDepthM), 1e-9);
    }

    @Test
    void noPondIsNeededWhenThePeakIsAlreadyLowEnough() {
        PondDesign d = PondDesigner.design(triangle(0.5, 0.5, 1.0 / 60, 1.0), 1.0,
                DesignCriteria.defaults());
        assertTrue(d.feasible);
        assertFalse(d.pondNeeded);
    }
}
