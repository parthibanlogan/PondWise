package app.design;

import java.util.ArrayList;
import java.util.List;

import app.hydrology.Hydrograph;
import app.pond.BroadCrestedWeir;
import app.pond.CompositeOutlet;
import app.pond.Outlet;
import app.pond.Pond;
import app.pond.PulsRouter;
import app.pond.RectangularOrifice;
import app.pond.RoutingResult;

/**
 * Sizes the smallest pond (floor width W, floor length = ratio x W) that meets the release rule.
 *
 * <p><b>Single-stage outlet.</b> One orifice at the floor is sized to release exactly the allowable
 * outflow when the water reaches the spillway crest. Discharge rises with stage, so keeping the
 * water below the crest also keeps the outflow below the allowable value. A bigger floor stores
 * more water at every stage, so the peak stage falls as W grows, and bisection finds the one
 * smallest W whose peak stage equals the crest height.
 *
 * <p><b>Two-stage outlet.</b> A single orifice that passes the design-storm limit when the pond is
 * full lets a smaller storm out faster than that storm's own pre-development peak. A second,
 * higher orifice fixes this: the low orifice is sized for the small storm's limit at the first
 * stage height h1, and the upper orifice (invert at h1) adds just enough to reach the design limit
 * at the crest. The pond must keep the small storm below h1 and the design storm below the crest;
 * W is the larger of the two widths, and h1 is chosen from a set of heights to make W smallest.
 */
public final class PondDesigner {

    public static final double WIDTH_TOLERANCE_M = 0.01;
    public static final double MIN_WIDTH_M = 0.5;
    public static final double MAX_WIDTH_M = 2000.0;
    /** Number of first-stage heights tried between the orifice height and the crest. */
    public static final int STAGE_STEPS = 12;

    private PondDesigner() { }

    /** Single-stage design (one orifice plus the spillway). */
    public static PondDesign design(Hydrograph inflow, double allowableOutflow, DesignCriteria c) {
        if (!(allowableOutflow > 0)) {
            throw new IllegalArgumentException("allowable outflow must be positive");
        }
        double unit = RectangularOrifice.unitDischarge(c.activeDepthM, c.orificeHeightM, c.orificeCd);
        RectangularOrifice orifice = new RectangularOrifice(0.0, allowableOutflow / unit,
                c.orificeHeightM, c.orificeCd);
        BroadCrestedWeir spillway = spillway(c);
        Outlet outlet = combine(orifice, null, spillway);
        List<PondDesign.Trial> trials = new ArrayList<PondDesign.Trial>();
        double w = minimumWidth(inflow, outlet, c, c.activeDepthM, trials);
        boolean feasible = !Double.isNaN(w);
        double width = feasible ? w : MAX_WIDTH_M;
        RoutingResult r = routeOrNull(inflow, pondFor(width, c), outlet, c);
        return new PondDesign(feasible, inflow.peak() > allowableOutflow, false, allowableOutflow,
                Double.NaN, pondFor(width, c), orifice, null, spillway, outlet, r, null, trials,
                new ArrayList<PondDesign.StageOption>(), c);
    }

    /**
     * Two-stage design.
     *
     * @param small           inflow of the frequent (small) storm
     * @param smallAllowable  its allowable outflow
     * @param inflow          inflow of the design storm
     * @param allowable       its allowable outflow
     */
    public static PondDesign designTwoStage(Hydrograph small, double smallAllowable,
                                            Hydrograph inflow, double allowable, DesignCriteria c) {
        if (!(smallAllowable > 0) || !(allowable > smallAllowable)) {
            throw new IllegalArgumentException("need 0 < small-storm limit < design-storm limit");
        }
        double d = c.orificeHeightM;
        double lowH = d;
        double highH = c.activeDepthM - d - 0.05;
        List<PondDesign.StageOption> options = new ArrayList<PondDesign.StageOption>();
        PondDesign.StageOption best = null;
        for (int i = 0; i <= STAGE_STEPS && highH > lowH; i++) {
            double h1 = lowH + (highH - lowH) * i / STAGE_STEPS;
            RectangularOrifice[] pair = orificesFor(h1, smallAllowable, allowable, c);
            if (pair == null) {
                options.add(new PondDesign.StageOption(h1, Double.NaN, Double.NaN, false));
                continue;
            }
            Outlet outlet = combine(pair[0], pair[1], spillway(c));
            double w1 = minimumWidth(small, outlet, c, h1, null);
            double w2 = minimumWidth(inflow, outlet, c, c.activeDepthM, null);
            boolean valid = !Double.isNaN(w1) && !Double.isNaN(w2);
            PondDesign.StageOption o = new PondDesign.StageOption(h1, w1, w2, valid);
            options.add(o);
            if (valid && (best == null || o.requiredWidthM() < best.requiredWidthM())) {
                best = o;
            }
        }
        if (best == null) {
            PondDesign single = design(inflow, allowable, c);
            return new PondDesign(false, true, true, allowable, smallAllowable, single.pond,
                    single.orifice, null, single.spillway, single.outlet, single.routing, null,
                    single.trials, options, c);
        }
        RectangularOrifice[] pair = orificesFor(best.firstStageM, smallAllowable, allowable, c);
        BroadCrestedWeir spillway = spillway(c);
        Outlet outlet = combine(pair[0], pair[1], spillway);
        List<PondDesign.Trial> trials = new ArrayList<PondDesign.Trial>();
        double limitStage = best.widthForSmallStormM >= best.widthForDesignStormM
                ? best.firstStageM : c.activeDepthM;
        Hydrograph governing = best.widthForSmallStormM >= best.widthForDesignStormM ? small : inflow;
        double w = minimumWidth(governing, outlet, c, limitStage, trials);
        Pond pond = pondFor(w, c);
        RoutingResult r = routeOrNull(inflow, pond, outlet, c);
        RoutingResult rs = routeOrNull(small, pond, outlet, c);
        return new PondDesign(true, true, true, allowable, smallAllowable, pond, pair[0], pair[1],
                spillway, outlet, r, rs, trials, options, c);
    }

    /** Low and upper orifices for a first-stage height h1, or null if h1 cannot work. */
    static RectangularOrifice[] orificesFor(double h1, double smallAllowable, double allowable,
                                            DesignCriteria c) {
        double d = c.orificeHeightM;
        double b1 = smallAllowable / RectangularOrifice.unitDischarge(h1, d, c.orificeCd);
        double lowAtCrest = b1 * RectangularOrifice.unitDischarge(c.activeDepthM, d, c.orificeCd);
        double rest = allowable - lowAtCrest;
        if (rest <= 0) {
            return null;
        }
        double b2 = rest / RectangularOrifice.unitDischarge(c.activeDepthM - h1, d, c.orificeCd);
        return new RectangularOrifice[] {
            new RectangularOrifice(0.0, b1, d, c.orificeCd),
            new RectangularOrifice(h1, b2, d, c.orificeCd)};
    }

    static BroadCrestedWeir spillway(DesignCriteria c) {
        return new BroadCrestedWeir(c.activeDepthM, c.spillwayLengthM, c.spillwayC);
    }

    static Outlet combine(Outlet low, Outlet upper, Outlet spill) {
        List<Outlet> parts = new ArrayList<Outlet>();
        parts.add(low);
        if (upper != null) {
            parts.add(upper);
        }
        parts.add(spill);
        return new CompositeOutlet(parts);
    }

    static Pond pondFor(double floorWidthM, DesignCriteria c) {
        return new Pond(c.lengthToWidth * floorWidthM, floorWidthM, c.sideSlope);
    }

    static double tableTop(DesignCriteria c) {
        return c.activeDepthM + c.freeboardM + 3.0;
    }

    /**
     * Smallest floor width (m) for which the routed peak stage stays at or below stageLimit, by
     * doubling then bisection; NaN if even {@link #MAX_WIDTH_M} is not enough.
     */
    static double minimumWidth(Hydrograph inflow, Outlet outlet, DesignCriteria c,
                               double stageLimit, List<PondDesign.Trial> log) {
        double lo = MIN_WIDTH_M;
        if (passes(inflow, outlet, c, lo, stageLimit, log)) {
            return lo;
        }
        double hi = 4.0;
        while (!passes(inflow, outlet, c, hi, stageLimit, log)) {
            lo = hi;
            hi *= 2.0;
            if (hi > MAX_WIDTH_M) {
                return Double.NaN;
            }
        }
        while (hi - lo > WIDTH_TOLERANCE_M) {
            double mid = 0.5 * (lo + hi);
            if (passes(inflow, outlet, c, mid, stageLimit, log)) {
                hi = mid;
            } else {
                lo = mid;
            }
        }
        return hi;
    }

    private static boolean passes(Hydrograph inflow, Outlet outlet, DesignCriteria c, double width,
                                  double stageLimit, List<PondDesign.Trial> log) {
        Pond pond = pondFor(width, c);
        RoutingResult r;
        try {
            r = PulsRouter.route(inflow, pond, outlet, tableTop(c));
        } catch (IllegalStateException overtopped) {
            if (log != null) {
                log.add(new PondDesign.Trial(width, pond.floorLengthM(), Double.NaN, Double.NaN, false));
            }
            return false;
        }
        boolean ok = r.maxStage() <= stageLimit + 1e-9;
        if (log != null) {
            log.add(new PondDesign.Trial(width, pond.floorLengthM(), r.maxStage(), r.peakOutflow(), ok));
        }
        return ok;
    }

    private static RoutingResult routeOrNull(Hydrograph inflow, Pond pond, Outlet outlet,
                                             DesignCriteria c) {
        try {
            return PulsRouter.route(inflow, pond, outlet, tableTop(c) + 20.0);
        } catch (IllegalStateException e) {
            return null;
        }
    }
}
