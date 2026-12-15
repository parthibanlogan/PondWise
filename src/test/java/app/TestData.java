package app;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import app.data.Era5PrecipGrid;
import app.data.TerrainJsonReader;
import app.design.PondWiseEngine;

/** Loads the real lab data files once for the integration tests (run from the project folder). */
public final class TestData {

    private static PondWiseEngine engine;

    private TestData() { }

    public static String text(String path) throws IOException {
        return new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
    }

    public static synchronized PondWiseEngine engine() throws Exception {
        if (engine == null) {
            engine = new PondWiseEngine(TerrainJsonReader.read(text("web/data/vellore_hills_grid.json")),
                    Era5PrecipGrid.parse(text("web/data/era5_precip_grid.json")));
        }
        return engine;
    }
}
