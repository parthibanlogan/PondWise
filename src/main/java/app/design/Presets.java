package app.design;

/**
 * Three greenfield sites found by scanning every 8 x 8 cell window of the lab grid for blocks that
 * are mostly cropland, have no water, little built-up land, and gentle relief, next to existing
 * built-up cells (land likely to be developed next). They are named by position and land cover,
 * not by place name, because no survey has confirmed the local names.
 */
public final class Presets {

    public static final Preset[] ALL = {
        new Preset("west-cropland", "West fringe cropland", 80, 6, 8,
                "Cropland next to built-up land, about 4 m of relief"),
        new Preset("north-cropland", "North-west cropland", 62, 38, 8,
                "Cropland at the edge of a settlement, about 6.5 m of relief"),
        new Preset("east-cropland", "East cropland", 140, 266, 8,
                "Cropland near the eastern settlements, about 11 m of relief")};

    public static final Preset DEFAULT = ALL[0];

    private Presets() { }
}
