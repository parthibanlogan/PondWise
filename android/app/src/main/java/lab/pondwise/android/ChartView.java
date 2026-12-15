package lab.pondwise.android;

import java.util.ArrayList;
import java.util.List;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

import app.util.Fmt;

/** A small line chart with optional rainfall bars hanging from the top (no chart library needed). */
public final class ChartView extends View {

    private static final class Series {
        final String name;
        final double[] y;
        final int colour;
        final boolean dashed;

        Series(String name, double[] y, int colour, boolean dashed) {
            this.name = name;
            this.y = y;
            this.colour = colour;
            this.dashed = dashed;
        }
    }

    private final List<Series> series = new ArrayList<Series>();
    private final List<double[]> levels = new ArrayList<double[]>();     // {y, colour}
    private double stepHours = 1;
    private double[] bars;
    private String yLabel = "";
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float dp;

    public ChartView(Context context) {
        super(context);
        dp = getResources().getDisplayMetrics().density;
    }

    public void clear(double stepHours, String yLabel) {
        series.clear();
        levels.clear();
        bars = null;
        this.stepHours = stepHours;
        this.yLabel = yLabel;
    }

    public void add(String name, double[] y, int colour, boolean dashed) {
        series.add(new Series(name, y, colour, dashed));
    }

    public void level(double y, int colour) {
        levels.add(new double[] {y, colour});
    }

    /** Hourly rainfall in mm, drawn as grey bars from the top edge. */
    public void rain(double[] hourly) {
        bars = hourly;
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        setMeasuredDimension(w, (int) (240 * dp));
    }

    @Override
    protected void onDraw(Canvas c) {
        if (series.isEmpty()) {
            return;
        }
        float left = 46 * dp;
        float right = getWidth() - 10 * dp;
        float top = 30 * dp;
        float bottom = getHeight() - 24 * dp;
        int n = series.get(0).y.length;
        double tMax = (n - 1) * stepHours;
        double yMax = 0;
        for (Series s : series) {
            for (double v : s.y) {
                yMax = Math.max(yMax, v);
            }
        }
        for (double[] l : levels) {
            yMax = Math.max(yMax, l[0]);
        }
        yMax = nice(yMax * 1.08);
        paint.setPathEffect(null);
        paint.setStrokeWidth(1);
        paint.setTextSize(11 * dp);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xff5a6575);
        for (int i = 0; i <= 4; i++) {
            double v = yMax * i / 4;
            float y = (float) (bottom - (bottom - top) * i / 4.0);
            c.drawText(Fmt.fixed(v, yMax < 2 ? 2 : 1), 2 * dp, y + 4 * dp, paint);
            paint.setColor(0xffe3e7ed);
            c.drawLine(left, y, right, y, paint);
            paint.setColor(0xff5a6575);
        }
        int hours = (int) Math.ceil(tMax);
        int tick = hours > 96 ? 24 : 12;
        for (int h = 0; h <= hours; h += tick) {
            float x = (float) (left + (right - left) * h / tMax);
            c.drawText(h + " h", x - 10 * dp, bottom + 16 * dp, paint);
        }
        c.drawText(yLabel, left, 12 * dp, paint);
        if (bars != null) {
            double bMax = 0;
            for (double b : bars) {
                bMax = Math.max(bMax, b);
            }
            paint.setColor(0x555a6e8c);
            for (int i = 0; i < bars.length && i < tMax; i++) {
                float x0 = (float) (left + (right - left) * i / tMax);
                float x1 = (float) (left + (right - left) * (i + 1) / tMax);
                float h = (float) ((bottom - top) * 0.35 * bars[i] / Math.max(bMax, 1e-9));
                c.drawRect(x0, top, x1, top + h, paint);
            }
        }
        paint.setStyle(Paint.Style.STROKE);
        for (double[] l : levels) {
            paint.setColor((int) l[1]);
            paint.setStrokeWidth(1.5f * dp);
            paint.setPathEffect(new DashPathEffect(new float[] {6 * dp, 4 * dp}, 0));
            float y = (float) (bottom - (bottom - top) * l[0] / yMax);
            c.drawLine(left, y, right, y, paint);
        }
        float legendX = left;
        for (Series s : series) {
            Path p = new Path();
            for (int i = 0; i < n; i++) {
                float x = (float) (left + (right - left) * i * stepHours / tMax);
                float y = (float) (bottom - (bottom - top) * s.y[i] / yMax);
                if (i == 0) {
                    p.moveTo(x, y);
                } else {
                    p.lineTo(x, y);
                }
            }
            paint.setColor(s.colour);
            paint.setStrokeWidth(2 * dp);
            paint.setPathEffect(s.dashed ? new DashPathEffect(new float[] {8 * dp, 5 * dp}, 0) : null);
            c.drawPath(p, paint);
            paint.setPathEffect(null);
            paint.setStyle(Paint.Style.FILL);
            c.drawRect(legendX, 18 * dp, legendX + 12 * dp, 24 * dp, paint);
            paint.setColor(Color.DKGRAY);
            c.drawText(s.name, legendX + 15 * dp, 25 * dp, paint);
            legendX += paint.measureText(s.name) + 28 * dp;
            paint.setStyle(Paint.Style.STROKE);
        }
    }

    static double nice(double v) {
        if (v <= 0) {
            return 1;
        }
        double e = Math.pow(10, Math.floor(Math.log10(v)));
        double m = v / e;
        double step = m <= 1 ? 1 : m <= 2 ? 2 : m <= 2.5 ? 2.5 : m <= 5 ? 5 : 10;
        return step * e;
    }
}
