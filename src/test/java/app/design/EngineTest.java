package app.design;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import app.TestData;
import app.WebApiAccess;
import app.hydrology.Surface;

/** End-to-end runs on the real lab data (the numbers students see in the app). */
class EngineTest {

    @Test
    void defaultDesignMeetsBothDesignStorms() throws Exception {
        DesignReport r = TestData.engine().run(ProjectInput.parse(""), null);
        PondDesign d = r.design;
        assertTrue(d.feasible && d.twoStage);
        assertTrue(d.routing.peakOutflow() <= d.allowableOutflow * 1.001);
        assertTrue(d.smallStormRouting.peakOutflow() <= d.smallStormAllowable * 1.001);
        assertTrue(Math.abs(d.routing.massBalanceErrorM3()) < 1e-6 * d.routing.inflow().volumeM3());
        assertTrue(d.routing.maxStorage() >= r.minimumStorageM3);
        for (ScenarioCheck s : r.scenarios) {
            if (s.rainFactor == 1.0 || s.rainFactor == 0.5) {
                assertTrue(s.meetsPreDevelopmentPeak(), "factor " + s.rainFactor);
            }
            assertTrue(!s.overtopped, "the bank must not overtop up to 1.5 x the design storm");
        }
    }

    @Test
    void developmentIncreasesRunoffAndPeak() throws Exception {
        DesignReport r = TestData.engine().run(ProjectInput.parse(""), null);
        assertTrue(r.postRunoffMm > r.preRunoffMm);
        assertTrue(r.postHydrograph.peak() > r.preHydrograph.peak());
        assertTrue(r.post.tcHours() < r.pre.tcHours());
        // Runoff volume equals depth x area (the unit hydrograph is volume-exact).
        assertEquals(r.postRunoffMm / 1000 * r.site.areaM2(), r.postHydrograph.volumeM3(),
                1e-6 * r.postHydrograph.volumeM3());
        double sum = 0;
        for (Surface s : r.pre.surfaces()) {
            sum += s.fraction();
        }
        assertEquals(1.0, sum, 1e-12);
    }

    @Test
    void siteAnalysisOfTheDefaultPreset() throws Exception {
        DesignReport r = TestData.engine().run(ProjectInput.parse(""), null);
        assertEquals(64, r.site.cellCount());
        assertEquals(64 * TestData.engine().grid().cellAreaM2(), r.site.areaM2(), 1e-6);
        assertEquals(r.site.minElevation(),
                TestData.engine().grid().elevation(r.site.outletRow(), r.site.outletCol()), 0.0);
    }

    @Test
    void singleOutletAndSoilGroupsBehaveAsExpected() throws Exception {
        DesignReport single = TestData.engine().run(ProjectInput.parse("outlet = single"), null);
        DesignReport two = TestData.engine().run(ProjectInput.parse(""), null);
        assertTrue(single.design.routing.maxStorage() < two.design.routing.maxStorage(),
                "controlling a second storm costs storage");
        DesignReport sandy = TestData.engine().run(ProjectInput.parse("soil = A\noutlet = single"), null);
        DesignReport clay = TestData.engine().run(ProjectInput.parse("soil = D\noutlet = single"), null);
        assertTrue(sandy.preRunoffMm < clay.preRunoffMm);
    }

    @Test
    void sameInputGivesIdenticalJson() throws Exception {
        String a = WebApiAccess.design("row = 62\ncol = 38\nsize = 10", "");
        String b = WebApiAccess.design("row = 62\ncol = 38\nsize = 10", "");
        assertEquals(a, b);
        assertTrue(a.startsWith("{\"title\""));
    }

    @Test
    void errorsComeBackAsJson() throws Exception {
        String e = WebApiAccess.design("row = 220\ncol = 300\nsize = 10", "");
        assertTrue(e.startsWith("{\"error\":"), e);
        assertTrue(e.contains("outside"), e);
    }

    @Test
    void allPresetsDesignSuccessfully() throws Exception {
        for (Preset p : Presets.ALL) {
            DesignReport r = TestData.engine().run(ProjectInput.parse("row = " + p.row + "\ncol = "
                    + p.col + "\nsize = " + p.size), null);
            assertTrue(r.design.feasible, p.id);
            assertEquals(0, r.site.classCount(7), p.id + " must not contain water");
        }
    }
}
