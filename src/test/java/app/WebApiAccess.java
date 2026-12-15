package app;

/** Gives the tests the same entry point the web page uses, with the real data loaded. */
public final class WebApiAccess {

    private static boolean loaded;

    private WebApiAccess() { }

    public static synchronized String design(String settings, String csv) throws Exception {
        if (!loaded) {
            String ok = WebApi.init(TestData.text("web/data/vellore_hills_grid.json"),
                    TestData.text("web/data/era5_precip_grid.json"));
            if (!ok.contains("\"ok\":true")) {
                throw new IllegalStateException(ok);
            }
            loaded = true;
        }
        return WebApi.design(settings, csv);
    }
}
