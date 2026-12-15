package app.design;

import app.data.InvalidInputException;
import app.data.Settings;

/**
 * The engineer's design rules, with the default values used by the exemplar. Defaults that are
 * judgement calls (not taken from a standard) are named as such in the report so that a team can
 * replace them with the values of the approving authority.
 */
public final class DesignCriteria {

    /** Routed post-development peak must not exceed this multiple of the pre-development peak. */
    public final double allowableRatio;
    /** Depth from pond floor to the spillway crest (m): all design-storm water stays below it. */
    public final double activeDepthM;
    /** Side slope, horizontal per 1 vertical. */
    public final double sideSlope;
    /** Floor length divided by floor width. */
    public final double lengthToWidth;
    /** Height of the rectangular low-flow orifice (m). */
    public final double orificeHeightM;
    public final double orificeCd;
    public final double spillwayLengthM;
    public final double spillwayC;
    /** Height of the bank above the spillway crest (m). */
    public final double freeboardM;

    public DesignCriteria(double allowableRatio, double activeDepthM, double sideSlope,
                          double lengthToWidth, double orificeHeightM, double orificeCd,
                          double spillwayLengthM, double spillwayC, double freeboardM)
            throws InvalidInputException {
        if (orificeHeightM >= activeDepthM) {
            throw new InvalidInputException("orifice height must be smaller than the active depth");
        }
        this.allowableRatio = allowableRatio;
        this.activeDepthM = activeDepthM;
        this.sideSlope = sideSlope;
        this.lengthToWidth = lengthToWidth;
        this.orificeHeightM = orificeHeightM;
        this.orificeCd = orificeCd;
        this.spillwayLengthM = spillwayLengthM;
        this.spillwayC = spillwayC;
        this.freeboardM = freeboardM;
    }

    /** The same rules with a different active depth (for the depth trade-off chart). */
    public DesignCriteria withActiveDepth(double depthM) throws InvalidInputException {
        return new DesignCriteria(allowableRatio, depthM, sideSlope, lengthToWidth, orificeHeightM,
                orificeCd, spillwayLengthM, spillwayC, freeboardM);
    }

    public static DesignCriteria defaults() {
        try {
            return from(new Settings());
        } catch (InvalidInputException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Reads every rule from settings, checking each against a sensible range. */
    public static DesignCriteria from(Settings s) throws InvalidInputException {
        return new DesignCriteria(
                s.number("allowableRatio", 1.0, 0.3, 1.5),
                s.number("activeDepth", 1.5, 0.5, 3.0),
                s.number("sideSlope", 3.0, 0.0, 6.0),
                s.number("lengthToWidth", 2.0, 1.0, 5.0),
                s.number("orificeHeight", 0.15, 0.05, 0.6),
                s.number("orificeCd", 0.60, 0.50, 0.80),
                s.number("spillwayLength", 5.0, 1.0, 50.0),
                s.number("spillwayC", 1.70, 1.30, 1.75),
                s.number("freeboard", 0.30, 0.15, 1.0));
    }
}
