package app.pond;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Several outlets working together; the pond releases the sum of their flows. */
public final class CompositeOutlet implements Outlet {

    private final List<Outlet> parts;

    public CompositeOutlet(List<Outlet> parts) {
        if (parts == null || parts.isEmpty()) {
            throw new IllegalArgumentException("a composite outlet needs at least one part");
        }
        this.parts = Collections.unmodifiableList(new ArrayList<Outlet>(parts));
    }

    public List<Outlet> parts() { return parts; }

    @Override
    public double discharge(double stageM) {
        double q = 0.0;
        for (Outlet o : parts) {
            q += o.discharge(stageM);
        }
        return q;
    }

    @Override
    public String describe() {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) {
                b.append(" + ");
            }
            b.append(parts.get(i).describe());
        }
        return b.toString();
    }
}
