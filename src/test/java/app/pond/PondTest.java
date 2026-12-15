package app.pond;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PondTest {

    @Test
    void storageIsTheIntegralOfSurfaceArea() {
        Pond p = new Pond(40, 20, 3);
        int n = 2000;                                  // Simpson's rule, exact for cubics
        double h = 1.8;
        double dh = h / n;
        double sum = p.surfaceArea(0) + p.surfaceArea(h);
        for (int i = 1; i < n; i++) {
            sum += (i % 2 == 1 ? 4 : 2) * p.surfaceArea(i * dh);
        }
        assertEquals(sum * dh / 3.0, p.storage(h), 1e-8);
    }

    @Test
    void verticalWallsGivePrismVolume() {
        Pond p = new Pond(30, 10, 0);
        assertEquals(30 * 10 * 1.25, p.storage(1.25), 1e-12);
    }

    @Test
    void handCalculation() {
        // L=20, W=10, z=2, h=1: 200 + 30*2 + (4/3)*4 = 265.333...
        assertEquals(200 + 60 + 16.0 / 3.0, new Pond(20, 10, 2).storage(1.0), 1e-12);
    }
}
