package app.design;

import java.util.Collections;
import java.util.List;

import app.pond.BroadCrestedWeir;
import app.pond.Outlet;
import app.pond.Pond;
import app.pond.RectangularOrifice;
import app.pond.RoutingResult;

/** The sized pond, its outlet and the routing of the design storm through it. */
public final class PondDesign {

    /** One trial of the floor-width search. */
    public static final class Trial {
        public final double floorWidthM;
        public final double floorLengthM;
        public final double maxStageM;
        public final double peakOutflow;
        public final boolean ok;

        Trial(double floorWidthM, double floorLengthM, double maxStageM, double peakOutflow,
              boolean ok) {
            this.floorWidthM = floorWidthM;
            this.floorLengthM = floorLengthM;
            this.maxStageM = maxStageM;
            this.peakOutflow = peakOutflow;
            this.ok = ok;
        }
    }

    /** One candidate first-stage height of a two-stage outlet and the floor widths it needs. */
    public static final class StageOption {
        public final double firstStageM;
        public final double widthForSmallStormM;
        public final double widthForDesignStormM;
        public final boolean valid;

        StageOption(double firstStageM, double widthForSmallStormM, double widthForDesignStormM,
                    boolean valid) {
            this.firstStageM = firstStageM;
            this.widthForSmallStormM = widthForSmallStormM;
            this.widthForDesignStormM = widthForDesignStormM;
            this.valid = valid;
        }

        public double requiredWidthM() {
            return Math.max(widthForSmallStormM, widthForDesignStormM);
        }
    }

    public final boolean feasible;
    public final boolean pondNeeded;
    public final boolean twoStage;
    public final double allowableOutflow;
    public final double smallStormAllowable;
    public final Pond pond;
    /** Low-level orifice (the only orifice of a single-stage outlet). */
    public final RectangularOrifice orifice;
    /** Second orifice of a two-stage outlet, or null. */
    public final RectangularOrifice upperOrifice;
    public final BroadCrestedWeir spillway;
    public final Outlet outlet;
    public final RoutingResult routing;
    /** Routing of the small (frequent) storm for a two-stage outlet, or null. */
    public final RoutingResult smallStormRouting;
    public final List<Trial> trials;
    public final List<StageOption> stageOptions;
    public final DesignCriteria criteria;

    PondDesign(boolean feasible, boolean pondNeeded, boolean twoStage, double allowableOutflow,
               double smallStormAllowable, Pond pond, RectangularOrifice orifice,
               RectangularOrifice upperOrifice, BroadCrestedWeir spillway, Outlet outlet,
               RoutingResult routing, RoutingResult smallStormRouting, List<Trial> trials,
               List<StageOption> stageOptions, DesignCriteria criteria) {
        this.feasible = feasible;
        this.pondNeeded = pondNeeded;
        this.twoStage = twoStage;
        this.allowableOutflow = allowableOutflow;
        this.smallStormAllowable = smallStormAllowable;
        this.pond = pond;
        this.orifice = orifice;
        this.upperOrifice = upperOrifice;
        this.spillway = spillway;
        this.outlet = outlet;
        this.routing = routing;
        this.smallStormRouting = smallStormRouting;
        this.trials = Collections.unmodifiableList(trials);
        this.stageOptions = Collections.unmodifiableList(stageOptions);
        this.criteria = criteria;
    }

    /** Depth from floor to top of bank (m). */
    public double bankDepthM() {
        return criteria.activeDepthM + criteria.freeboardM;
    }

    /** Plan area of the excavation at the top of the bank (m2), the land the pond takes. */
    public double footprintM2() {
        return pond.lengthAt(bankDepthM()) * pond.widthAt(bankDepthM());
    }

    /** Volume stored at the spillway crest (m3). */
    public double capacityM3() {
        return pond.storage(criteria.activeDepthM);
    }

    /** Hours from the peak water level until storage falls below 5% of its peak (NaN if never). */
    public double drainTimeHours() {
        if (routing == null) {
            return Double.NaN;
        }
        double[] s = routing.storage();
        int k = 0;
        for (int i = 1; i < s.length; i++) {
            if (s[i] > s[k]) {
                k = i;
            }
        }
        double limit = 0.05 * s[k];
        for (int i = k; i < s.length; i++) {
            if (s[i] <= limit) {
                return (i - k) * routing.inflow().stepHours();
            }
        }
        return Double.NaN;
    }
}
