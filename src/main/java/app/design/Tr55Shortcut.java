package app.design;

/**
 * Independent cross-check of the routed storage with the TR-55 Chapter 6 shortcut
 * (USDA SCS, 1986). TR-55 gives the storage ratio Vs/Vr against qo/qi as a graph (Fig. 6-1); the
 * curve for Type II and III storms is commonly written as the cubic below (for example New York
 * State Stormwater Design Manual, Appendix B, Eq. 2.1.16):
 * <pre>
 *   Vs/Vr = 0.682 - 1.43 (qo/qi) + 1.64 (qo/qi)^2 - 0.804 (qo/qi)^3
 * </pre>
 * TR-55 warns that the shortcut should not be used for final design when a 25% storage error
 * cannot be tolerated, and the cyclone storm used here is not a Type II storm. The comparison is
 * therefore a plausibility check, not a pass or fail test.
 */
public final class Tr55Shortcut {

    private Tr55Shortcut() { }

    public static double storageRatio(double qoOverQi) {
        double r = qoOverQi;
        return 0.682 - 1.43 * r + 1.64 * r * r - 0.804 * r * r * r;
    }
}
