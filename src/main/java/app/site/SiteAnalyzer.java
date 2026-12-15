package app.site;

import app.data.InvalidInputException;
import app.data.TerrainGrid;
import app.hydrology.CurveNumberTable;

/**
 * Reads a site window from the grid:
 * <ul>
 *   <li>area = number of cells x cell area;</li>
 *   <li>land-cover shares from ESA WorldCover;</li>
 *   <li>outlet = lowest cell (where the pond goes);</li>
 *   <li>flow length L = distance from the outlet to the farthest cell centre plus half a cell;</li>
 *   <li>slope = (elevation of that farthest cell - outlet elevation) / L.</li>
 * </ul>
 * The elevation is the Copernicus GLO-30 surface model, which includes trees and roofs, so the
 * slope of a wooded or built site is less reliable than that of open fields.
 */
public final class SiteAnalyzer {

    private SiteAnalyzer() { }

    public static SiteSummary analyse(TerrainGrid grid, SiteWindow w) throws InvalidInputException {
        w.checkInside(grid);
        int n = w.size();
        int[] counts = new int[CurveNumberTable.WORLD_COVER_CLASSES.length];
        double min = Double.POSITIVE_INFINITY;
        double max = Double.NEGATIVE_INFINITY;
        double sum = 0.0;
        int outR = -1;
        int outC = -1;
        for (int r = w.row(); r < w.row() + n; r++) {
            for (int c = w.col(); c < w.col() + n; c++) {
                double z = grid.elevation(r, c);
                if (Double.isNaN(z)) {
                    throw new InvalidInputException("no elevation at row " + r + ", col " + c);
                }
                int k = CurveNumberTable.indexOf(grid.landCover(r, c));
                if (k < 0) {
                    throw new InvalidInputException("unknown land cover " + grid.landCover(r, c)
                            + " at row " + r + ", col " + c);
                }
                counts[k]++;
                sum += z;
                if (z > max) {
                    max = z;
                }
                if (z < min) {
                    min = z;
                    outR = r;
                    outC = c;
                }
            }
        }
        int cells = n * n;
        double dx = grid.cellSizeX();
        double dy = grid.cellSizeY();
        double best = -1.0;
        int farR = outR;
        int farC = outC;
        for (int r = w.row(); r < w.row() + n; r++) {
            for (int c = w.col(); c < w.col() + n; c++) {
                double d = Math.hypot((c - outC) * dx, (r - outR) * dy);
                if (d > best || (d == best && grid.elevation(r, c) > grid.elevation(farR, farC))) {
                    best = d;
                    farR = r;
                    farC = c;
                }
            }
        }
        double length = best + 0.5 * Math.sqrt(dx * dy);
        double slope = (grid.elevation(farR, farC) - min) / length;
        double lat = grid.latitudeOfRow(w.row() + (n - 1) / 2.0);
        double lon = grid.longitudeOfCol(w.col() + (n - 1) / 2.0);
        return new SiteSummary(w, cells * grid.cellAreaM2(), lat, lon, counts, cells, min, max,
                sum / cells, outR, outC, farR, farC, length, slope);
    }
}
