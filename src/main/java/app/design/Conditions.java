package app.design;

import java.util.ArrayList;
import java.util.List;

import app.hydrology.CatchmentCondition;
import app.hydrology.CurveNumberTable;
import app.hydrology.SoilGroup;
import app.hydrology.Surface;
import app.site.DevelopmentLayout;
import app.site.SiteSummary;

/** Builds the pre- and post-development descriptions of a site. */
public final class Conditions {

    /** Kirpich factors (Chow et al., 1988): vegetated overland flow, bare soil, sealed surface. */
    public static final double K_VEGETATED = 2.0;
    public static final double K_BARE = 1.0;
    public static final double K_SEALED = 0.4;
    /** TR-55 Table 2-2a: residential lots of 1/8 acre or less are 65% impervious. */
    public static final double BUILT_UP_IMPERVIOUS = 0.65;

    private Conditions() { }

    /** Kirpich factor used for a WorldCover class (assumption, shown in the report). */
    public static double kirpichFactor(int worldCoverClass) {
        switch (worldCoverClass) {
            case 50:
                return BUILT_UP_IMPERVIOUS * K_SEALED + (1 - BUILT_UP_IMPERVIOUS) * K_VEGETATED;
            case 60:
            case 70:
            case 80:
                return K_BARE;
            default:
                return K_VEGETATED;
        }
    }

    public static double imperviousShare(int worldCoverClass) {
        return worldCoverClass == 50 ? BUILT_UP_IMPERVIOUS : 0.0;
    }

    /** Today's land cover read from WorldCover, cell by cell. */
    public static CatchmentCondition preDevelopment(SiteSummary site, SoilGroup soil,
                                                    double tcOverrideHours) {
        List<Surface> list = new ArrayList<Surface>();
        for (int i = 0; i < CurveNumberTable.WORLD_COVER_CLASSES.length; i++) {
            if (site.classCount(i) == 0) {
                continue;
            }
            int code = CurveNumberTable.WORLD_COVER_CLASSES[i];
            list.add(new Surface(CurveNumberTable.WORLD_COVER_NAMES[i], site.classFraction(i),
                    CurveNumberTable.worldCover(code, soil), kirpichFactor(code),
                    imperviousShare(code)));
        }
        return new CatchmentCondition("Pre-development", site.areaM2(), site.flowLengthM(),
                site.rawSlope(), list, tcOverrideHours);
    }

    /** The housing layout: roofs, paved roads and drives, lawns and parks in good condition. */
    public static CatchmentCondition postDevelopment(SiteSummary site, DevelopmentLayout layout,
                                                     SoilGroup soil, double tcOverrideHours) {
        List<Surface> list = new ArrayList<Surface>();
        list.add(new Surface("Roofs", layout.roofShare(), CurveNumberTable.ROOF_CN, K_SEALED, 1.0));
        list.add(new Surface("Paved roads and drives", layout.pavedShare(),
                CurveNumberTable.PAVED_CN, K_SEALED, 1.0));
        list.add(new Surface("Lawns and parks (good condition)", layout.lawnShare(),
                CurveNumberTable.lawn(soil), K_VEGETATED, 0.0));
        return new CatchmentCondition("Post-development", site.areaM2(), site.flowLengthM(),
                site.rawSlope(), list, tcOverrideHours);
    }
}
