package app.hydrology;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class CurveNumberRunoffTest {

    @Test
    void handCalculationForCn80AndHundredMillimetres() {
        // S = 25400/80 - 254 = 63.5 mm, Ia = 12.7 mm, Q = 87.3^2 / 150.8 = 50.539... mm
        assertEquals(63.5, CurveNumberRunoff.retentionMm(80), 1e-12);
        assertEquals(87.3 * 87.3 / 150.8, CurveNumberRunoff.runoffMm(100, 80), 1e-12);
        assertEquals(50.54, CurveNumberRunoff.runoffMm(100, 80), 0.005);
    }

    @Test
    void noRunoffUntilInitialAbstractionIsFilled() {
        double ia = 0.2 * CurveNumberRunoff.retentionMm(70);   // 21.77 mm
        assertEquals(0.0, CurveNumberRunoff.runoffMm(ia, 70), 0.0);
        assertEquals(0.0, CurveNumberRunoff.runoffMm(ia - 1, 70), 0.0);
    }

    @Test
    void cn100TurnsAllRainIntoRunoff() {
        assertEquals(42.0, CurveNumberRunoff.runoffMm(42.0, 100), 1e-12);
    }

    @Test
    void stepExcessAddsUpToCumulativeRunoff() {
        double[] rain = {0, 5, 12, 30, 8, 0, 20, 1};
        double sum = 0;
        for (double e : CurveNumberRunoff.excessSeries(rain, 85)) {
            sum += e;
        }
        assertEquals(CurveNumberRunoff.runoffMm(76, 85), sum, 1e-12);
    }

    @Test
    void agreesWithTheLabLibrary() {
        for (int cn = 30; cn <= 98; cn += 4) {
            for (double p = 0; p <= 300; p += 7.5) {
                assertEquals(civiltech.hydrology.ScsCurveNumber.cumulativeRunoffMm(p, cn),
                        CurveNumberRunoff.runoffMm(p, cn), 1e-9, "CN " + cn + ", P " + p);
            }
        }
    }

    @Test
    void rejectsImpossibleCurveNumbers() {
        assertThrows(IllegalArgumentException.class, () -> CurveNumberRunoff.retentionMm(0));
        assertThrows(IllegalArgumentException.class, () -> CurveNumberRunoff.retentionMm(101));
    }
}
