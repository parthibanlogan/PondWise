package app.design;

import app.hydrology.CatchmentCondition;
import app.hydrology.CurveNumberTable;
import app.hydrology.Hydrograph;
import app.hydrology.Kirpich;
import app.hydrology.RunoffModel;
import app.hydrology.Surface;
import app.pond.RoutingResult;
import app.site.SiteSummary;
import app.util.JsonOut;

/** Writes a {@link DesignReport} as JSON for the web page and the Android app. */
public final class ReportJson {

    /** Chart series are thinned to at most this many points (peaks are kept, see below). */
    public static final int MAX_CHART_POINTS = 1500;

    private ReportJson() { }

    public static String write(DesignReport r) {
        JsonOut j = new JsonOut().beginObject();
        j.key("title").str(r.input.title);
        j.key("software").str("PondWise 1.0.0");
        writeSite(j, r.site, r);
        writeStorm(j, r);
        writeCondition(j, "pre", r.pre, r.preModel, r.preHydrograph, r.preRunoffMm);
        writeCondition(j, "post", r.post, r.postModel, r.postHydrograph, r.postRunoffMm);
        writeDesign(j, r);
        writeSeries(j, r);
        j.key("notes").beginArray();
        for (String n : r.notes) {
            j.str(n);
        }
        j.endArray();
        return j.endObject().toString();
    }

    private static void writeSite(JsonOut j, SiteSummary s, DesignReport r) {
        j.key("site").beginObject();
        j.key("row").integer(s.window().row()).key("col").integer(s.window().col());
        j.key("size").integer(s.window().size()).key("cells").integer(s.cellCount());
        j.key("areaHa").num(s.areaHa(), 2);
        j.key("centreLat").num(s.centreLat(), 4).key("centreLon").num(s.centreLon(), 4);
        j.key("minElevation").num(s.minElevation(), 1).key("maxElevation").num(s.maxElevation(), 1);
        j.key("meanElevation").num(s.meanElevation(), 1).key("reliefM").num(s.reliefM(), 1);
        j.key("outletRow").integer(s.outletRow()).key("outletCol").integer(s.outletCol());
        j.key("farRow").integer(s.farRow()).key("farCol").integer(s.farCol());
        j.key("flowLengthM").num(s.flowLengthM(), 1);
        j.key("slopeMeasured").num(s.rawSlope(), 4);
        j.key("slopeUsed").num(Math.max(s.rawSlope(), Kirpich.MIN_SLOPE), 4);
        j.key("soil").str(r.input.soil.name());
        j.key("landCover").beginArray();
        for (int i = 0; i < CurveNumberTable.WORLD_COVER_CLASSES.length; i++) {
            if (s.classCount(i) == 0) {
                continue;
            }
            int code = CurveNumberTable.WORLD_COVER_CLASSES[i];
            j.beginObject();
            j.key("code").integer(code).key("name").str(CurveNumberTable.WORLD_COVER_NAMES[i]);
            j.key("cells").integer(s.classCount(i)).key("share").num(s.classFraction(i), 4);
            j.key("cn").integer(CurveNumberTable.worldCover(code, r.input.soil));
            j.key("tr55").str(CurveNumberTable.WORLD_COVER_TR55[i]);
            j.key("kirpich").num(Conditions.kirpichFactor(code), 2);
            j.endObject();
        }
        j.endArray();
        j.endObject();
    }

    private static void writeStorm(JsonOut j, DesignReport r) {
        j.key("storm").beginObject();
        j.key("source").str(r.stormSource);
        j.key("factor").num(r.input.rainFactor, 2);
        j.key("hours").integer(r.storm.size());
        j.key("totalMm").num(r.storm.totalMm(), 1).key("maxHourMm").num(r.storm.maxMm(), 2);
        j.key("firstLabel").str(r.storm.label(0)).key("lastLabel").str(r.storm.label(r.storm.size() - 1));
        j.key("stepMinutes").integer(r.stepMinutes);
        j.key("hourlyMm").nums(r.storm.depths(), 3);
        String[] labels = new String[r.storm.size()];
        for (int i = 0; i < labels.length; i++) {
            labels[i] = r.storm.label(i);
        }
        j.key("labels").strs(labels);
        j.endObject();
    }

    private static void writeCondition(JsonOut j, String key, CatchmentCondition c, RunoffModel m,
                                       Hydrograph q, double runoffMm) {
        j.key(key).beginObject();
        j.key("name").str(c.name());
        j.key("weightedCn").num(c.weightedCurveNumber(), 1);
        j.key("imperviousPct").num(100 * c.imperviousFraction(), 1);
        j.key("kirpichFactor").num(c.kirpichFactor(), 2);
        j.key("tcMinutes").num(c.tcHours() * 60.0, 1).key("tcOverridden").bool(c.tcOverridden());
        j.key("peak").num(q.peak(), 3).key("timeOfPeakH").num(q.timeOfPeakHours(), 2);
        j.key("runoffMm").num(runoffMm, 1).key("volumeM3").num(q.volumeM3(), 0);
        j.key("uhPeakTimeH").num(m.unitHydrograph().peakTimeHours(), 3);
        j.key("uhPeakRate").num(m.unitHydrograph().peakRate(), 4);
        j.key("uhVolumeCorrection").num(m.unitHydrograph().volumeCorrection(), 4);
        j.key("surfaces").beginArray();
        for (Surface s : c.surfaces()) {
            j.beginObject().key("label").str(s.label()).key("share").num(s.fraction(), 4);
            j.key("cn").num(s.curveNumber(), 0).key("kirpich").num(s.kirpichFactor(), 2);
            j.key("impervious").num(s.imperviousShare(), 2).endObject();
        }
        j.endArray();
        j.endObject();
    }

    private static void writeDesign(JsonOut j, DesignReport r) {
        PondDesign d = r.design;
        DesignCriteria c = d.criteria;
        j.key("design").beginObject();
        j.key("feasible").bool(d.feasible).key("pondNeeded").bool(d.pondNeeded);
        j.key("outletType").str(d.twoStage ? "twoStage" : "single");
        j.key("smallStormFactor").num(r.input.smallStormFactor, 2);
        j.key("smallStormAllowable").num(d.smallStormAllowable, 3);
        j.key("allowableRatio").num(c.allowableRatio, 2);
        j.key("allowableOutflow").num(d.allowableOutflow, 3);
        j.key("orifice").beginObject().key("widthM").num(d.orifice.widthM(), 3);
        j.key("heightM").num(d.orifice.heightM(), 3).key("cd").num(d.orifice.cd(), 2);
        j.key("invertM").num(d.orifice.invertM(), 2).key("text").str(d.orifice.describe()).endObject();
        if (d.upperOrifice != null) {
            j.key("upperOrifice").beginObject().key("widthM").num(d.upperOrifice.widthM(), 3);
            j.key("heightM").num(d.upperOrifice.heightM(), 3).key("cd").num(d.upperOrifice.cd(), 2);
            j.key("invertM").num(d.upperOrifice.invertM(), 3);
            j.key("text").str(d.upperOrifice.describe()).endObject();
        }
        j.key("spillway").beginObject().key("crestM").num(d.spillway.crestM(), 2);
        j.key("lengthM").num(d.spillway.lengthM(), 1).key("c").num(c.spillwayC, 2);
        j.key("text").str(d.spillway.describe()).endObject();
        j.key("pond").beginObject();
        j.key("floorLengthM").num(d.pond.floorLengthM(), 2).key("floorWidthM").num(d.pond.floorWidthM(), 2);
        j.key("sideSlope").num(d.pond.sideSlope(), 1).key("activeDepthM").num(c.activeDepthM, 2);
        j.key("freeboardM").num(c.freeboardM, 2).key("bankDepthM").num(d.bankDepthM(), 2);
        j.key("topLengthM").num(d.pond.lengthAt(d.bankDepthM()), 2);
        j.key("topWidthM").num(d.pond.widthAt(d.bankDepthM()), 2);
        j.key("footprintM2").num(d.footprintM2(), 0);
        j.key("footprintSharePct").num(100 * d.footprintM2() / r.site.areaM2(), 2);
        j.key("capacityM3").num(d.capacityM3(), 0);
        j.endObject();
        RoutingResult rr = d.routing;
        if (rr != null) {
            double inVol = rr.inflow().volumeM3();
            j.key("routed").beginObject();
            j.key("peakOutflow").num(rr.peakOutflow(), 3).key("maxStageM").num(rr.maxStage(), 3);
            j.key("requiredStorageM3").num(rr.maxStorage(), 0);
            j.key("finalStorageM3").num(rr.finalStorage(), 1);
            j.key("inflowVolumeM3").num(inVol, 0).key("outflowVolumeM3").num(rr.outflow().volumeM3(), 0);
            j.key("massBalanceErrorM3").num(rr.massBalanceErrorM3(), 6);
            j.key("massBalancePpb").num(Math.abs(rr.massBalanceErrorM3()) / inVol * 1e9, 3);
            j.key("tableMismatchPct").num(100 * rr.maxTableMismatch(), 4);
            j.key("drainHours").num(d.drainTimeHours(), 1);
            j.key("peakReductionPct").num(100 * (1 - rr.peakOutflow() / r.postHydrograph.peak()), 1);
            j.key("timeOfPeakOutflowH").num(rr.outflow().timeOfPeakHours(), 2);
            j.key("minimumStorageM3").num(r.minimumStorageM3, 0);
            j.key("storageOverMinimum").num(rr.maxStorage() / r.minimumStorageM3, 3);
            j.endObject();
            if (d.smallStormRouting != null) {
                RoutingResult s = d.smallStormRouting;
                j.key("smallStorm").beginObject();
                j.key("inflowPeak").num(s.inflow().peak(), 3).key("peakOutflow").num(s.peakOutflow(), 3);
                j.key("maxStageM").num(s.maxStage(), 3).key("allowable").num(d.smallStormAllowable, 3);
                j.endObject();
            }
            double qoqi = rr.peakOutflow() / r.postHydrograph.peak();
            j.key("tr55").beginObject();
            j.key("qoOverQi").num(qoqi, 3).key("vsOverVr").num(Tr55Shortcut.storageRatio(qoqi), 3);
            j.key("storageM3").num(r.tr55StorageM3(), 0);
            j.key("ratioToRouted").num(r.tr55StorageM3() / rr.maxStorage(), 3);
            j.endObject();
        }
        j.key("trials").beginArray();
        for (PondDesign.Trial t : d.trials) {
            j.beginObject().key("floorWidthM").num(t.floorWidthM, 3).key("floorLengthM").num(t.floorLengthM, 3);
            j.key("maxStageM").num(t.maxStageM, 4).key("peakOutflow").num(t.peakOutflow, 4);
            j.key("ok").bool(t.ok).endObject();
        }
        j.endArray();
        j.key("stageOptions").beginArray();
        for (PondDesign.StageOption o : d.stageOptions) {
            j.beginObject().key("firstStageM").num(o.firstStageM, 3).key("valid").bool(o.valid);
            j.key("widthSmallM").num(o.widthForSmallStormM, 2);
            j.key("widthDesignM").num(o.widthForDesignStormM, 2).endObject();
        }
        j.endArray();
        j.key("scenarios").beginArray();
        for (ScenarioCheck s : r.scenarios) {
            j.beginObject().key("factor").num(s.rainFactor, 2).key("rainMm").num(s.rainTotalMm, 1);
            j.key("prePeak").num(s.prePeak, 3).key("postPeak").num(s.postPeak, 3);
            j.key("routedPeak").num(s.routedPeak, 3).key("maxStageM").num(s.maxStageM, 3);
            j.key("spillwayPeak").num(s.spillwayPeak, 3).key("overtopped").bool(s.overtopped);
            j.key("meetsPre").bool(s.meetsPreDevelopmentPeak()).endObject();
        }
        j.endArray();
        // Stage-storage-discharge table, every 0.1 m up to the top of the bank.
        j.key("ssd").beginArray();
        int rows = (int) Math.round(d.bankDepthM() / 0.1);
        for (int i = 0; i <= rows; i++) {
            double h = Math.min(i * 0.1, d.bankDepthM());
            double qo = d.orifice.discharge(h);
            double qu = d.upperOrifice == null ? 0.0 : d.upperOrifice.discharge(h);
            double qs = d.spillway.discharge(h);
            j.beginObject().key("h").num(h, 2).key("area").num(d.pond.surfaceArea(h), 0);
            j.key("storage").num(d.pond.storage(h), 0).key("orifice").num(qo, 4);
            j.key("upper").num(qu, 4);
            j.key("spillway").num(qs, 4).key("total").num(qo + qu + qs, 4).endObject();
        }
        j.endArray();
        j.endObject();
    }

    /**
     * Chart series. Long runs are thinned by keeping the largest value of each block of k steps,
     * so the plotted peaks equal the computed peaks; the exact values are in the design object.
     */
    private static void writeSeries(JsonOut j, DesignReport r) {
        Hydrograph pre = r.preHydrograph;
        Hydrograph post = r.postHydrograph;
        RoutingResult rr = r.design.routing;
        double[] out = rr != null ? rr.outflow().values() : new double[post.size()];
        double[] stage = rr != null ? rr.stage() : new double[post.size()];
        double floor = 0.001 * post.peak();
        int end = 0;
        for (int i = 0; i < post.size(); i++) {
            if (pre.at(i) > floor || post.at(i) > floor || out[i] > floor) {
                end = i;
            }
        }
        end = Math.min(post.size() - 1, end + (int) Math.round(2.0 / post.stepHours()));
        int k = Math.max(1, (int) Math.ceil((end + 1) / (double) MAX_CHART_POINTS));
        int n = end / k + 1;
        double[] t = new double[n];
        double[] a = new double[n];
        double[] b = new double[n];
        double[] c = new double[n];
        double[] h = new double[n];
        for (int p = 0; p < n; p++) {
            int from = p * k;
            int to = Math.min(end, from + k - 1);
            t[p] = from * post.stepHours();
            for (int i = from; i <= to; i++) {
                a[p] = Math.max(a[p], pre.at(i));
                b[p] = Math.max(b[p], post.at(i));
                c[p] = Math.max(c[p], out[i]);
                h[p] = Math.max(h[p], stage[i]);
            }
        }
        j.key("series").beginObject();
        j.key("blockSteps").integer(k).key("modelStepHours").num(post.stepHours(), 5);
        j.key("tHours").nums(t, 3).key("pre").nums(a, 4).key("post").nums(b, 4);
        j.key("outflow").nums(c, 4).key("stage").nums(h, 4);
        j.endObject();
    }
}
