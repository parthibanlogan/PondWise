package app;

import org.teavm.jso.JSExport;

import app.data.Era5PrecipGrid;
import app.data.InvalidInputException;
import app.data.RainfallSeries;
import app.data.TerrainGrid;
import app.data.TerrainJsonReader;
import app.design.DesignReport;
import app.design.PondWiseEngine;
import app.design.Preset;
import app.design.Presets;
import app.design.ProjectInput;
import app.design.ReportJson;
import app.util.Fmt;
import app.util.JsonOut;

/**
 * The bridge between the web page and the Java calculation. TeaVM turns every method marked
 * {@code @JSExport} into a JavaScript function in java/app.js. Every method takes and returns
 * plain text (JSON or "key = value" settings) so the page never handles Java objects.
 *
 * <p>The page calls {@link #init} once with the two lab data files, then {@link #design} each
 * time the user presses Design. Errors come back as {"error": "..."} instead of exceptions.
 */
public class WebApi {

    private static PondWiseEngine engine;

    public static void main(String[] args) {
        // Nothing to start; the page calls init() and design().
    }

    /** Loads the terrain grid and the ERA5 rainfall grid. Returns a short summary or an error. */
    @JSExport
    public static String init(String terrainJson, String era5Json) {
        try {
            TerrainGrid grid = TerrainJsonReader.read(terrainJson);
            Era5PrecipGrid era5 = Era5PrecipGrid.parse(era5Json);
            engine = new PondWiseEngine(grid, era5);
            return new JsonOut().beginObject().key("ok").bool(true)
                    .key("rows").integer(grid.rows()).key("cols").integer(grid.cols())
                    .key("era5Hours").integer(era5.hours()).endObject().toString();
        } catch (InvalidInputException e) {
            return error(e.getMessage());
        } catch (RuntimeException e) {
            return error("could not read the data files: " + e.getMessage());
        }
    }

    /**
     * Runs the full design.
     *
     * @param settings  "key = value" lines (see ProjectInput); unknown keys are ignored
     * @param rainCsv   uploaded hourly rainfall CSV, or an empty string for ERA5 Fengal at the site
     */
    @JSExport
    public static String design(String settings, String rainCsv) {
        if (engine == null) {
            return error("data not loaded yet");
        }
        try {
            ProjectInput in = ProjectInput.parse(settings);
            DesignReport r = engine.run(in, customStorm(rainCsv));
            return ReportJson.write(r);
        } catch (InvalidInputException e) {
            return error(e.getMessage());
        } catch (RuntimeException e) {
            return error("calculation failed: " + e.getMessage());
        }
    }

    /** Land take against pond depth for the same inputs. */
    @JSExport
    public static String depthChart(String settings, String rainCsv) {
        if (engine == null) {
            return error("data not loaded yet");
        }
        try {
            return engine.depthChartJson(ProjectInput.parse(settings), customStorm(rainCsv));
        } catch (InvalidInputException e) {
            return error(e.getMessage());
        } catch (RuntimeException e) {
            return error("calculation failed: " + e.getMessage());
        }
    }

    /** The ready-made sites. */
    @JSExport
    public static String presets() {
        JsonOut j = new JsonOut().beginArray();
        for (Preset p : Presets.ALL) {
            j.beginObject().key("id").str(p.id).key("name").str(p.name).key("row").integer(p.row)
                    .key("col").integer(p.col).key("size").integer(p.size).key("why").str(p.why)
                    .endObject();
        }
        return j.endArray().toString();
    }

    private static RainfallSeries customStorm(String csv) throws InvalidInputException {
        if (csv == null || csv.trim().isEmpty()) {
            return null;
        }
        return RainfallSeries.parseCsv(csv);
    }

    static String error(String message) {
        return "{\"error\":\"" + Fmt.jsonEscape(String.valueOf(message)) + "\"}";
    }
}
