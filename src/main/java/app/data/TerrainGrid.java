package app.data;

/**
 * A regular latitude-longitude grid of ground elevation and land cover.
 *
 * <p>The grid used by PondWise is the lab dataset "Vellore hills" (226 x 307 cells of 2 arc-seconds,
 * about 60 m): elevation from the Copernicus GLO-30 DEM and land cover from ESA WorldCover 2021.
 * Row 0 is the northern edge and column 0 the western edge; values are stored row by row.
 */
public final class TerrainGrid {

    private final int rows;
    private final int cols;
    private final double west;
    private final double north;
    private final double cellDeg;
    private final double cellSizeX;
    private final double cellSizeY;
    private final double[] elevation;
    private final int[] landCover;

    public TerrainGrid(int rows, int cols, double west, double north, double cellDeg,
                       double cellSizeX, double cellSizeY, double[] elevation, int[] landCover)
            throws InvalidInputException {
        if (rows < 2 || cols < 2) {
            throw new InvalidInputException("grid must have at least 2 rows and 2 columns");
        }
        if (!(cellDeg > 0) || !(cellSizeX > 0) || !(cellSizeY > 0)) {
            throw new InvalidInputException("cell sizes must be positive");
        }
        if (elevation == null || elevation.length != rows * cols) {
            throw new InvalidInputException("elevation array must have rows x cols = "
                    + (rows * cols) + " values");
        }
        if (landCover == null || landCover.length != rows * cols) {
            throw new InvalidInputException("landCover array must have rows x cols = "
                    + (rows * cols) + " values");
        }
        this.rows = rows;
        this.cols = cols;
        this.west = west;
        this.north = north;
        this.cellDeg = cellDeg;
        this.cellSizeX = cellSizeX;
        this.cellSizeY = cellSizeY;
        this.elevation = elevation;
        this.landCover = landCover;
    }

    public int rows() { return rows; }
    public int cols() { return cols; }
    public double west() { return west; }
    public double north() { return north; }
    public double cellDeg() { return cellDeg; }
    public double cellSizeX() { return cellSizeX; }
    public double cellSizeY() { return cellSizeY; }

    /** Plan area of one cell in square metres. */
    public double cellAreaM2() {
        return cellSizeX * cellSizeY;
    }

    public boolean inside(int row, int col) {
        return row >= 0 && row < rows && col >= 0 && col < cols;
    }

    public double elevation(int row, int col) {
        return elevation[row * cols + col];
    }

    public int landCover(int row, int col) {
        return landCover[row * cols + col];
    }

    /** Latitude of the centre of a row. */
    public double latitudeOfRow(double row) {
        return north - (row + 0.5) * cellDeg;
    }

    /** Longitude of the centre of a column. */
    public double longitudeOfCol(double col) {
        return west + (col + 0.5) * cellDeg;
    }

    public double south() {
        return north - rows * cellDeg;
    }

    public double east() {
        return west + cols * cellDeg;
    }

    /** Row that contains a latitude (may be outside the grid). */
    public int rowOfLatitude(double lat) {
        return (int) Math.floor((north - lat) / cellDeg);
    }

    /** Column that contains a longitude (may be outside the grid). */
    public int colOfLongitude(double lon) {
        return (int) Math.floor((lon - west) / cellDeg);
    }
}
