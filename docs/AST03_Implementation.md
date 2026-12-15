---
title: "AST03: Java implementation and prototype"
subtitle: "PondWise: detention pond sizing for a new housing layout (problem P018)"
---

| Assessment | AST03, due 25 February 2027, 20 marks |
|---------|-------------------------------------------------------------|
| Rubric items | Input/output handling, Java implementation, OOP concept application, Prototype functionality (5 marks each) |
| Code | `src/main/java/app` (43 files, about 3,400 lines), `web/` (HTML, CSS, 7 JavaScript modules), `android/` (3 Java files) |

## 1. Java implementation (rubric item)

**Packages and responsibilities.**

| Package | Classes | Responsibility |
|-------|------------------------------------|---------------------------|
| `app.data` | `TerrainGrid`, `TerrainJsonReader`, `Era5PrecipGrid`, `RainfallSeries`, `Settings`, `InvalidInputException` | Read and validate the lab data files, rainfall CSV and settings; no JSON library is used |
| `app.hydrology` | `SoilGroup`, `CurveNumberTable`, `CurveNumberRunoff`, `Kirpich`, `Surface`, `CatchmentCondition`, `UnitHydrograph`, `Hydrograph`, `RunoffModel` | Runoff depth, timing and hydrographs |
| `app.site` | `SiteWindow`, `SiteAnalyzer`, `SiteSummary`, `DevelopmentLayout` | The site square on the grid and the housing layout |
| `app.pond` | `Outlet` (interface), `RectangularOrifice`, `BroadCrestedWeir`, `CompositeOutlet`, `Pond`, `PulsRouter`, `RoutingResult` | Pond geometry, outlet ratings and level-pool routing |
| `app.design` | `PondWiseEngine`, `ProjectInput`, `DesignCriteria`, `Conditions`, `PondDesigner`, `PondDesign`, `StorageBound`, `Tr55Shortcut`, `ScenarioCheck`, `DesignReport`, `ReportJson`, `Preset`, `Presets` | Sizing search, checks and the report |
| `app.util` | `Fmt`, `JsonOut` | Number formatting and JSON output that are identical on every platform |
| `app` | `WebApi`, `ConsoleApp` | Text interfaces for the web page and the command line |

**Coding rules we followed.**

- No external libraries in the core, so the same files compile for the JVM, TeaVM and Android (checked against the Android
  API 23 class library by `tools/verify-local.sh`).
- Classes are `final` and fields `private final` unless there is a reason not to; methods are short and named for what
  they return (`peakOutflow()`, `storage(h)`).
- Every constant from a standard carries its source in a comment (TR-55 table, NEH 630 equation).
- Compiles with `-Xlint:all -Werror`: no warnings.

**The core of the routing (from `PulsRouter.route`).** The continuity equation is solved exactly for every step:

```java
double rhs = inflow.at(t - 1) + inflow.at(t) + 2.0 * store[t - 1] / dt - out[t - 1];
double h = interpolate(tn, th, rhs);          // stage from the N(h) = 2S/dt + O table
double s = pond.storage(h);
double o = rhs - 2.0 * s / dt;                 // continuity holds exactly
```

**The sizing search (from `PondDesigner.minimumWidth`).**

```java
double hi = 4.0;
while (!passes(inflow, outlet, c, hi, stageLimit, log)) {      // bracket the answer
    lo = hi;
    hi *= 2.0;
    if (hi > MAX_WIDTH_M) return Double.NaN;                     // no feasible pond
}
while (hi - lo > WIDTH_TOLERANCE_M) {                            // bisection to 0.01 m
    double mid = 0.5 * (lo + hi);
    if (passes(inflow, outlet, c, mid, stageLimit, log)) hi = mid; else lo = mid;
}
```

## 2. OOP concept application (rubric item)

| Concept | Where | Why it helps here |
|--------------|-------------------------------|--------------------------|
| **Abstraction through an interface** | `Outlet` declares `discharge(stage)` and `describe()` | The router does not need to know what kind of outlet it is routing through |
| **Polymorphism** | `RectangularOrifice`, `BroadCrestedWeir`, `CompositeOutlet` and the test-only `LinearOutlet` all implement `Outlet`; `PulsRouter.route(..., Outlet outlet, ...)` accepts any of them | A new outlet type (for example a V-notch weir) needs one new class and no change to the router |
| **Composition** | `CompositeOutlet` holds a `List<Outlet>` (two orifices and a spillway); `CatchmentCondition` holds `Surface` objects; `PondDesign` holds a `Pond`, outlets and a `RoutingResult` | Complex objects are built from small tested parts |
| **Encapsulation and immutability** | `Pond`, `Surface`, `Hydrograph`, `TerrainGrid` have private final fields; arrays are copied in and out (`values()` returns a clone) | A result cannot be changed by accident after it is computed |
| **Validation in constructors** | `Pond`, `Surface`, `CatchmentCondition`, `SiteWindow`, `DevelopmentLayout` reject impossible values | An invalid object can never exist |
| **Enumeration** | `SoilGroup` (A, B, C, D) with `parse()` | Only four valid values; the ordinal selects the curve-number column |
| **Checked exception** | `InvalidInputException extends Exception` | Every caller must decide how to show an input problem (web: JSON error; Android: status line; console: message and exit code 2) |
| **Static nested classes** | `PondDesign.Trial`, `PondDesign.StageOption` | Small records that belong to one result |
| **Facade** | `PondWiseEngine.run(input, storm)` | Web, Android, console and tests call one method; the order of the steps is defined in one place |
| **Generics and collections** | `List<Surface>`, `List<Outlet>`, `List<ScenarioCheck>`, `Map<String, String>` in `Settings` | Type-safe collections without casts |
| **Overloading** | `CatchmentCondition` has a constructor with and without a time-of-concentration override | Optional input without a special value in every call |

![Main classes and their relations](figures/classes.png){width=95%}

## 3. Input and output handling (rubric item)

**Inputs.**

| Input | Format | Read by | Validation (real messages) |
|------|----------------------|-----------|------------------------------|
| Design settings | `key = value` lines, `#` comments | `Settings`, `ProjectInput` | *soil group must be A, B, C or D, got 'E'*; *'activeDepth' must be between 0.5 and 3.0, got 9.0*; *outlet must be 'single' or 'twoStage', got 'triple'* |
| Site position | `row`, `col`, `size` (or a tap on the map) | `SiteWindow` | *site (row 220, col 6, size 10) is outside the 226 x 307 grid* |
| Layout | `roofPercent`, `pavedPercent` | `DevelopmentLayout` | *roofs and paving must be at least 0% and together at most 95% (got 70.0% + 40.0%)* |
| Terrain grid | JSON (`rows`, `cols`, `elevation[]`, `landCover[]`, cell sizes) | `TerrainJsonReader` | Wrong number of values, bad numbers, missing fields |
| ERA5 grid | JSON (`lats`, `lons`, nested `precip[lat][lon][hour]`, `start`) | `Era5PrecipGrid` | Size mismatch, negative values, bad start time, site outside the grid |
| Uploaded storm | CSV; comment lines, one header, rainfall in mm in the last column | `RainfallSeries.parseCsv` | *rainfall must be zero or positive (row 2: -2.0)*; lines that do not end in a number |

**Outputs.**

| Output | Where | Content |
|---------|----------------------|----------------------------------------|
| JSON report | `ReportJson.write` (web and tests) | Site, storm, pre and post parameters, design, routing summary, checks, scenarios, stage-storage-discharge table, chart series |
| Text report | `ConsoleApp` | The same results as readable text; `--json file` also writes the JSON |
| CSV | Web page, "Download hydrographs" | Time, flows before, after and leaving the pond, water level |
| Settings file | Web page, "Download settings" | The exact `key = value` input, readable by the console program |
| Printed report | Web page, "Print report" | Results, charts and tables without the input panel |
| Share text | Android app, "Share summary" | Pond size, outlet and peaks for messaging or e-mail |

**Platform input and output.** The web page loads the data files with `fetch` inside a Web Worker and calls the TeaVM
functions there, so the page never freezes. The Android app reads the same data files from its assets folder on a
background thread. Numbers are formatted by `Fmt.fixed`, which gives the same text on all platforms (half-up rounding
of non-negative values; `String.format` is avoided because its behaviour differs between TeaVM and the JVM).

## 4. Prototype functionality (rubric item)

| Feature | Web | Android | Console |
|-------------------------------|----------------|---------|--------------|
| Land-cover and hillshade map, tap to choose the site, three ready-made sites | Yes | Yes | Settings file |
| Layout, soil group, outlet type, pond rules | Yes (all settings) | Main settings | All settings |
| ERA5 storm at the site, storm factor, CSV upload | Yes | ERA5 at the site | Yes |
| Hydrographs with rainfall, water-level chart | Yes, with zoom | Yes | Numbers |
| Plan and section drawing, 3D view | Yes | Numbers | Numbers |
| Wetter and drier storms, stage-storage-discharge table | Yes | Scenario table | Yes |
| Land take against depth chart | Yes | No | Through `WebApi.depthChart` |
| Validation checks panel | Yes | Main checks | Yes |
| Offline use | Service worker (installable page) | Native | Native |

**Web app, desktop.**

![Inputs: site map and layout](screenshots/web_inputs.jpg)

![Results: verdict and key numbers](screenshots/web_results.jpg)

![Hydrographs zoomed to the peak and water level](screenshots/web_hydrograph_zoom.jpg)

![Pond drawing and 3D view](screenshots/web_pond_3d.jpg)

**Web app on a phone (390 x 844 screen).**

| | | |
|---------------------|-----------------------|-------------------------|
| ![](screenshots/mobile_site.jpg) | ![](screenshots/mobile_results.jpg) | ![](screenshots/mobile_hydrograph.jpg) |

**Android app.** `android/` is a native app (Java, no extra libraries) that compiles the shared core through Gradle
`sourceSets` and reads `web/data` as assets. GitHub Actions builds `app-debug.apk` on every push. For this exemplar
the Android sources were also compiled against the Android class library and packaged into a signed debug APK with the
Android SDK tools (aapt2, dx, apksigner) to confirm that the shared core compiles and packages against Android's class
library. That APK was not run on a phone in this check; install the CI artifact on a phone for the demonstration.

## 5. How to run

| Task | Command |
|---------------------------|-------------------------------------------|
| Try the web page on a laptop (JDK 17 or newer, no internet) | `bash tools/run-dev.sh`, then open http://localhost:8080 |
| Console design | `javac -d build/classes -sourcepath src/main/java:tools/teavm-stub $(find src/main/java -name "*.java")` then `java -cp build/classes app.ConsoleApp my_settings.txt` |
| Tests and checks without Maven | `bash tools/verify-local.sh` |
| Full build (tests, coverage, TeaVM) | `bash build.sh dist` (needs Maven and internet), or push to GitHub |
| Android APK | Push to GitHub and download the `pondwise-apk` artifact, or open `android/` in Android Studio |
