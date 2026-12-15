package app.design;

/** The designed pond tested with a wetter or drier version of the design storm. */
public final class ScenarioCheck {

    public final double rainFactor;
    public final double rainTotalMm;
    public final double prePeak;
    public final double postPeak;
    public final double routedPeak;
    public final double maxStageM;
    public final double spillwayPeak;
    public final boolean overtopped;

    ScenarioCheck(double rainFactor, double rainTotalMm, double prePeak, double postPeak,
                  double routedPeak, double maxStageM, double spillwayPeak, boolean overtopped) {
        this.rainFactor = rainFactor;
        this.rainTotalMm = rainTotalMm;
        this.prePeak = prePeak;
        this.postPeak = postPeak;
        this.routedPeak = routedPeak;
        this.maxStageM = maxStageM;
        this.spillwayPeak = spillwayPeak;
        this.overtopped = overtopped;
    }

    /** Relative tolerance for comparing peaks (covers the 0.01 m width tolerance of the search). */
    public static final double TOLERANCE = 0.001;

    /** True when the pond keeps the peak at or below the pre-development peak of the same storm. */
    public boolean meetsPreDevelopmentPeak() {
        return !overtopped && routedPeak <= prePeak * (1.0 + TOLERANCE);
    }
}
