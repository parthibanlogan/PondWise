---
title: "AST02: Methodology, data and system design"
subtitle: "PondWise: detention pond sizing for a new housing layout (problem P018)"
---

| Assessment | AST02, due 02 February 2027, 20 marks |
|------------|----------------------------------------------------------|
| Rubric items | Algorithm design, Data quality and sources, Method selection, System architecture (5 marks each) |

## 1. Method selection (rubric item)

Each step of the calculation had at least two candidate methods. We chose the one that fits a site of 3 ha to 340 ha,
works with hourly open data, and can be checked.

| Step | Options considered | Chosen | Reason |
|-----|----------------|----------------|---------------------------------|
| Runoff depth | Runoff coefficient (rational method); SCS curve number | **SCS curve number**, per surface | Uses land cover and soil group directly; standard tables (TR-55, 1986); gives a volume, which pond sizing needs. Computing each surface separately avoids the error of one composite CN for sealed areas (TR-55, Chapter 2) |
| Hydrograph | Rational method (peak only); SCS triangular; SCS curvilinear unit hydrograph | **SCS curvilinear unit hydrograph** (NEH 630, Ch. 16, Table 16-1) | A pond needs the whole hydrograph, not only the peak; the same method is used in the lab library, so results can be compared |
| Time of concentration | NRCS velocity method; Kirpich | **Kirpich** with surface factors; user may override | Needs only flow length and slope, which the grid provides; developed on small rural catchments of 0.4 ha to 45 ha (the course library cites Kirpich, 1940), which matches our site sizes |
| Storage estimate | TR-55 shortcut (Chapter 6); level-pool routing | **Storage-indication (modified Puls) routing**; TR-55 kept as a comparison | TR-55 states its shortcut should not be used for final design when a 25% storage error cannot be tolerated, and it assumes 24-hour design storms; routing works for any storm and any outlet |
| Pond sizing | Trial and error by hand; closed form; numerical search | **Bisection on floor width** | Peak stage falls steadily as the pond gets bigger, so bisection always converges and its tolerance is known |
| Outlet | One orifice; two-stage outlet; vertical slot | **Two-stage outlet** (single orifice available for comparison) | A single orifice sized for the design storm lets a smaller storm out faster than that storm's pre-development peak (Section 5 of AST04 shows +48%); a second, higher orifice fixes it |
| Rainfall | Design storm from a regional rainfall atlas; real storm | **Real storm (ERA5, Cyclone Fengal)** at the site, with a scale factor and CSV upload | Open, documented data available in the lab dataset; the user can upload a design storm from the India Meteorological Department or a local rainfall analysis |

## 2. Data quality and sources (rubric item)

| Data | Source and licence | Resolution | What we checked (automated tests) | Known limits |
|---|----------------------|----------|--------------------|--------------|
| Elevation | Copernicus GLO-30 DEM, from the lab file `vellore_hills_grid.json` (© DLR e.V. 2010-2014 and © Airbus Defence and Space GmbH 2014-2018, provided under COPERNICUS by the EU and ESA) | 2 arc-seconds, about 60.2 m x 61.8 m cells, 226 rows x 307 columns | Shape 226 x 307; no missing value; range 166.2 m to 549.5 m as documented | A surface model: includes trees and roofs; vertical datum EGM2008 |
| Land cover | ESA WorldCover 10 m 2021 v200 (Zanaga et al., 2022), CC BY 4.0, resampled in the lab file | Same grid | Every code is a WorldCover class; shares of each site add up to 1 | Resampled from 10 m; one class per cell |
| Rainfall | ERA5 hourly total precipitation (Hersbach et al., 2020), lab file `era5_precip_grid.json`, 16 Nov to 16 Dec 2024 | 0.25° grid, hourly | Interpolating the grid to the lab catchment centre reproduces the lab CSV `rainfall_fengal_2024.csv` for all 96 hours within 0.001 mm; total 126.87 mm | Reanalysis smooths local extremes; hourly totals only |
| Curve numbers | TR-55 Tables 2-2a to 2-2c (USDA SCS, 1986); identical to the lab library | n/a | A test compares PondWise with the lab library for CN 30 to 98 and rain 0 mm to 300 mm | Antecedent runoff condition II; soil group chosen by the user |

**Rainfall at the site.** ERA5 values are interpolated bilinearly between the four grid points around the site
centre. For the default site this gives 115.3 mm, compared with 126.9 mm at the catchment centre used by the lab CSV;
using the site's own rainfall is more faithful than reusing one series everywhere.

**Validation of inputs at run time.** Every setting is read through `Settings.number(key, default, min, max)`; a value
outside its range stops the run with a message such as *"'activeDepth' must be between 0.5 and 3.0, got 9.0"*.
Rainfall must be zero or positive; a grid with the wrong number of values is rejected.

## 3. Algorithm design (rubric item)

![Calculation flow](figures/flowchart.png){width=80%}

### 3.1 Equations

| Step | Equation (SI units) |
|---------------|-------------------------------------------------------|
| Retention and runoff | S = 25400/CN − 254 (mm); Ia = 0.2 S; Q = (P − Ia)² / (P − Ia + S) for P > Ia, else 0 (P, Q cumulative, mm) |
| Time of concentration | Tc (min) = 0.0195 L^0.77 S^−0.385 x k; k = 2.0 vegetated, 1.0 bare, 0.4 sealed (Chow et al., 1988), mixed by area; S at least 0.005; Tc at least 0.1 h |
| Unit hydrograph | Tp = D/2 + 0.6 Tc; qp = 0.208 A / Tp (m³/s per mm, A in km², times in h); q/qp from NEH 630 Table 16-1; rescaled to hold exactly 1 mm |
| Model step | D = 0.2 Tp, which with Tp = D/2 + 0.6 Tc gives D = 0.133 Tc (NEH 630, Ch. 16, Appendix 16A); we take the largest of 5, 4, 3, 2 or 1 min not above 0.133 Tc |
| Pond storage | V(h) = L W h + (L + W) z h² + (4/3) z² h³ (exact for a rectangular floor and side slope z:1) |
| Orifice (b wide, d high) | Weir flow Cd (2/3) √(2g) b h^1.5 while h ≤ d; then the smaller of that and Cd b d √(2g (h − d/2)) |
| Spillway | Q = C L H^1.5, with C = (2/3)^1.5 √g = 1.705 for critical depth on a broad crest (1.70 used) |
| Routing | (I1 + I2) + (2 S1/Δt − O1) = 2 S2/Δt + O2 |
| Lower bound | S(t) = max(0, S(t − Δt) + (Iavg − Qa) Δt); minimum storage = largest S(t) |

### 3.2 Pseudocode

```
design(input):
    site      = analyse(grid, window)                  # area, land cover, outlet, L, S
    pre, post = conditions(site, soil, layout)         # surfaces with CN and Kirpich factor
    storm     = era5.seriesAt(site.centre) x factor    # or uploaded CSV
    D         = chooseStep(min(Tc_pre, Tc_post))       # 5, 4, 3, 2 or 1 min
    rain      = storm.disaggregate(60 / D)
    Qpre      = convolve(excess(pre, rain),  UH(pre, D))
    Qpost     = convolve(excess(post, rain), UH(post, D))
    Qa        = ratio x peak(Qpre)
    if twoStage:
        best = none
        for h1 in 13 heights between d and crest - d - 0.05:
            low, upper = orificesFor(h1)               # low passes Qa_small at h1; total = Qa at crest
            W1 = minWidth(Qpost_small, outlet, limit = h1)
            W2 = minWidth(Qpost,       outlet, limit = crest)
            keep the h1 with the smallest max(W1, W2)
    else:
        orifice width b = Qa / unitDischarge(crest)
        W = minWidth(Qpost, outlet, limit = crest)
    route the storms, run the checks, write the report

minWidth(inflow, outlet, limit):                       # bisection
    if passes(0.5 m): return 0.5
    hi = 4; while not passes(hi): lo = hi; hi = 2 hi   # bracket (fails above 2000 m)
    while hi - lo > 0.01 m: mid = (lo + hi) / 2; if passes(mid) hi = mid else lo = mid
    return hi

route(inflow, pond, outlet):                           # modified Puls
    table N(h) = 2 S(h)/dt + O(h) for h = 0, 0.002, 0.004 ... m   (rises with h)
    for each step: rhs = I1 + I2 + 2 S1/dt - O1
        h2 = interpolate(N, rhs);  S2 = S(h2);  O2 = rhs - 2 S2/dt    # continuity exact
```

**Why the search is safe.** A larger floor holds more water at every stage, so for the same inflow the peak stage can
only fall as W grows. The test `singleStageMeetsTheRuleWithTheSmallestPond` confirms that a floor 0.02 m narrower than
the answer overflows the crest.

**Cost.** One routing of the 96-hour storm at a 2-minute step plus a 48-hour tail is about 4,400 steps. One width
search needs about 15 to 20 routings; the two-stage design repeats two searches for each of 13 heights. The whole design takes 0.3 s on a laptop JVM (measured with
the console program).

### 3.3 Worked example (default site), by hand and by program

Site 23.81 ha, cropland, soil group C, storm 115.3 mm.

| Quantity | Hand calculation | PondWise |
|------------------------------|---------------------------------|--------|
| Pre-development CN 85: S, Ia | 25400/85 − 254 = 44.82 mm; 8.96 mm | |
| Pre-development runoff | (115.3 − 8.96)² / (115.3 − 8.96 + 44.82) = 74.8 mm | 74.8 mm |
| Roofs and paving (CN 98, 65%) | S = 5.18, Ia = 1.04, Q = 109.3 mm | |
| Lawns (CN 74, 35%) | S = 89.24, Ia = 17.85, Q = 50.9 mm | |
| Post-development runoff | 0.65 x 109.3 + 0.35 x 50.9 = 88.85 mm | 88.8 mm |
| Tc before (L = 591.8 m, S = 0.0063, k = 2.0) | 0.0195 x 591.8^0.77 x 0.0063^−0.385 x 2.0 = 37.4 min | 37.5 min |
| Tc after (k = 0.65 x 0.4 + 0.35 x 2.0 = 0.96) | 18.0 min | 18.0 min |
| Unit hydrograph after (D = 2 min) | Tp = 0.0167 + 0.6 x 0.300 = 0.197 h; qp = 0.208 x 0.2381 / 0.197 = 0.252 m³/s per mm | 0.197 h; 0.2517 |
| Low orifice width (small-storm limit 0.115 m³/s at h1 = 0.821 m) | unit flow = 0.6 x 0.15 x 4.429 x √(0.821 − 0.075) = 0.344 m²/s; b = 0.115 / 0.344 = 0.334 m | 0.335 m |
| Storage at peak level 1.472 m (L = 52.44, W = 26.22, z = 3) | 2024 + 511 + 38 = 2574 m³ | 2574 m³ |

## 4. System architecture (rubric item)

![System architecture](figures/architecture.png){width=58%}

**Layers.** Data readers (`app.data`) → domain model (`app.site`, `app.hydrology`, `app.pond`) → design and checks
(`app.design`, with `PondWiseEngine` as the single entry point) → text interfaces (`WebApi` returns JSON;
`ConsoleApp` prints a report). The core has no external libraries and compiles for Java 11, so the same source files
run on the JVM, in the browser after TeaVM translation, and on Android.

![Main classes (simplified)](figures/classes.png){width=95%}

**Platform decisions.**

| Decision | Reason |
|-----------------------------|-----------------------------------------|
| The page calls Java through a Web Worker | The design takes up to about a second in a phone browser; the page stays responsive |
| All numbers formatted by our `Fmt` class, not `String.format` | Identical text on JVM, TeaVM and Android (the lab had to patch TeaVM's `Math.round` and `Formatter`; we only round non-negative values, where all platforms agree) |
| Settings as `key = value` text | Same input on all three front ends; the web page can download it and the console program can read it |
| Android app uses the same sources through Gradle `sourceSets` | No copy of the calculation can drift from the tested one |
| JVM development server (`tools/DevServer.java`) | The web page can be tested without TeaVM or internet |

**Input contract (settings).**

| Key | Default | Range | Meaning |
|----------------------|--------|----------------|------------------------|
| `row`, `col`, `size` | 80, 6, 8 | inside the grid; size 3 to 30 | Top-left cell and size of the site |
| `soil` | C | A to D | Hydrologic soil group |
| `roofPercent`, `pavedPercent` | 40, 25 | 0 to 95, sum at most 95 | Layout (rest is lawns and parks) |
| `outlet` | twoStage | twoStage, single | Outlet type |
| `smallStormFactor` | 0.5 | 0.2 to 0.9 | Small storm controlled by a two-stage outlet |
| `rainFactor` | 1.0 | 0.25 to 3 | Scales the design storm |
| `allowableRatio` | 1.0 | 0.3 to 1.5 | Allowed peak / pre-development peak |
| `activeDepth` | 1.5 m | 0.5 to 3 | Floor to spillway crest |
| `sideSlope`, `lengthToWidth` | 3, 2 | 0 to 6; 1 to 5 | Pond shape |
| `orificeHeight`, `orificeCd` | 0.15 m, 0.60 | 0.05 to 0.6; 0.5 to 0.8 | Orifice opening |
| `spillwayLength`, `spillwayC`, `freeboard` | 5 m, 1.70, 0.3 m | 1 to 50; 1.3 to 1.75; 0.15 to 1 | Spillway and bank |
| `tcPreMinutes`, `tcPostMinutes` | 0 | 0 to 600 | Override Kirpich (0 = use Kirpich) |

## References

- Chow, V.T., Maidment, D.R. and Mays, L.W. (1988). *Applied Hydrology*. McGraw-Hill. (Kirpich adjustment factors as tabulated by LMNO Engineering, lmnoeng.com/Hydrology/TimeConc.php.)
- Hersbach, H. et al. (2020). The ERA5 global reanalysis. *Quarterly Journal of the Royal Meteorological Society*, 146, 1999-2049.
- Kirpich, Z.P. (1940). Time of concentration of small agricultural watersheds. *Civil Engineering*, 10(6), 362.
- New York State Department of Environmental Conservation. *Stormwater Management Design Manual*, Appendix B, Eq. 2.1.16 (polynomial form of TR-55 Figure 6-1 for Type II and III storms).
- USDA NRCS (2007). *National Engineering Handbook, Part 630 Hydrology, Chapter 16: Hydrographs*.
- USDA SCS (1986). *Urban Hydrology for Small Watersheds*, Technical Release 55, 2nd edition.
- Zanaga, D. et al. (2022). ESA WorldCover 10 m 2021 v200. doi:10.5281/zenodo.7254221.
