package app.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import app.TestData;

/** Checks the published lab data files themselves, and our readers against them. */
class RealDataTest {

    @Test
    void terrainGridHasTheDocumentedShapeAndValues() throws Exception {
        TerrainGrid g = TestData.engine().grid();
        assertEquals(226, g.rows());
        assertEquals(307, g.cols());
        double min = 1e9;
        double max = -1e9;
        for (int r = 0; r < g.rows(); r++) {
            for (int c = 0; c < g.cols(); c++) {
                double z = g.elevation(r, c);
                assertTrue(!Double.isNaN(z), "missing elevation");
                min = Math.min(min, z);
                max = Math.max(max, z);
            }
        }
        assertEquals(166.2, min, 0.05);
        assertEquals(549.5, max, 0.05);
    }

    @Test
    void era5InterpolationReproducesTheLabFengalCsv() throws Exception {
        Era5PrecipGrid era5 = Era5PrecipGrid.parse(TestData.text("web/data/era5_precip_grid.json"));
        RainfallSeries lab = RainfallSeries.parseCsv(TestData.text("web/data/rainfall_fengal_2024.csv"));
        int start = era5.indexOfUtc(2024, 11, 29, 7);
        RainfallSeries mine = era5.seriesAt(12.9230, 79.2108, start, 96);
        assertEquals(96, lab.size());
        for (int i = 0; i < 96; i++) {
            assertEquals(lab.depth(i), mine.depth(i), 0.0011, "hour " + i);
        }
        assertEquals("2024-11-29 12:30 IST", mine.label(0));
        assertEquals("2024-12-03 11:30 IST", mine.label(95));
        assertEquals(126.87, lab.totalMm(), 0.005);
    }
}
