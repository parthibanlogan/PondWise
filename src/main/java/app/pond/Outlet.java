package app.pond;

/**
 * Anything that lets water leave the pond. Discharge depends only on the water level (stage),
 * measured in metres above the pond floor. Implementations must return 0 below their invert and
 * a value that never decreases as the stage rises (the routing method relies on it).
 */
public interface Outlet {

    /** Outflow in m3/s when the water surface is stageM metres above the pond floor. */
    double discharge(double stageM);

    /** One line for reports, for example "Orifice 0.45 m x 0.15 m at 0.00 m, Cd 0.60". */
    String describe();
}
