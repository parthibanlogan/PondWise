package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.PrintStream;

import org.junit.jupiter.api.Test;

/** The text interface used by the web page, the Android app and the command line. */
class WebApiTest {

    @Test
    void presetsListsThreeSites() {
        String p = WebApi.presets();
        assertTrue(p.startsWith("[{\"id\":\"west-cropland\""), p);
        assertEquals(3, p.split("\"id\"").length - 1);
    }

    @Test
    void uploadedRainfallReplacesEra5() throws Exception {
        String csv = TestData.text("web/data/rainfall_fengal_2024.csv");
        String json = WebApiAccess.design("", csv);
        assertTrue(json.contains("\"source\":\"Uploaded hourly rainfall\""), json.substring(0, 200));
        assertTrue(json.contains("\"totalMm\":126.9"));
    }

    @Test
    void depthChartShowsLessLandForDeeperPonds() throws Exception {
        WebApiAccess.design("", "");                       // makes sure the data are loaded
        String json = WebApi.depthChart("outlet = single", "");
        assertTrue(json.contains("\"rows\":["), json);
        int first = json.indexOf("\"footprintM2\":");
        int last = json.lastIndexOf("\"footprintM2\":");
        double shallow = Double.parseDouble(json.substring(first + 14, json.indexOf(',', first)));
        double deep = Double.parseDouble(json.substring(last + 14, json.indexOf(',', last)));
        assertTrue(deep < shallow, shallow + " vs " + deep);
    }

    @Test
    void badDataFilesGiveAnError() {
        assertTrue(WebApi.init("{}", "{}").startsWith("{\"error\":"));
    }

    @Test
    void consoleProgramPrintsAndWritesJson() throws Exception {
        File out = File.createTempFile("pondwise", ".json");
        PrintStream old = System.out;
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buf, true, "UTF-8"));
        try {
            ConsoleApp.main(new String[] {"--json", out.getPath()});
        } finally {
            System.setOut(old);
        }
        String text = buf.toString("UTF-8");
        assertTrue(text.contains("Routed peak"), text);
        assertTrue(text.contains("Broad-crested spillway"), text);
        assertTrue(TestData.text(out.getPath()).startsWith("{\"title\""));
        out.delete();
    }
}
