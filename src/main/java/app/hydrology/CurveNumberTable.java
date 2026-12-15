package app.hydrology;

/**
 * Runoff curve numbers (antecedent runoff condition II) from USDA SCS Technical Release 55
 * (TR-55, 2nd ed., 1986), Tables 2-2a to 2-2c.
 *
 * <p>The WorldCover rows are identical to the lab library (civiltech-core CurveNumberTable), so a
 * pre-development catchment gives the same CN here as in the course catchment tools. The urban
 * rows are the TR-55 Table 2-2a entries for roofs, paved streets and open space.
 */
public final class CurveNumberTable {

    /** ESA WorldCover 2021 class codes in the order of {@link #WORLD_COVER_CN}. */
    public static final int[] WORLD_COVER_CLASSES = {10, 20, 30, 40, 50, 60, 70, 80, 90, 95, 100};

    public static final String[] WORLD_COVER_NAMES = {
        "Tree cover", "Shrubland", "Grassland", "Cropland", "Built-up", "Bare / sparse vegetation",
        "Snow and ice", "Permanent water", "Herbaceous wetland", "Mangroves", "Moss and lichen"};

    /** TR-55 cover type assumed for each WorldCover class (a modelling choice, shown in the report). */
    public static final String[] WORLD_COVER_TR55 = {
        "Woods, fair condition (Table 2-2c)",
        "Brush, fair condition (Table 2-2c)",
        "Pasture, grassland or range, fair condition (Table 2-2c)",
        "Row crops, straight row, good condition (Table 2-2b)",
        "Residential, 1/8 acre or less, 65% impervious (Table 2-2a)",
        "Fallow, bare soil (Table 2-2b)",
        "Not present here; treated as bare soil",
        "Assumption: open water, CN 98",
        "Assumption: wetland as pasture, good condition",
        "Assumption: mangrove as woods, good condition",
        "Assumption: moss and lichen as pasture, fair condition"};

    /** CN for soil groups A, B, C, D. */
    private static final int[][] WORLD_COVER_CN = {
        {36, 60, 73, 79},
        {35, 56, 70, 77},
        {49, 69, 79, 84},
        {67, 78, 85, 89},
        {77, 85, 90, 92},
        {77, 86, 91, 94},
        {77, 86, 91, 94},
        {98, 98, 98, 98},
        {39, 61, 74, 80},
        {30, 55, 70, 77},
        {49, 69, 79, 84}};

    /** TR-55 Table 2-2a: paved parking lots, roofs, driveways (all soil groups). */
    public static final int ROOF_CN = 98;
    /** TR-55 Table 2-2a: streets and roads, paved, curbs and storm sewers (all soil groups). */
    public static final int PAVED_CN = 98;
    /** TR-55 Table 2-2a: open space (lawns, parks), good condition, grass cover above 75%. */
    private static final int[] LAWN_GOOD_CN = {39, 61, 74, 80};

    private CurveNumberTable() { }

    /** Index of a WorldCover class in the tables above, or -1 when the code is unknown. */
    public static int indexOf(int worldCoverClass) {
        for (int i = 0; i < WORLD_COVER_CLASSES.length; i++) {
            if (WORLD_COVER_CLASSES[i] == worldCoverClass) {
                return i;
            }
        }
        return -1;
    }

    public static int worldCover(int worldCoverClass, SoilGroup soil) {
        int i = indexOf(worldCoverClass);
        if (i < 0) {
            throw new IllegalArgumentException("unknown WorldCover class " + worldCoverClass);
        }
        return WORLD_COVER_CN[i][soil.ordinal()];
    }

    public static int lawn(SoilGroup soil) {
        return LAWN_GOOD_CN[soil.ordinal()];
    }
}
