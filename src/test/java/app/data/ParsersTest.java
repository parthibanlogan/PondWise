package app.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import app.design.ProjectInput;

class ParsersTest {

    private static final String GRID = "{\"rows\":2,\"cols\":3,\"west\":79.0,\"north\":13.0,"
            + "\"cellDeg\":0.001,\"cellSizeX\":100,\"cellSizeY\":110,"
            + "\"elevation\":[1,2,3,4,5,6],\"landCover\":[10,20,30,40,50,60]}";

    @Test
    void readsATerrainGrid() throws Exception {
        TerrainGrid g = TerrainJsonReader.read(GRID);
        assertEquals(2, g.rows());
        assertEquals(6.0, g.elevation(1, 2), 0.0);
        assertEquals(40, g.landCover(1, 0));
        assertEquals(11000.0, g.cellAreaM2(), 1e-9);
    }

    @Test
    void rejectsAGridWithTheWrongNumberOfValues() {
        String bad = GRID.replace("[1,2,3,4,5,6]", "[1,2,3,4,5]");
        InvalidInputException e = assertThrows(InvalidInputException.class,
                () -> TerrainJsonReader.read(bad));
        assertTrue(e.getMessage().contains("elevation"));
    }

    @Test
    void readsRainfallCsvWithCommentsAndHeader() throws Exception {
        RainfallSeries r = RainfallSeries.parseCsv("# comment\ntime,rain_mm\nh1,0.5\nh2,2.0\n\nh3,0\n");
        assertEquals(3, r.size());
        assertEquals(2.5, r.totalMm(), 1e-12);
        assertEquals("h2", r.label(1));
        double[] split = r.disaggregate(4);
        assertEquals(12, split.length);
        assertEquals(0.5, split[4] + split[5] + split[6] + split[7] - 1.5, 1e-12);
    }

    @Test
    void rejectsBadRainfall() {
        assertThrows(InvalidInputException.class, () -> RainfallSeries.parseCsv("t,mm\na,1\nb,-2\n"));
        assertThrows(InvalidInputException.class, () -> RainfallSeries.parseCsv("t,mm\na,1\nb,x\n"));
        assertThrows(InvalidInputException.class, () -> RainfallSeries.parseCsv("# nothing\n"));
    }

    @Test
    void settingsAreCheckedAgainstTheirRanges() throws Exception {
        Settings s = Settings.parse("# demo\nactiveDepth = 2.0\nsoil = b\n");
        assertEquals(2.0, s.number("activeDepth", 1.5, 0.5, 3.0), 0.0);
        assertThrows(InvalidInputException.class, () -> Settings.parse("activeDepth 2"));
        assertThrows(InvalidInputException.class,
                () -> Settings.parse("activeDepth = 9").number("activeDepth", 1, 0.5, 3));
        assertThrows(InvalidInputException.class,
                () -> Settings.parse("size = 7.5").integer("size", 8, 3, 30));
    }

    @Test
    void projectInputRejectsNonsense() {
        assertThrows(InvalidInputException.class, () -> ProjectInput.parse("soil = E"));
        assertThrows(InvalidInputException.class, () -> ProjectInput.parse("roofPercent = 70\npavedPercent = 40"));
        assertThrows(InvalidInputException.class, () -> ProjectInput.parse("outlet = triple"));
        assertThrows(InvalidInputException.class, () -> ProjectInput.parse("orificeHeight = 0.6\nactiveDepth = 0.5"));
    }

    @Test
    void calendarArithmeticRoundTrips() {
        assertEquals(0, Era5PrecipGrid.daysFromCivil(1970, 1, 1));
        int d = Era5PrecipGrid.daysFromCivil(2024, 11, 29);
        int[] back = Era5PrecipGrid.civilFromDays(d);
        assertEquals(2024, back[0]);
        assertEquals(11, back[1]);
        assertEquals(29, back[2]);
        assertEquals(Era5PrecipGrid.daysFromCivil(2024, 3, 1) - 1, Era5PrecipGrid.daysFromCivil(2024, 2, 29));
        assertEquals(-1, Era5PrecipGrid.floorDiv(-1, 1440));
    }
}
