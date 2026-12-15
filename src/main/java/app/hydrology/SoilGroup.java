package app.hydrology;

import app.data.InvalidInputException;

/**
 * NRCS hydrologic soil groups. A has the highest infiltration rate (sand, gravel) and D the lowest
 * (clay, shallow soil over rock). The column of every curve-number table is chosen by this group.
 */
public enum SoilGroup {
    A, B, C, D;

    /** Accepts "A", "b", " C " and so on; anything else is an input error. */
    public static SoilGroup parse(String text) throws InvalidInputException {
        String t = text == null ? "" : text.trim().toUpperCase();
        for (SoilGroup g : values()) {
            if (g.name().equals(t)) {
                return g;
            }
        }
        throw new InvalidInputException("soil group must be A, B, C or D, got '" + text + "'");
    }
}
