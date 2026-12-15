package app.design;

import java.util.Collections;
import java.util.List;

import app.data.RainfallSeries;
import app.hydrology.CatchmentCondition;
import app.hydrology.Hydrograph;
import app.hydrology.RunoffModel;
import app.site.SiteSummary;

/** Inputs, intermediate results and checks of one PondWise run, ready to be written out. */
public final class DesignReport {

    public final ProjectInput input;
    public final SiteSummary site;
    public final CatchmentCondition pre;
    public final CatchmentCondition post;
    public final RainfallSeries storm;
    public final String stormSource;
    public final int stepMinutes;
    public final double[] modelRainMm;
    public final RunoffModel preModel;
    public final RunoffModel postModel;
    public final Hydrograph preHydrograph;
    public final Hydrograph postHydrograph;
    public final double preRunoffMm;
    public final double postRunoffMm;
    public final PondDesign design;
    public final List<ScenarioCheck> scenarios;
    public final List<String> notes;
    /** Smallest storage any outlet limited to the allowable outflow could manage with (m3). */
    public final double minimumStorageM3;

    DesignReport(ProjectInput input, SiteSummary site, CatchmentCondition pre,
                 CatchmentCondition post, RainfallSeries storm, String stormSource, int stepMinutes,
                 double[] modelRainMm, RunoffModel preModel, RunoffModel postModel,
                 Hydrograph preHydrograph, Hydrograph postHydrograph, double preRunoffMm,
                 double postRunoffMm, PondDesign design, List<ScenarioCheck> scenarios,
                 List<String> notes, double minimumStorageM3) {
        this.input = input;
        this.site = site;
        this.pre = pre;
        this.post = post;
        this.storm = storm;
        this.stormSource = stormSource;
        this.stepMinutes = stepMinutes;
        this.modelRainMm = modelRainMm;
        this.preModel = preModel;
        this.postModel = postModel;
        this.preHydrograph = preHydrograph;
        this.postHydrograph = postHydrograph;
        this.preRunoffMm = preRunoffMm;
        this.postRunoffMm = postRunoffMm;
        this.design = design;
        this.scenarios = Collections.unmodifiableList(scenarios);
        this.notes = Collections.unmodifiableList(notes);
        this.minimumStorageM3 = minimumStorageM3;
    }

    /** Runoff volume of the post-development hydrograph (m3). */
    public double postRunoffVolumeM3() {
        return postHydrograph.volumeM3();
    }

    /** TR-55 shortcut storage (m3) for the routed qo/qi, used as a plausibility check. */
    public double tr55StorageM3() {
        double ratio = design.routing.peakOutflow() / postHydrograph.peak();
        return Tr55Shortcut.storageRatio(ratio) * postRunoffVolumeM3();
    }
}
