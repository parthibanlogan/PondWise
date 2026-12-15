package app.hydrology;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class KirpichTest {

    @Test
    void matchesTheFormulaAndTheLabLibrary() {
        double expected = 0.0195 * Math.pow(1000, 0.77) * Math.pow(0.01, -0.385);
        assertEquals(expected, Kirpich.tcMinutes(1000, 0.01, 1.0), 1e-12);
        assertEquals(civiltech.hydrology.Kirpich.minutes(640, 0.03),
                Kirpich.tcMinutes(640, 0.03, 1.0), 1e-12);
        assertEquals(2.0 * expected, Kirpich.tcMinutes(1000, 0.01, 2.0), 1e-12);
    }

    @Test
    void appliesTheMinimumSlopeAndMinimumTc() {
        assertEquals(Kirpich.tcMinutes(500, Kirpich.MIN_SLOPE, 1), Kirpich.tcMinutes(500, 0.0001, 1), 1e-12);
        assertEquals(Kirpich.MIN_TC_HOURS, Kirpich.tcHours(20, 0.2, 0.4), 0.0);
    }
}
