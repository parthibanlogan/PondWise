package app.design;

/** A ready-made site window on the lab grid. */
public final class Preset {

    public final String id;
    public final String name;
    public final int row;
    public final int col;
    public final int size;
    public final String why;

    Preset(String id, String name, int row, int col, int size, String why) {
        this.id = id;
        this.name = name;
        this.row = row;
        this.col = col;
        this.size = size;
        this.why = why;
    }
}
