package app.design;

import app.data.InvalidInputException;
import app.data.Settings;
import app.hydrology.SoilGroup;
import app.site.DevelopmentLayout;
import app.site.SiteWindow;

/** Everything a user chooses, read and checked from "key = value" settings. */
public final class ProjectInput {

    public final String title;
    public final SiteWindow window;
    public final SoilGroup soil;
    public final DevelopmentLayout layout;
    public final DesignCriteria criteria;
    public final double rainFactor;
    public final double tcPreOverrideHours;
    public final double tcPostOverrideHours;
    /** True for the two-stage outlet (default), false for a single orifice. */
    public final boolean twoStage;
    /** The frequent storm a two-stage outlet also controls, as a fraction of the design storm. */
    public final double smallStormFactor;

    private ProjectInput(String title, SiteWindow window, SoilGroup soil, DevelopmentLayout layout,
                         DesignCriteria criteria, double rainFactor, double tcPre, double tcPost,
                         boolean twoStage, double smallStormFactor) {
        this.title = title;
        this.window = window;
        this.soil = soil;
        this.layout = layout;
        this.criteria = criteria;
        this.rainFactor = rainFactor;
        this.tcPreOverrideHours = tcPre;
        this.tcPostOverrideHours = tcPost;
        this.twoStage = twoStage;
        this.smallStormFactor = smallStormFactor;
    }

    /** The same input with other design rules (used by the depth chart). */
    public ProjectInput withCriteria(DesignCriteria c) {
        return new ProjectInput(title, window, soil, layout, c, rainFactor, tcPreOverrideHours,
                tcPostOverrideHours, twoStage, smallStormFactor);
    }

    public static ProjectInput parse(String settingsText) throws InvalidInputException {
        return from(Settings.parse(settingsText));
    }

    public static ProjectInput from(Settings s) throws InvalidInputException {
        Preset p = Presets.DEFAULT;
        SiteWindow w = new SiteWindow(s.integer("row", p.row, 0, 10000),
                s.integer("col", p.col, 0, 10000), s.integer("size", p.size, SiteWindow.MIN_CELLS,
                SiteWindow.MAX_CELLS));
        return new ProjectInput(
                s.text("title", "PondWise design"),
                w,
                SoilGroup.parse(s.text("soil", "C")),
                new DevelopmentLayout(s.number("roofPercent", 40, 0, 95),
                        s.number("pavedPercent", 25, 0, 95)),
                DesignCriteria.from(s),
                s.number("rainFactor", 1.0, 0.25, 3.0),
                s.number("tcPreMinutes", 0, 0, 600) / 60.0,
                s.number("tcPostMinutes", 0, 0, 600) / 60.0,
                outletType(s.text("outlet", "twoStage")),
                s.number("smallStormFactor", 0.5, 0.2, 0.9));
    }

    private static boolean outletType(String text) throws InvalidInputException {
        if (text.equalsIgnoreCase("twoStage")) {
            return true;
        }
        if (text.equalsIgnoreCase("single")) {
            return false;
        }
        throw new InvalidInputException("outlet must be 'single' or 'twoStage', got '" + text + "'");
    }
}
