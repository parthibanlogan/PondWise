package app.site;

import app.data.InvalidInputException;
import app.data.TerrainGrid;

/** A square block of grid cells chosen as the development site (top-left cell and size). */
public final class SiteWindow {

    public static final int MIN_CELLS = 3;
    public static final int MAX_CELLS = 30;

    private final int row;
    private final int col;
    private final int size;

    public SiteWindow(int row, int col, int size) throws InvalidInputException {
        if (size < MIN_CELLS || size > MAX_CELLS) {
            throw new InvalidInputException("site size must be " + MIN_CELLS + " to " + MAX_CELLS
                    + " cells, got " + size);
        }
        this.row = row;
        this.col = col;
        this.size = size;
    }

    /** Checks that the whole window lies inside the grid. */
    public void checkInside(TerrainGrid grid) throws InvalidInputException {
        if (row < 0 || col < 0 || row + size > grid.rows() || col + size > grid.cols()) {
            throw new InvalidInputException("site (row " + row + ", col " + col + ", size " + size
                    + ") is outside the " + grid.rows() + " x " + grid.cols() + " grid");
        }
    }

    public int row() { return row; }
    public int col() { return col; }
    public int size() { return size; }
}
