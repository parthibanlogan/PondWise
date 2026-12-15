---
title: "AST04: Integration, testing and validation"
subtitle: "PondWise: detention pond sizing for a new housing layout (problem P018)"
---

| Assessment | AST04, due 25 March 2027, 20 marks |
|----------|------------------------------------------------------------|
| Rubric items | Improvements made, Module integration, Result validation, Test-case coverage (5 marks each) |
| Evidence | 51 JUnit 5 tests, all passing; line coverage 91% (1434 of 1578), branch coverage 73% (510 of 701), method coverage 91%, all 44 classes |

## 1. Test-case coverage (rubric item)

The tests are in `src/test/java`. Run them with `bash tools/verify-local.sh` (JDK only) or `mvn test` (also writes the
JaCoCo report to `target/site/jacoco`). Three classes of the lab library (`civiltech-core`) are copied unchanged into
`src/test/java/civiltech` and used as an independent oracle.

| Test class | Tests | What is checked | Kind |
|----------|---|---------------------------------------------------|------|
| `CurveNumberRunoffTest` | 6 | Hand calculation CN 80, P 100 mm gives 50.54 mm; no runoff below Ia; CN 100 gives all rain; step excess adds up to the total; agreement with the lab library for CN 30 to 98 and P 0 to 300 mm; impossible CN rejected | Unit, oracle |
| `KirpichTest` | 2 | Formula and lab library; adjustment factor; minimum slope and minimum Tc | Unit, oracle |
| `UnitHydrographTest` | 5 | Exactly 1 mm of runoff for three catchments; Tp and qp from NEH 630; Table 16-1 points; identical ordinates to the lab library; convolution keeps the volume | Unit, oracle |
| `OutletTest` | 4 | Zero below the invert; weir and orifice equations; rating continuous and never falling from 0 to 3 m (30,001 points); spillway coefficient 1.705 | Unit |
| `PondTest` | 3 | Storage equals the integral of the surface area (Simpson's rule); prism case; hand calculation 265.33 m³ | Unit |
| `PulsRouterTest` | 3 | Analytic linear reservoir within 0.2%; mass balance and peak on the falling limb; an undersized pond is reported | Unit, analytic |
| `PondDesignerTest` | 5 | Single stage meets the rule and is the smallest (0.02 m narrower overflows); routed storage at least the ideal bound; ideal bound equals the analytic triangle; two-stage controls both storms; no pond needed case | Unit, analytic |
| `ParsersTest` | 7 | Terrain grid reading; wrong value count; rainfall CSV with comments and header; bad rainfall; settings ranges and whole numbers; invalid project input; calendar arithmetic | Unit, negative |
| `RealDataTest` | 2 | Lab grid is 226 x 307 with elevation 166.2 m to 549.5 m and no gaps; ERA5 interpolation reproduces the lab Fengal CSV for all 96 hours within 0.001 mm | Data |
| `EngineTest` | 7 | Default design meets both storms with exact mass balance and no overtopping up to 1.5 x; development raises runoff and peak and shortens Tc; volume equals depth x area; site analysis; single versus two-stage; soil groups A and D; identical JSON for identical input; errors as JSON; all presets feasible and free of water cells | Integration |
| `WebApiTest` | 5 | Presets; uploaded CSV replaces ERA5 (126.9 mm); depth chart shows less land for deeper ponds; bad data files; console program prints and writes JSON | Integration |
| `FmtTest` | 2 | Fixed decimals and rounding; JSON writer commas and escaping | Unit |
| **Total** | **51** | | |

**Negative and boundary cases covered:** CN 0 and 101, rainfall below Ia, negative rainfall, non-numeric CSV lines,
empty files, grids with missing values, a site outside the grid, roofs plus paving above 95%, an orifice taller than
the pond, a pond too small for the storm, a storm that needs no pond.

## 2. Module integration (rubric item)

**Integration path tested end to end.** `TerrainJsonReader` and `Era5PrecipGrid` (data) → `SiteAnalyzer` (site) →
`Conditions` and `RunoffModel` (hydrology) → `PondDesigner` and `PulsRouter` (pond) → `PondWiseEngine` → `ReportJson`
→ `WebApi` (the text interface the page uses). `EngineTest` and `WebApiTest` run this chain on the real lab files.

**Same core, three platforms.**

| Platform | How the core is integrated | Verified here |
|-------------|----------------------|-----------------------------------|
| JVM (console, tests, development server) | Direct calls | Yes: 51 tests; console runs; development server serves the page |
| Browser | TeaVM translates `WebApi` and every class it uses into `java/app.js`; a Web Worker calls it | The page was run end to end in Chrome (desktop and phone-sized screen) through the JVM bridge, which calls the same `WebApi` methods; the TeaVM translation itself runs in GitHub Actions (`mvn package`) |
| Android | Gradle `sourceSets` include `src/main/java`; data as assets | Sources compiled against the Android class library; signed debug APK built with the SDK tools; the Gradle APK is built in GitHub Actions |

**Contract between modules.** `WebApi` methods take and return text only (settings text, CSV text, JSON). The web page
and the development server therefore use the same calls, and `sameInputGivesIdenticalJson` checks that a result is
reproducible.

**Continuous integration.** `.github/workflows/build.yml` runs on every push and pull request: tests and coverage,
TeaVM build, deployment to GitHub Pages, and the Android APK. A failing test stops the web build.

## 3. Result validation (rubric item)

| Check | Reference | Result |
|-----------------|---------------------|--------------------------------|
| Runoff depth, Tc, unit hydrograph, orifice width, storage | Hand calculation (AST02, Section 3.3) | Agree to the reported decimals |
| Curve number runoff, unit hydrograph ordinates, Kirpich | Lab library `civiltech-core` | Agree to 1e-9 (ordinates identical) |
| Routing | Analytic linear reservoir, O(t) = I (1 − e^(−t/K)) | Within 0.2% of the inflow |
| Mass balance | Inflow volume = outflow volume + water left | Error 0.000000 m³ on 21,144 m³ (default design) |
| Lookup table accuracy | Routed outflow against the rating curve at the routed stage | Largest difference 0.015% of the inflow peak |
| Storage | Ideal outlet lower bound (sequent-peak running sum) | 2,574 m³ ≥ 437 m³; ratio 5.9 for the two-stage outlet and 3.4 for a single orifice, because an orifice releases less than the allowed peak until the pond is full |
| Storage | TR-55 shortcut (USDA SCS, 1986, Chapter 6) | 3,776 m³, 1.47 x routed. TR-55 assumes a 24-hour design storm and warns of errors up to 25%; the 96-hour cyclone spreads runoff over several peaks, so a large difference is expected. Reported as a comparison, not a pass or fail test |
| Rainfall input | Lab CSV `rainfall_fengal_2024.csv` | Reproduced for all 96 hours within 0.001 mm |
| Physical behaviour | Expected trends | Development: runoff 74.8 → 88.8 mm, peak 0.357 → 0.443 m³/s, Tc 37.5 → 18.0 min; soil D gives more runoff than soil A; deeper ponds need less land (chart) |

**Design results for the three ready-made sites (ERA5 Fengal at each site, soil C, 40% roofs, 25% paving, two-stage
outlet).**

| Site (8 x 8 cells, 23.81 ha) | Relief | Storm | Peak before / after / with pond (m³/s) | Storage | Land taken |
|--------------------------|----|-----|---------------------|-----|---------|
| West fringe cropland (12.9385 N, 79.1354 E) | 4.2 m | 115.3 mm | 0.357 / 0.443 / 0.351 | 2,574 m³ | 2,341 m² (1.0%) |
| North-west cropland (12.9485 N, 79.1532 E) | 6.5 m | 116.5 mm | 0.383 / 0.465 / 0.383 | 2,602 m³ | 2,316 m² (1.0%) |
| East cropland (12.9051 N, 79.2799 E) | 10.8 m | 134.6 mm | 0.578 / 0.658 / 0.578 | 2,942 m³ | 2,578 m² (1.1%) |

**Wetter and drier storms through the default pond.**

| Storm | Rain | Before | After, no pond | Leaving pond | Peak level | Rule met |
|-------------|------|-----|---------|--------|-------|----------------------|
| 0.50 x (design, small) | 57.6 mm | 0.115 | 0.183 | 0.115 | 0.82 m | yes |
| 0.75 x | 86.4 mm | 0.224 | 0.309 | 0.260 | 1.13 m | no (not a design storm) |
| 1.00 x (design) | 115.3 mm | 0.357 | 0.443 | 0.351 | 1.47 m | yes |
| 1.25 x | 144.1 mm | 0.503 | 0.583 | 0.564 | 1.58 m | spillway flows, bank not overtopped |
| 1.50 x | 172.9 mm | 0.655 | 0.727 | 0.723 | 1.62 m | spillway flows, bank not overtopped |

A two-stage outlet matches the pre-development peak at exactly two storms. Between them (0.75 x) the release is 16%
above the pre-development peak; a third orifice would be needed to control that storm as well. Above the design storm
the spillway works as intended and the water stays at least 0.18 m below the bank.

## 4. Improvements made (rubric item)

Each change below was found by a test, a check in the app or a review, and is backed by numbers.

| No. | Problem found | How it was found | Change | Evidence after the change |
|---|----------------------|-------------|-----------------|-----------------|
| 1 | The orifice rating switched from weir to orifice flow at half the opening height, where the orifice formula gives almost zero; the rating curve dropped suddenly | The routing table check reported a 2.1% mismatch between routed outflow and the rating | Switch only once the opening is full (h ≥ d), then take the smaller of the two equations | Mismatch 0.015%; new test `ratingCurvesAreContinuousAndNeverFall` checks 30,001 points |
| 2 | A single orifice sized for the design storm released 0.170 m³/s in the half-size storm, 48% above its pre-development peak of 0.115 m³/s | Wetter and drier storm table | Two-stage outlet with a search for the best height of the second orifice | 0.115 m³/s in the small storm (rule met); storage 1,471 → 2,574 m³, the price of controlling two storms |
| 3 | One rainfall series from the catchment centre was used for every site | Data review | Bilinear interpolation of the ERA5 grid at each site | Default site 115.3 mm instead of 126.9 mm; test proves the method reproduces the lab CSV |
| 4 | The TR-55 shortcut, planned as the validation, does not fit a 96-hour storm | Validation review | Added an independent lower bound valid for any storm; TR-55 kept as a labelled comparison | Bound 437 m³ ≤ routed 2,574 m³ in every run; tested against an analytic triangle |
| 5 | The "rule met" test used a tolerance of 1e-9, so a peak equal to the limit after the 0.01 m width search showed "no" | Scenario table showed "no" for 0.115 against 0.115 | Tolerance of 0.1% (stated in `ScenarioCheck.TOLERANCE`) | Small storm shows "yes" |
| 6 | The page asked for presets before the engine had loaded, giving "Cannot read properties of null" | Browser test with Playwright | All calls in the Web Worker wait for the loading promise | Page loads cleanly; no console errors |
| 7 | `String.format` and `Math.round` behave differently under TeaVM | Lab notes on its patched TeaVM classes | Own `Fmt.fixed` that rounds only non-negative values | One rounding rule on every platform; tested in `FmtTest` |
| 8 | Axis labels overlapped in the zoomed hydrograph; section labels overlapped when levels were close | Screenshots of the demonstration | Ticks every 2 or 24 hours; labels pushed apart | Clean charts and drawing in the demonstration video |

## 5. Limitations that remain

- Terrain from a 60 m surface model; no survey; post-development drainage network not modelled.
- ERA5 hourly rainfall, spread evenly within each hour; short bursts are smoothed.
- Curve numbers for average moisture; soil group chosen by the user.
- The pond receives the whole site's runoff and starts empty.
- The TeaVM build and the Gradle APK run in GitHub Actions; this report's local checks used the JVM bridge and the
  Android SDK tools instead.
