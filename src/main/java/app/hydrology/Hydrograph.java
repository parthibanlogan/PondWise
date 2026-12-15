package app.hydrology;

/** Discharge (m3/s) at equally spaced times t = 0, dt, 2 dt, ... measured from storm start. */
public final class Hydrograph {

    private final String name;
    private final double[] flow;
    private final double stepHours;

    public Hydrograph(String name, double[] flow, double stepHours) {
        if (flow == null || flow.length == 0 || !(stepHours > 0)) {
            throw new IllegalArgumentException("hydrograph needs values and a positive step");
        }
        this.name = name;
        this.flow = flow.clone();
        this.stepHours = stepHours;
    }

    public String name() { return name; }
    public int size() { return flow.length; }
    public double stepHours() { return stepHours; }
    public double at(int i) { return flow[i]; }
    public double[] values() { return flow.clone(); }

    public int peakIndex() {
        int k = 0;
        for (int i = 1; i < flow.length; i++) {
            if (flow[i] > flow[k]) {
                k = i;
            }
        }
        return k;
    }

    public double peak() { return flow[peakIndex()]; }

    public double timeOfPeakHours() { return peakIndex() * stepHours; }

    /** Volume (m3) by the trapezoidal rule. */
    public double volumeM3() {
        double v = 0.0;
        for (int i = 1; i < flow.length; i++) {
            v += 0.5 * (flow[i - 1] + flow[i]) * stepHours * 3600.0;
        }
        return v;
    }
}
