package lab.pondwise.android;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;

import app.data.Era5PrecipGrid;
import app.data.InvalidInputException;
import app.data.TerrainGrid;
import app.data.TerrainJsonReader;
import app.design.DesignReport;
import app.design.PondDesign;
import app.design.PondWiseEngine;
import app.design.Preset;
import app.design.Presets;
import app.design.ProjectInput;
import app.design.ScenarioCheck;
import app.hydrology.Hydrograph;
import app.pond.RoutingResult;
import app.util.Fmt;

/**
 * PondWise on Android. Every number comes from the shared Java core (src/main/java/app), the same
 * classes that the web app runs through TeaVM, reading the same data files (web/data) as assets.
 */
public final class MainActivity extends Activity {

    private static final int ACCENT = 0xff0b6e8a;
    private static final int GOOD = 0xff1d7a46;
    private static final int BAD = 0xffb3261e;

    private PondWiseEngine engine;
    private SiteMapView map;
    private LinearLayout page;
    private TextView status;
    private TextView sizeLabel;
    private SeekBar sizeBar;
    private EditText roof;
    private EditText paved;
    private EditText depth;
    private Spinner soil;
    private Spinner outlet;
    private Button run;
    private Button share;
    private TextView verdict;
    private GridLayout kpis;
    private ChartView flowChart;
    private ChartView stageChart;
    private TextView scenarios;
    private TextView checks;
    private int row = Presets.DEFAULT.row;
    private int col = Presets.DEFAULT.col;
    private int size = Presets.DEFAULT.size;
    private DesignReport last;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        ScrollView scroll = new ScrollView(this);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(14);
        page.setPadding(pad, pad, pad, pad * 2);
        scroll.addView(page);
        setContentView(scroll);

        text("How large must the detention pond be?", 20, true, Color.BLACK);
        text("PondWise sizes the smallest pond and outlet that keep the peak flow from a new housing"
                + " layout at or below the pre-development peak. Same Java core as the web app.", 14, false, Color.DKGRAY);
        status = text("Loading the terrain and rainfall data...", 13, false, Color.GRAY);
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final TerrainGrid grid = TerrainJsonReader.read(asset("vellore_hills_grid.json"));
                    engine = new PondWiseEngine(grid, Era5PrecipGrid.parse(asset("era5_precip_grid.json")));
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            buildInputs(grid);
                        }
                    });
                } catch (final Exception e) {
                    showStatus("Could not load data: " + e.getMessage(), BAD);
                }
            }
        }).start();
    }

    private void buildInputs(TerrainGrid grid) {
        status.setText("Tap the map to move the site square (white). Colours: ESA WorldCover land cover.");
        map = new SiteMapView(this, grid);
        map.setOnPick(new SiteMapView.OnPick() {
            @Override
            public void picked(int r, int c) {
                setSite(r - size / 2, c - size / 2, size);
            }
        });
        page.addView(map);
        LinearLayout presets = row();
        for (final Preset p : Presets.ALL) {
            Button b = new Button(this);
            b.setText(p.name);
            b.setAllCaps(false);
            b.setTextSize(12);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    setSite(p.row, p.col, p.size);
                }
            });
            presets.addView(b, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        }
        page.addView(presets);
        sizeLabel = text("", 14, false, Color.DKGRAY);
        sizeBar = new SeekBar(this);
        sizeBar.setMax(27);
        sizeBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int progress, boolean fromUser) {
                if (fromUser) {
                    int n = progress + 3;
                    int shift = (size - n) / 2;
                    setSite(row + shift, col + shift, n);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar s) { }

            @Override
            public void onStopTrackingTouch(SeekBar s) { }
        });
        page.addView(sizeBar);

        LinearLayout r1 = row();
        roof = number(r1, "Roofs %", "40");
        paved = number(r1, "Paved %", "25");
        depth = number(r1, "Depth to spillway (m)", "1.5");
        page.addView(r1);
        LinearLayout r2 = row();
        soil = spinner(r2, "Soil group", new String[] {"A", "B", "C", "D"}, 2);
        outlet = spinner(r2, "Outlet", new String[] {"Two-stage", "Single orifice"}, 0);
        page.addView(r2);
        LinearLayout r3 = row();
        run = new Button(this);
        run.setText("Design the pond");
        run.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                design();
            }
        });
        share = new Button(this);
        share.setText("Share summary");
        share.setEnabled(false);
        share.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                share();
            }
        });
        r3.addView(run, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        r3.addView(share, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        page.addView(r3);

        verdict = text("", 15, false, Color.BLACK);
        kpis = new GridLayout(this);
        kpis.setColumnCount(2);
        page.addView(kpis);
        text("Flow at the site outlet (m3/s); grey bars: hourly rain", 13, true, Color.DKGRAY);
        flowChart = new ChartView(this);
        page.addView(flowChart);
        text("Water level in the pond (m)", 13, true, Color.DKGRAY);
        stageChart = new ChartView(this);
        page.addView(stageChart);
        text("Wetter and drier storms", 15, true, Color.BLACK);
        scenarios = text("", 12, false, Color.BLACK);
        scenarios.setTypeface(Typeface.MONOSPACE);
        text("Checks", 15, true, Color.BLACK);
        checks = text("", 13, false, Color.BLACK);
        text("Data: Copernicus GLO-30 DEM; ESA WorldCover 2021 (CC BY 4.0); ERA5 hourly rainfall"
                + " (Hersbach et al., 2020; contains modified Copernicus Climate Change Service information 2024)."
                + " Results are for learning; final design needs a site survey.", 11, false, Color.GRAY);
        setSite(row, col, size);
        design();
    }

    private void setSite(int r, int c, int n) {
        TerrainGrid g = engine.grid();
        size = Math.max(3, Math.min(30, n));
        row = Math.max(0, Math.min(g.rows() - size, r));
        col = Math.max(0, Math.min(g.cols() - size, c));
        sizeBar.setProgress(size - 3);
        sizeLabel.setText("Site " + size + " x " + size + " cells, "
                + Fmt.fixed(size * size * g.cellAreaM2() / 1e4, 1) + " ha");
        map.setSite(row, col, size, last == null ? null : last.site);
    }

    private String settings() {
        return "row = " + row + "\ncol = " + col + "\nsize = " + size
                + "\nroofPercent = " + roof.getText() + "\npavedPercent = " + paved.getText()
                + "\nactiveDepth = " + depth.getText() + "\nsoil = " + soil.getSelectedItem()
                + "\noutlet = " + (outlet.getSelectedItemPosition() == 0 ? "twoStage" : "single") + "\n";
    }

    private void design() {
        final String text = settings();
        run.setEnabled(false);
        showStatus("Designing...", Color.GRAY);
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final long t0 = System.nanoTime();
                    final DesignReport r = engine.run(ProjectInput.parse(text), null);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            last = r;
                            show(r);
                            showStatus("Done in " + Fmt.fixed((System.nanoTime() - t0) / 1e9, 2) + " s.", GOOD);
                        }
                    });
                } catch (InvalidInputException e) {
                    showStatus("Input problem: " + e.getMessage(), BAD);
                } catch (RuntimeException e) {
                    showStatus("Calculation failed: " + e.getMessage(), BAD);
                }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        run.setEnabled(true);
                    }
                });
            }
        }).start();
    }

    private void show(DesignReport r) {
        PondDesign d = r.design;
        RoutingResult ro = d.routing;
        map.setSite(row, col, size, r.site);
        boolean ok = d.feasible && ro != null && ro.peakOutflow() <= d.allowableOutflow * 1.001;
        verdict.setTextColor(ok ? GOOD : BAD);
        verdict.setText(ok
                ? "Pond of " + Fmt.fixed(ro.maxStorage(), 0) + " m3 keeps the peak at " + Fmt.fixed(ro.peakOutflow(), 3)
                    + " m3/s (before development " + Fmt.fixed(r.preHydrograph.peak(), 3) + ", without pond "
                    + Fmt.fixed(r.postHydrograph.peak(), 3) + ")."
                : "No pond within the search limits meets the rule.");
        kpis.removeAllViews();
        kpi("Storage needed", ro == null ? "n/a" : Fmt.fixed(ro.maxStorage(), 0) + " m3");
        kpi("Land taken", Fmt.fixed(d.footprintM2(), 0) + " m2 (" + Fmt.fixed(100 * d.footprintM2() / r.site.areaM2(), 1) + "%)");
        kpi("Floor", Fmt.fixed(d.pond.floorLengthM(), 1) + " x " + Fmt.fixed(d.pond.floorWidthM(), 1) + " m");
        kpi("Peak water level", ro == null ? "n/a" : Fmt.fixed(ro.maxStage(), 2) + " of " + Fmt.fixed(d.criteria.activeDepthM, 2) + " m");
        kpi("Low orifice", Fmt.fixed(1000 * d.orifice.widthM(), 0) + " x " + Fmt.fixed(1000 * d.orifice.heightM(), 0) + " mm");
        kpi("Upper orifice", d.upperOrifice == null ? "none"
                : Fmt.fixed(1000 * d.upperOrifice.widthM(), 0) + " mm at " + Fmt.fixed(d.upperOrifice.invertM(), 2) + " m");
        kpi("Runoff before / after", Fmt.fixed(r.preRunoffMm, 1) + " / " + Fmt.fixed(r.postRunoffMm, 1) + " mm");
        kpi("Storm (ERA5, Fengal)", Fmt.fixed(r.storm.totalMm(), 1) + " mm in " + r.storm.size() + " h");

        int k = Math.max(1, r.postHydrograph.size() / 500);
        double step = r.postHydrograph.stepHours() * k;
        flowChart.clear(step, "m3/s");
        flowChart.rain(r.storm.depths());
        flowChart.add("Before", thin(r.preHydrograph, k), GOOD, false);
        flowChart.add("After, no pond", thin(r.postHydrograph, k), BAD, true);
        if (ro != null) {
            flowChart.add("Leaving pond", thin(ro.outflow(), k), ACCENT, false);
            stageChart.clear(step, "m above floor");
            stageChart.add("Water level", thin(new Hydrograph("h", ro.stage(), ro.inflow().stepHours()), k), ACCENT, false);
            stageChart.level(d.criteria.activeDepthM, BAD);
            stageChart.level(d.bankDepthM(), Color.GRAY);
        }
        flowChart.level(d.allowableOutflow, 0xff9a5b00);
        flowChart.invalidate();
        stageChart.invalidate();

        StringBuilder s = new StringBuilder("Storm  Before  NoPond  Pond   Level\n");
        for (ScenarioCheck c : r.scenarios) {
            s.append(Fmt.fixed(c.rainFactor, 2)).append("x ").append(pad(Fmt.fixed(c.prePeak, 3)))
                    .append(pad(Fmt.fixed(c.postPeak, 3))).append(pad(Fmt.fixed(c.routedPeak, 3)))
                    .append(pad(Fmt.fixed(c.maxStageM, 2)))
                    .append(c.overtopped ? " overtops" : c.meetsPreDevelopmentPeak() ? " ok" : "").append('\n');
        }
        scenarios.setText(s.toString());
        StringBuilder ch = new StringBuilder();
        if (ro != null) {
            ch.append("Mass balance error: ").append(Fmt.fixed(ro.massBalanceErrorM3(), 6)).append(" m3\n");
            ch.append("Lower bound for any outlet: ").append(Fmt.fixed(r.minimumStorageM3, 0)).append(" m3 (")
                    .append(Fmt.fixed(ro.maxStorage() / r.minimumStorageM3, 2)).append(" x)\n");
            if (d.smallStormRouting != null) {
                ch.append("Small storm: ").append(Fmt.fixed(d.smallStormRouting.peakOutflow(), 3)).append(" of ")
                        .append(Fmt.fixed(d.smallStormAllowable, 3)).append(" m3/s allowed\n");
            }
        }
        for (String n : r.notes) {
            ch.append("Note: ").append(n).append('\n');
        }
        checks.setText(ch.toString());
        share.setEnabled(true);
    }

    private static String pad(String v) {
        StringBuilder b = new StringBuilder();
        for (int i = v.length(); i < 7; i++) {
            b.append(' ');
        }
        return b.append(v).toString();
    }

    /** Largest value of each block of k steps, so that peaks stay visible on a small screen. */
    static double[] thin(Hydrograph h, int k) {
        int n = (h.size() + k - 1) / k;
        double[] out = new double[n];
        for (int i = 0; i < h.size(); i++) {
            out[i / k] = Math.max(out[i / k], h.at(i));
        }
        return out;
    }

    private void share() {
        if (last == null) {
            return;
        }
        PondDesign d = last.design;
        String body = "PondWise design, site " + Fmt.fixed(last.site.centreLat(), 4) + " N "
                + Fmt.fixed(last.site.centreLon(), 4) + " E (" + Fmt.fixed(last.site.areaHa(), 1) + " ha)\n"
                + "Pond floor " + Fmt.fixed(d.pond.floorLengthM(), 1) + " x " + Fmt.fixed(d.pond.floorWidthM(), 1)
                + " m, side slope 1:" + Fmt.fixed(d.pond.sideSlope(), 1) + ", depth to spillway "
                + Fmt.fixed(d.criteria.activeDepthM, 2) + " m\n"
                + "Outlet: " + d.outlet.describe() + "\n"
                + "Peak flow: before " + Fmt.fixed(last.preHydrograph.peak(), 3) + ", after without pond "
                + Fmt.fixed(last.postHydrograph.peak(), 3) + ", with pond "
                + (d.routing == null ? "n/a" : Fmt.fixed(d.routing.peakOutflow(), 3)) + " m3/s\n";
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_SUBJECT, "PondWise design");
        i.putExtra(Intent.EXTRA_TEXT, body);
        startActivity(Intent.createChooser(i, "Share design"));
    }

    private void kpi(String label, String value) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(8), dp(6), dp(8), dp(6));
        TextView l = new TextView(this);
        l.setText(label);
        l.setTextSize(12);
        l.setTextColor(Color.GRAY);
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(16);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setTextColor(Color.BLACK);
        box.addView(l);
        box.addView(v);
        GridLayout.LayoutParams p = new GridLayout.LayoutParams();
        p.width = getResources().getDisplayMetrics().widthPixels / 2 - dp(16);
        kpis.addView(box, p);
    }

    private TextView text(String s, int sp, boolean bold, int colour) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(colour);
        if (bold) {
            t.setTypeface(Typeface.DEFAULT_BOLD);
        }
        t.setPadding(0, dp(6), 0, dp(4));
        page.addView(t);
        return t;
    }

    private LinearLayout row() {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.BOTTOM);
        return r;
    }

    private EditText number(LinearLayout parent, String label, String value) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        TextView l = new TextView(this);
        l.setText(label);
        l.setTextSize(12);
        EditText e = new EditText(this);
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        e.setText(value);
        box.addView(l);
        box.addView(e);
        parent.addView(box, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        return e;
    }

    private Spinner spinner(LinearLayout parent, String label, String[] items, int selected) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        TextView l = new TextView(this);
        l.setText(label);
        l.setTextSize(12);
        Spinner s = new Spinner(this);
        s.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, items));
        s.setSelection(selected);
        box.addView(l);
        box.addView(s);
        parent.addView(box, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        return s;
    }

    private void showStatus(final String message, final int colour) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                status.setText(message);
                status.setTextColor(colour);
            }
        });
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private String asset(String name) throws IOException {
        InputStream in = getAssets().open(name);
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
            return out.toString("UTF-8");
        } finally {
            in.close();
        }
    }
}
