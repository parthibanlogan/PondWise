package app.design;

import java.util.ArrayList;
import java.util.List;

import app.data.Era5PrecipGrid;
import app.data.InvalidInputException;
import app.data.RainfallSeries;
import app.data.TerrainGrid;
import app.hydrology.CatchmentCondition;
import app.hydrology.Hydrograph;
import app.hydrology.Kirpich;
import app.hydrology.RunoffModel;
import app.pond.PulsRouter;
import app.pond.RoutingResult;
import app.site.SiteAnalyzer;
import app.site.SiteSummary;
import app.util.Fmt;
import app.util.JsonOut;

/**
 * The whole calculation in one place. The web page, the Android app, the console program and the
 * tests all call this class, so they always give the same answer for the same input.
 *
 * <pre>
 *   site window -> land cover, area, flow length, slope            (SiteAnalyzer)
 *   ERA5 rainfall at the site -> rain per model step              (Era5PrecipGrid, RainfallSeries)
 *   pre / post surfaces -> SCS-CN excess -> SCS unit hydrograph    (Conditions, RunoffModel)
 *   allowable outflow = ratio x pre-development peak
 *   smallest pond + orifice that meet it, routed by modified Puls  (PondDesigner, PulsRouter)
 *   checks: mass balance, TR-55 shortcut, wetter and drier storms  (ScenarioCheck)
 * </pre>
 */
public final class PondWiseEngine {

    /** Cyclone Fengal: 96 hours ending 2024-11-29 07:00 UTC (12:30 IST) to 2024-12-03 06:00 UTC. */
    public static final int FENGAL_YEAR = 2024;
    public static final int FENGAL_HOURS = 96;
    public static final double[] CHECK_FACTORS = {0.5, 0.75, 1.0, 1.25, 1.5};
    /** Hours simulated after the last rainfall so that the pond can empty. */
    public static final double TAIL_HOURS = 48.0;
    private static final int[] STEP_CHOICES = {5, 4, 3, 2, 1};

    private final TerrainGrid grid;
    private final Era5PrecipGrid era5;

    public PondWiseEngine(TerrainGrid grid, Era5PrecipGrid era5) {
        this.grid = grid;
        this.era5 = era5;
    }

    public TerrainGrid grid() { return grid; }

    /** The ERA5 Fengal storm interpolated to the site centre. */
    public RainfallSeries fengalAt(double lat, double lon) throws InvalidInputException {
        int start = era5.indexOfUtc(FENGAL_YEAR, 11, 29, 7);
        if (start < 0) {
            throw new InvalidInputException("the ERA5 file does not contain the Fengal storm");
        }
        return era5.seriesAt(lat, lon, start, FENGAL_HOURS);
    }

    /** Model step (min): the largest of 5, 4, 3, 2, 1 min not above 0.133 Tc (NEH 630 Ch. 16). */
    static int chooseStepMinutes(double tcHours) {
        double limit = 0.133 * tcHours * 60.0;
        for (int m : STEP_CHOICES) {
            if (m <= limit) {
                return m;
            }
        }
        return 1;
    }

    /**
     * @param customStorm hourly rainfall uploaded by the user, or null to use ERA5 Fengal at the site
     */
    public DesignReport run(ProjectInput in, RainfallSeries customStorm) throws InvalidInputException {
        List<String> notes = new ArrayList<String>();
        SiteSummary site = SiteAnalyzer.analyse(grid, in.window);
        CatchmentCondition pre = Conditions.preDevelopment(site, in.soil, in.tcPreOverrideHours);
        CatchmentCondition post = Conditions.postDevelopment(site, in.layout, in.soil,
                in.tcPostOverrideHours);

        RainfallSeries base = customStorm != null ? customStorm
                : fengalAt(site.centreLat(), site.centreLon());
        RainfallSeries storm = base.scaled(in.rainFactor);
        String source = customStorm != null ? "Uploaded hourly rainfall"
                : "ERA5 hourly rainfall, Cyclone Fengal, interpolated to the site centre";
        if (storm.totalMm() <= 0) {
            throw new InvalidInputException("the storm has no rain");
        }

        int stepMinutes = chooseStepMinutes(Math.min(pre.tcHours(), post.tcHours()));
        int sub = 60 / stepMinutes;
        double stepHours = stepMinutes / 60.0;
        double[] rain = storm.disaggregate(sub);
        RunoffModel preModel = new RunoffModel(pre, stepHours);
        RunoffModel postModel = new RunoffModel(post, stepHours);
        int length = rain.length + Math.max(preModel.unitHydrograph().length(),
                postModel.unitHydrograph().length()) + (int) Math.round(TAIL_HOURS / stepHours);
        Hydrograph preQ = preModel.hydrograph(rain, length);
        Hydrograph postQ = postModel.hydrograph(rain, length);

        double allowable = in.criteria.allowableRatio * preQ.peak();
        if (!(allowable > 0)) {
            throw new InvalidInputException("the storm produces no pre-development runoff, so no"
                    + " allowable outflow can be set; use a larger storm or factor");
        }
        PondDesign design;
        Hydrograph postSmall = null;
        if (in.twoStage) {
            double[] smallRain = storm.scaled(in.smallStormFactor).disaggregate(sub);
            Hydrograph preSmall = preModel.hydrograph(smallRain, length);
            postSmall = postModel.hydrograph(smallRain, length);
            double smallAllowable = in.criteria.allowableRatio * preSmall.peak();
            if (!(smallAllowable > 0)) {
                throw new InvalidInputException("the small storm produces no pre-development runoff;"
                        + " raise the small-storm factor or use the single outlet");
            }
            design = PondDesigner.designTwoStage(postSmall, smallAllowable, postQ, allowable,
                    in.criteria);
        } else {
            design = PondDesigner.design(postQ, allowable, in.criteria);
        }

        List<ScenarioCheck> checks = new ArrayList<ScenarioCheck>();
        if (design.feasible) {
            for (double f : CHECK_FACTORS) {
                checks.add(check(storm, f, sub, stepHours, length, preModel, postModel, design));
            }
        }
        addNotes(notes, site, pre, post, stepMinutes, design, in);
        return new DesignReport(in, site, pre, post, storm, source, stepMinutes, rain, preModel,
                postModel, preQ, postQ, preModel.runoffDepthMm(rain), postModel.runoffDepthMm(rain),
                design, checks, notes, StorageBound.minimumStorageM3(postQ, allowable));
    }

    /** Active depths compared in the land-take versus depth chart (m). */
    public static final double[] CHART_DEPTHS = {0.75, 1.0, 1.25, 1.5, 2.0, 2.5, 3.0};

    /**
     * Land take against pond depth: the same storm, site and rule, redesigned for each depth in
     * {@link #CHART_DEPTHS}. Deeper ponds need less land but a deeper excavation.
     */
    public String depthChartJson(ProjectInput in, RainfallSeries customStorm)
            throws InvalidInputException {
        DesignReport base = run(in, customStorm);
        JsonOut j = new JsonOut().beginObject();
        j.key("allowableOutflow").num(base.design.allowableOutflow, 3);
        j.key("rows").beginArray();
        for (double depth : CHART_DEPTHS) {
            if (depth <= in.criteria.orificeHeightM) {
                continue;
            }
            PondDesign d = run(in.withCriteria(in.criteria.withActiveDepth(depth)), customStorm).design;
            j.beginObject().key("activeDepthM").num(depth, 2).key("feasible").bool(d.feasible);
            j.key("footprintM2").num(d.footprintM2(), 0);
            j.key("footprintSharePct").num(100 * d.footprintM2() / base.site.areaM2(), 2);
            j.key("requiredStorageM3").num(d.routing == null ? Double.NaN : d.routing.maxStorage(), 0);
            j.key("orificeWidthM").num(d.orifice.widthM(), 3);
            j.key("floorWidthM").num(d.pond.floorWidthM(), 2).endObject();
        }
        j.endArray();
        return j.endObject().toString();
    }

    private static ScenarioCheck check(RainfallSeries storm, double f, int sub, double stepHours,
                                       int length, RunoffModel preModel, RunoffModel postModel,
                                       PondDesign d) throws InvalidInputException {
        RainfallSeries s = storm.scaled(f);
        double[] rain = s.disaggregate(sub);
        Hydrograph pre = preModel.hydrograph(rain, length);
        Hydrograph post = postModel.hydrograph(rain, length);
        double bank = d.bankDepthM();
        try {
            RoutingResult r = PulsRouter.route(post, d.pond, d.outlet, bank + 3.0);
            double[] h = r.stage();
            double spill = 0.0;
            for (double v : h) {
                spill = Math.max(spill, d.spillway.discharge(v));
            }
            return new ScenarioCheck(f, s.totalMm(), pre.peak(), post.peak(), r.peakOutflow(),
                    r.maxStage(), spill, r.maxStage() > bank);
        } catch (IllegalStateException e) {
            return new ScenarioCheck(f, s.totalMm(), pre.peak(), post.peak(), Double.NaN,
                    Double.NaN, Double.NaN, true);
        }
    }

    private static void addNotes(List<String> notes, SiteSummary site, CatchmentCondition pre,
                                 CatchmentCondition post, int stepMinutes, PondDesign d,
                                 ProjectInput in) {
        double water = site.classFraction(7);
        double built = site.classFraction(4);
        if (water > 0) {
            notes.add("The site contains permanent water (" + Fmt.fixed(100 * water, 1)
                    + "% of cells). A pond should not be placed in an existing water body.");
        }
        if (built > 0.10) {
            notes.add("The site is already " + Fmt.fixed(100 * built, 0) + "% built-up, so the"
                    + " pre-development peak already includes some development.");
        }
        if (site.rawSlope() < Kirpich.MIN_SLOPE) {
            notes.add("Measured slope " + Fmt.fixed(100 * site.rawSlope(), 2) + "% is below 0.5%;"
                    + " the Kirpich time uses the 0.5% minimum.");
        }
        if (stepMinutes > 0.133 * 60 * Math.min(pre.tcHours(), post.tcHours())) {
            notes.add("The 1-minute model step is longer than 0.133 Tc; peaks may be slightly"
                    + " smoothed.");
        }
        if (!d.feasible) {
            notes.add("No pond up to " + Fmt.fixed(PondDesigner.MAX_WIDTH_M, 0) + " m floor width"
                    + " meets the rule. Increase the active depth or the allowable ratio.");
            return;
        }
        if (!d.pondNeeded) {
            notes.add("The post-development peak is already below the allowable outflow for this"
                    + " storm; the smallest pond tried is reported.");
        }
        double share = d.footprintM2() / site.areaM2();
        if (share > 0.25) {
            notes.add("The pond would take " + Fmt.fixed(100 * share, 0) + "% of the site. Consider"
                    + " a deeper pond, a lower roof and paving share, or on-plot storage.");
        }
        if (d.twoStage && d.smallStormRouting != null) {
            notes.add("Two-stage outlet: the low orifice holds the " + Fmt.fixed(in.smallStormFactor, 2)
                    + " x storm below " + Fmt.fixed(d.upperOrifice.invertM(), 2) + " m; the upper"
                    + " orifice starts there.");
        }
        if (d.orifice.widthM() < 0.10) {
            notes.add("The orifice is only " + Fmt.fixed(1000 * d.orifice.widthM(), 0) + " mm wide;"
                    + " fit a trash screen and plan regular cleaning.");
        }
        if (in.rainFactor != 1.0) {
            notes.add("The storm has been scaled by " + Fmt.fixed(in.rainFactor, 2) + ".");
        }
    }
}
