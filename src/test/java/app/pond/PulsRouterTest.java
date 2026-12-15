package app.pond;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import app.hydrology.Hydrograph;

class PulsRouterTest {

    /** Test-only outlet: Q = k h. With vertical walls this is a linear reservoir S = K Q. */
    static final class LinearOutlet implements Outlet {
        final double k;

        LinearOutlet(double k) {
            this.k = k;
        }

        @Override
        public double discharge(double stageM) {
            return stageM <= 0 ? 0 : k * stageM;
        }

        @Override
        public String describe() {
            return "linear test outlet";
        }
    }

    @Test
    void matchesTheAnalyticLinearReservoir() {
        double area = 1000.0;          // m2, vertical walls
        double k = 0.5;                // m3/s per m of stage
        double kHours = area / k / 3600.0;   // storage constant K = A / k = 2000 s
        double inflow = 0.8;
        double step = kHours / 50.0;
        int n = 400;
        double[] q = new double[n];
        for (int i = 1; i < n; i++) {
            q[i] = inflow;             // step input starting just after t = 0
        }
        RoutingResult r = PulsRouter.route(new Hydrograph("in", q, step),
                new Pond(Math.sqrt(area), Math.sqrt(area), 0), new LinearOutlet(k), 5.0);
        double[] out = r.outflow().values();
        for (int i = 50; i < n; i += 25) {
            double t = (i - 0.5) * step;     // the input starts halfway through the first step
            double exact = inflow * (1 - Math.exp(-t / kHours));
            assertEquals(exact, out[i], 0.002 * inflow, "t = " + t + " h");
        }
    }

    @Test
    void conservesMassAndAttenuatesThePeak() {
        int n = 600;
        double step = 2.0 / 60.0;
        double[] q = new double[n];
        for (int i = 0; i < 120; i++) {
            q[i] = 1.2 * Math.sin(Math.PI * i / 120.0);
        }
        Hydrograph in = new Hydrograph("in", q, step);
        RectangularOrifice o = new RectangularOrifice(0, 0.6, 0.15, 0.6);
        RoutingResult r = PulsRouter.route(in, new Pond(40, 20, 3), o, 4.0);
        assertTrue(Math.abs(r.massBalanceErrorM3()) < 1e-6 * in.volumeM3());
        assertTrue(r.peakOutflow() < in.peak());
        // Level-pool property: the outflow peak lies on the falling limb, where O = I.
        int k = r.outflow().peakIndex();
        assertTrue(k > in.peakIndex());
        assertEquals(in.at(k), r.peakOutflow(), 0.02 * in.peak());
        assertTrue(r.maxTableMismatch() < 1e-3);
    }

    @Test
    void reportsATooSmallPond() {
        double[] q = new double[200];
        for (int i = 1; i < 200; i++) {
            q[i] = 50.0;
        }
        try {
            PulsRouter.route(new Hydrograph("in", q, 0.1), new Pond(5, 5, 0),
                    new RectangularOrifice(0, 0.1, 0.1, 0.6), 2.0);
        } catch (IllegalStateException expected) {
            assertTrue(expected.getMessage().contains("too small"));
            return;
        }
        throw new AssertionError("overtopping was not detected");
    }
}
