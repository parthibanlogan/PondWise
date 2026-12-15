package lab.pondwise.android;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

import app.data.TerrainGrid;
import app.site.SiteSummary;

/** Land-cover map with hillshading (same colours and lighting as the web app); tap to move the site. */
public final class SiteMapView extends View {

    public interface OnPick {
        void picked(int row, int col);
    }

    private final TerrainGrid grid;
    private final Bitmap bitmap;
    private final Paint pixels = new Paint();
    private final Paint frame = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private OnPick onPick;
    private int row;
    private int col;
    private int size;
    private SiteSummary summary;

    public SiteMapView(Context context, TerrainGrid grid) {
        super(context);
        this.grid = grid;
        this.bitmap = render(grid);
        pixels.setFilterBitmap(false);
        frame.setStyle(Paint.Style.STROKE);
        frame.setStrokeWidth(3 * getResources().getDisplayMetrics().density);
        frame.setColor(Color.WHITE);
        dot.setColor(Color.WHITE);
        setContentDescription("Land-cover map. Tap to choose the site.");
    }

    public void setOnPick(OnPick listener) {
        this.onPick = listener;
    }

    public void setSite(int row, int col, int size, SiteSummary summary) {
        this.row = row;
        this.col = col;
        this.size = size;
        this.summary = summary;
        invalidate();
    }

    static int colour(int code) {
        switch (code) {
            case 10: return 0xff006400;
            case 20: return 0xffffbb22;
            case 30: return 0xffffff4c;
            case 40: return 0xfff096ff;
            case 50: return 0xfffa0000;
            case 60: return 0xffb4b4b4;
            case 70: return 0xfff0f0f0;
            case 80: return 0xff0064c8;
            case 90: return 0xff0096a0;
            case 95: return 0xff00cf75;
            case 100: return 0xfffae6a0;
            default: return 0xff808080;
        }
    }

    /** One pixel per cell: WorldCover colour times an ESRI-style hillshade (sun north-west, 45 degrees). */
    static Bitmap render(TerrainGrid g) {
        int rows = g.rows();
        int cols = g.cols();
        int[] argb = new int[rows * cols];
        double az = Math.toRadians(360 - 315 + 90);
        double alt = Math.toRadians(45);
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                double dzdx = (z(g, r, c + 1) - z(g, r, c - 1)) / (2 * g.cellSizeX());
                double dzdy = (z(g, r + 1, c) - z(g, r - 1, c)) / (2 * g.cellSizeY());
                double slope = Math.atan(1.5 * Math.hypot(dzdx, dzdy));
                double aspect = Math.atan2(dzdy, -dzdx);
                double shade = Math.sin(alt) * Math.cos(slope)
                        + Math.cos(alt) * Math.sin(slope) * Math.cos(az - aspect);
                shade = 0.55 + 0.6 * Math.max(0, shade);
                int col = colour(g.landCover(r, c));
                int red = (int) Math.min(255, Color.red(col) * shade);
                int green = (int) Math.min(255, Color.green(col) * shade);
                int blue = (int) Math.min(255, Color.blue(col) * shade);
                argb[r * cols + c] = Color.argb(255, red, green, blue);
            }
        }
        return Bitmap.createBitmap(argb, cols, rows, Bitmap.Config.ARGB_8888);
    }

    private static double z(TerrainGrid g, int r, int c) {
        r = Math.max(0, Math.min(g.rows() - 1, r));
        c = Math.max(0, Math.min(g.cols() - 1, c));
        return g.elevation(r, c);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        setMeasuredDimension(w, (int) Math.round(w * (double) grid.rows() / grid.cols()));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float sx = getWidth() / (float) grid.cols();
        float sy = getHeight() / (float) grid.rows();
        canvas.drawBitmap(bitmap, new Rect(0, 0, grid.cols(), grid.rows()),
                new RectF(0, 0, getWidth(), getHeight()), pixels);
        canvas.drawRect(col * sx, row * sy, (col + size) * sx, (row + size) * sy, frame);
        if (summary != null && summary.window().row() == row && summary.window().col() == col
                && summary.window().size() == size) {
            float x = (summary.outletCol() + 0.5f) * sx;
            float y = (summary.outletRow() + 0.5f) * sy;
            canvas.drawCircle(x, y, 2.2f * sx, dot);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_UP && onPick != null) {
            int c = (int) (e.getX() / getWidth() * grid.cols());
            int r = (int) (e.getY() / getHeight() * grid.rows());
            onPick.picked(r, c);
            performClick();
        }
        return true;
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }
}
