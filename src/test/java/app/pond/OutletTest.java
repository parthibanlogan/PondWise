package app.pond;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

class OutletTest {

    private static final double SQRT2G = Math.sqrt(2 * 9.81);

    @Test
    void orificeIsZeroAtAndBelowItsInvert() {
        RectangularOrifice o = new RectangularOrifice(0.5, 0.4, 0.15, 0.6);
        assertEquals(0.0, o.discharge(0.5), 0.0);
        assertEquals(0.0, o.discharge(0.2), 0.0);
    }

    @Test
    void orificeUsesWeirFlowWhilePartlyFullAndOrificeFlowWhenDrowned() {
        RectangularOrifice o = new RectangularOrifice(0.0, 0.4, 0.15, 0.6);
        double h = 0.10;
        assertEquals(0.6 * (2.0 / 3.0) * SQRT2G * 0.4 * Math.pow(h, 1.5), o.discharge(h), 1e-12);
        h = 1.2;
        assertEquals(0.6 * 0.4 * 0.15 * Math.sqrt(2 * 9.81 * (h - 0.075)), o.discharge(h), 1e-12);
    }

    @Test
    void ratingCurvesAreContinuousAndNeverFall() {
        RectangularOrifice o = new RectangularOrifice(0.3, 0.5, 0.2, 0.6);
        BroadCrestedWeir w = new BroadCrestedWeir(1.5, 5, 1.7);
        CompositeOutlet all = new CompositeOutlet(Arrays.asList(o, w));
        double previous = 0;
        for (int i = 0; i <= 30000; i++) {
            double h = i * 1e-4;
            double q = all.discharge(h);
            assertTrue(q >= previous, "rating fell at h = " + h);
            assertTrue(q - previous < 0.01, "jump at h = " + h);
            previous = q;
        }
    }

    @Test
    void broadCrestedWeirCoefficientAndFormula() {
        assertEquals(1.705, BroadCrestedWeir.IDEAL_C, 5e-4);
        BroadCrestedWeir w = new BroadCrestedWeir(1.5, 4.0, 1.7);
        assertEquals(0.0, w.discharge(1.5), 0.0);
        assertEquals(1.7 * 4.0 * Math.pow(0.3, 1.5), w.discharge(1.8), 1e-12);
    }
}
