package app.hydrology;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class UnitHydrographTest {

    @Test
    void holdsExactlyOneMillimetreOfRunoff() {
        double[][] cases = {{0.24, 0.3, 2.0 / 60}, {1.0, 0.75, 0.1}, {5.0, 2.0, 0.25}};
        for (double[] c : cases) {
            UnitHydrograph uh = new UnitHydrograph(c[0], c[1], c[2]);
            double v = 0;
            for (double u : uh.ordinates()) {
                v += u * c[2] * 3600.0;
            }
            assertEquals(c[0] * 1e6 * 1e-3, v, 1e-9 * v);
        }
    }

    @Test
    void peakTimeAndRateFollowNeh630() {
        UnitHydrograph uh = new UnitHydrograph(2.0, 1.5, 0.2);
        assertEquals(0.1 + 0.9, uh.peakTimeHours(), 1e-12);    // D/2 + 0.6 Tc
        assertEquals(0.208 * 2.0 / 1.0, uh.peakRate(), 1e-12);
        assertTrue(Math.abs(uh.volumeCorrection() - 1.0) < 0.02, "table integrates to about 1");
    }

    @Test
    void dimensionlessCurveReproducesTable161() {
        assertEquals(1.0, UnitHydrograph.dimensionless(1.0), 0.0);
        assertEquals(0.47, UnitHydrograph.dimensionless(0.5), 1e-12);
        assertEquals(0.28, UnitHydrograph.dimensionless(2.0), 1e-12);
        assertEquals(0.5 * (0.93 + 0.99), UnitHydrograph.dimensionless(0.85), 1e-12);
        assertEquals(0.0, UnitHydrograph.dimensionless(5.0), 0.0);
    }

    @Test
    void identicalToTheLabLibrary() {
        UnitHydrograph mine = new UnitHydrograph(0.2381, 0.3, 2.0 / 60.0);
        civiltech.hydrology.ScsUnitHydrograph lab =
                new civiltech.hydrology.ScsUnitHydrograph(0.2381, 0.3, 2.0 / 60.0);
        assertArrayEquals(lab.ordinates(), mine.ordinates(), 0.0);
    }

    @Test
    void convolutionConservesVolume() {
        double area = 0.5;
        double step = 0.1;
        UnitHydrograph uh = new UnitHydrograph(area, 0.6, step);
        double[] excess = {0, 1.5, 4.0, 2.5, 0, 0.5};
        double[] q = uh.convolve(excess, excess.length + uh.length());
        double v = 0;
        for (double x : q) {
            v += x * step * 3600.0;
        }
        assertEquals(8.5 * 1e-3 * area * 1e6, v, 1e-6);
    }
}
