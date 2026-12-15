package app;

import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;

import app.data.Era5PrecipGrid;
import app.data.InvalidInputException;
import app.data.RainfallSeries;
import app.data.TerrainJsonReader;
import app.design.DesignReport;
import app.design.PondDesign;
import app.design.PondWiseEngine;
import app.design.ProjectInput;
import app.design.ReportJson;
import app.design.ScenarioCheck;
import app.util.Fmt;

/**
 * Command-line version of PondWise, for testing without a browser:
 * <pre>
 *   java -cp target/classes app.ConsoleApp [settings.txt] [rain.csv] [--json out.json]
 * </pre>
 * The data files are read from web/data/ (run from the project folder).
 */
public final class ConsoleApp {

    private ConsoleApp() { }

    public static void main(String[] args) throws IOException {
        String settingsFile = null;
        String rainFile = null;
        String jsonFile = null;
        for (int i = 0; i < args.length; i++) {
            if (args[i].equals("--json") && i + 1 < args.length) {
                jsonFile = args[++i];
            } else if (settingsFile == null) {
                settingsFile = args[i];
            } else {
                rainFile = args[i];
            }
        }
        try {
            PondWiseEngine engine = new PondWiseEngine(
                    TerrainJsonReader.read(readText("web/data/vellore_hills_grid.json")),
                    Era5PrecipGrid.parse(readText("web/data/era5_precip_grid.json")));
            ProjectInput in = ProjectInput.parse(settingsFile == null ? "" : readText(settingsFile));
            RainfallSeries custom = rainFile == null ? null : RainfallSeries.parseCsv(readText(rainFile));
            DesignReport r = engine.run(in, custom);
            print(r);
            if (jsonFile != null) {
                Writer w = new OutputStreamWriter(new FileOutputStream(jsonFile), "UTF-8");
                try {
                    w.write(ReportJson.write(r));
                } finally {
                    w.close();
                }
                System.out.println("JSON written to " + jsonFile);
            }
        } catch (InvalidInputException e) {
            System.out.println("Input error: " + e.getMessage());
            System.exit(2);
        }
    }

    static void print(DesignReport r) {
        PondDesign d = r.design;
        System.out.println("PondWise: " + r.input.title);
        System.out.println("Site  row " + r.site.window().row() + ", col " + r.site.window().col()
                + ", " + r.site.window().size() + " x " + r.site.window().size() + " cells, "
                + Fmt.fixed(r.site.areaHa(), 2) + " ha, centre " + Fmt.fixed(r.site.centreLat(), 4)
                + " N " + Fmt.fixed(r.site.centreLon(), 4) + " E, soil group " + r.input.soil);
        System.out.println("Storm " + r.stormSource + ": " + Fmt.fixed(r.storm.totalMm(), 1)
                + " mm in " + r.storm.size() + " h, wettest hour " + Fmt.fixed(r.storm.maxMm(), 2)
                + " mm; model step " + r.stepMinutes + " min");
        line("Pre-development ", r.pre.weightedCurveNumber(), r.pre.tcHours(), r.preRunoffMm,
                r.preHydrograph.peak());
        line("Post-development", r.post.weightedCurveNumber(), r.post.tcHours(), r.postRunoffMm,
                r.postHydrograph.peak());
        System.out.println("Allowable outflow " + Fmt.fixed(d.allowableOutflow, 3) + " m3/s");
        if (!d.feasible) {
            System.out.println("NO FEASIBLE POND within the search limits.");
            return;
        }
        System.out.println("Pond floor " + Fmt.fixed(d.pond.floorLengthM(), 1) + " m x "
                + Fmt.fixed(d.pond.floorWidthM(), 1) + " m, side slope 1:"
                + Fmt.fixed(d.pond.sideSlope(), 1) + ", footprint " + Fmt.fixed(d.footprintM2(), 0)
                + " m2 (" + Fmt.fixed(100 * d.footprintM2() / r.site.areaM2(), 1) + "% of site)");
        System.out.println("Outlet " + d.outlet.describe());
        System.out.println("Routed peak " + Fmt.fixed(d.routing.peakOutflow(), 3) + " m3/s, max stage "
                + Fmt.fixed(d.routing.maxStage(), 3) + " m, required storage "
                + Fmt.fixed(d.routing.maxStorage(), 0) + " m3, mass balance error "
                + Fmt.fixed(d.routing.massBalanceErrorM3(), 6) + " m3");
        System.out.println("Lower bound (ideal outlet) " + Fmt.fixed(r.minimumStorageM3, 0)
                + " m3; routed / bound = " + Fmt.fixed(d.routing.maxStorage() / r.minimumStorageM3, 2));
        if (d.smallStormRouting != null) {
            System.out.println("Small storm (" + Fmt.fixed(r.input.smallStormFactor, 2) + " x): peak out "
                    + Fmt.fixed(d.smallStormRouting.peakOutflow(), 3) + " m3/s, limit "
                    + Fmt.fixed(d.smallStormAllowable, 3) + ", max stage "
                    + Fmt.fixed(d.smallStormRouting.maxStage(), 3) + " m");
        }
        System.out.println("TR-55 shortcut storage " + Fmt.fixed(r.tr55StorageM3(), 0) + " m3 ("
                + Fmt.fixed(r.tr55StorageM3() / d.routing.maxStorage(), 2) + " x routed)");
        System.out.println("Factor  Rain(mm)  Pre    Post   Routed  Stage(m)  Meets");
        for (ScenarioCheck s : r.scenarios) {
            System.out.println("  " + Fmt.fixed(s.rainFactor, 2) + "   " + Fmt.fixed(s.rainTotalMm, 1)
                    + "   " + Fmt.fixed(s.prePeak, 3) + "  " + Fmt.fixed(s.postPeak, 3) + "  "
                    + Fmt.fixed(s.routedPeak, 3) + "   " + Fmt.fixed(s.maxStageM, 3) + "    "
                    + (s.meetsPreDevelopmentPeak() ? "yes" : (s.overtopped ? "OVERTOPS" : "no")));
        }
        for (String n : r.notes) {
            System.out.println("Note: " + n);
        }
    }

    private static void line(String name, double cn, double tcH, double runoffMm, double peak) {
        System.out.println(name + "  CN " + Fmt.fixed(cn, 1) + ", Tc " + Fmt.fixed(tcH * 60, 1)
                + " min, runoff " + Fmt.fixed(runoffMm, 1) + " mm, peak " + Fmt.fixed(peak, 3)
                + " m3/s");
    }

    static String readText(String path) throws IOException {
        InputStream in = new FileInputStream(path);
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
            return out.toString("UTF-8");
        } finally {
            in.close();
        }
    }
}
