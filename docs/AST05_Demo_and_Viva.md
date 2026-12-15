---
title: "AST05: Final demonstration and viva"
subtitle: "PondWise: detention pond sizing for a new housing layout (problem P018)"
---

| Assessment | AST05, due 15 April 2027, 20 marks |
|-----------------|-----------------------------------------------------|
| Rubric items | Demonstration and viva, Practical usefulness, Product functionality, Technical accuracy (5 marks each) |
| Recorded demonstration | `docs/demo/PondWise_demo.mp4` (1920 x 1080, 97 s, captions on screen) |

## 1. Live demonstration script (8 minutes)

Prepare before the session: the GitHub Pages link open on the projector; the Android app installed on one phone; the
console program ready in a terminal; `docs/demo/PondWise_demo.mp4` as a fallback if the network fails.

| Time | Who | Action on screen | What to say (key points) |
|---|---|---------------------------|--------------------------------------|
| 0:00 | M1 | Title of the page | P018: new housing must not raise the peak flow. Users: developers and approving engineers. Real open data |
| 0:45 | M2 | Tap the map; show a preset; move the size slider | Land cover from ESA WorldCover, shading from the Copernicus DEM; the lowest cell is the outlet |
| 1:30 | M2 | Layout 40% roofs, 25% paving; soil C; storm panel | Storm is ERA5 Cyclone Fengal at the site; CSV upload for a design storm |
| 2:00 | M3 | Press Design; read the verdict and key numbers | 2,574 m³, floor 52.4 x 26.2 m, peak 0.443 → 0.351 m³/s (allowed 0.357) |
| 2:45 | M3 | Hydrograph, Zoom to peak; water level chart | The pond delays and flattens the peak; the low orifice works first, the upper one from 0.82 m |
| 3:30 | M4 | Drawing and 3D view; rotate | Top of bank 63.2 x 37.0 m, 1.0% of the site; levels in the section |
| 4:00 | M3 | Storms table; switch to a single orifice and redesign | Single orifice fails the small storm (0.170 against 0.115 m³/s); that is why two stages |
| 5:00 | M5 | Validation panel | Mass balance exact; lower bound 437 m³; TR-55 comparison and why it differs |
| 5:45 | M4 | Android app: same site, Design, Share summary | Same Java classes compiled for Android; works without internet |
| 6:30 | M5 | Terminal: `bash tools/verify-local.sh` (or the GitHub Actions page) | 51 tests pass, 91% line coverage |
| 7:15 | M1 | Limitations and next steps | Survey data, IMD design storms, three-stage outlet, drainage network |

## 2. Practical usefulness (rubric item)

- **Early land planning.** A developer sees within seconds how much land (here about 1% of the site) and depth the pond
  needs, before paying for detailed design.
- **Checking a submission.** An approving engineer can enter the layout of a submitted plan and compare the pond and
  outlet with the proposal; the downloadable settings file makes the check repeatable.
- **Options.** The depth chart shows the trade-off between land and excavation depth; the storm factor shows how much
  margin the design has; the soil group shows sensitivity to site investigation.
- **Teaching.** Students see the effect of roofs and roads on a real catchment, with every equation shown.
- **Limits stated in the app**, so results are not mistaken for a final design.

## 3. Product functionality checklist (rubric item)

| Function | Demonstrated by |
|--------------------------------------|--------------------------------|
| Choose any site on real data, three presets, size 3 to 30 cells | Map tap, preset buttons, slider |
| Layout, soil, outlet type, pond rules, storm factor, CSV upload | Input panel |
| Smallest pond and two-stage outlet | Verdict, key numbers, outlet sizes |
| Hydrographs, water level, drawing, 3D view | Results section |
| Wetter and drier storms, stage-storage-discharge table, land-depth chart | Tables and chart |
| Self-checks in every run | Validation section |
| CSV, JSON and settings download; printable report | Buttons under the results |
| Phone use: installable page and native Android app | Phone demonstration |
| Errors explained in plain words | Enter roofs 70% and paving 40%: "roofs and paving must be at least 0% and together at most 95%" |

## 4. Technical accuracy (rubric item)

Numbers to quote, all from the default site (row 80, column 6, 8 x 8 cells), and how each was checked:

| Quantity | Value | Checked by |
|------------------|-----------------------------|-----------------------|
| Storm at the site | 115.3 mm in 96 h, wettest hour 8.95 mm | ERA5 method reproduces the lab CSV |
| Runoff before / after | 74.8 / 88.8 mm | Hand calculation (AST02) |
| Tc before / after | 37.5 / 18.0 min | Hand calculation |
| Peak before / after / with pond | 0.357 / 0.443 / 0.351 m³/s | Rule check; routing tests |
| Storage, land taken | 2,574 m³; 2,341 m² | Storage formula by hand; Simpson test |
| Outlet | Low 335 x 150 mm at the floor; upper 639 x 150 mm at 0.82 m; spillway 5 m at 1.50 m | Orifice width by hand |
| Mass balance | 21,144 m³ in = 21,143 m³ out + 0.3 m³ left | Automatic check |

## 5. Viva questions with model answers

1. **Why does development increase the peak?** Sealed surfaces have a higher curve number (98 against 85 for cropland on
   soil C), so more rain becomes runoff (88.8 against 74.8 mm), and smooth surfaces shorten the time of concentration
   (18 against 37.5 min), so the runoff arrives together.
2. **What is the curve number?** An index from 0 to 100 for how much of the rain runs off, from land cover and soil group
   (TR-55 tables). S = 25400/CN − 254 mm is the potential retention.
3. **Why compute runoff per surface instead of one average CN?** A composite CN under-predicts runoff from sealed areas
   in small storms, because the average Ia is too large for the roofs.
4. **What does the unit hydrograph do?** It spreads 1 mm of excess rain over time as flow at the outlet; real storms are
   built by adding scaled, shifted copies (convolution).
5. **Why is the unit hydrograph rescaled?** The tabulated curve, read at our time step, holds slightly more or less than
   1 mm (factor 1.0009 here); rescaling makes runoff volume exact.
6. **How was the time step chosen?** NEH 630 recommends D about 0.2 Tp, which equals 0.133 Tc; we take the largest of
   5, 4, 3, 2 or 1 min not above that (2 min here).
7. **Explain the modified Puls method.** Continuity over a step, (I1 + I2) + (2S1/Δt − O1) = 2S2/Δt + O2. The left side is
   known; the right side rises with the water level, so we find the level from a table and get S2 and O2.
8. **How do you know the routing is right?** Mass balance is exact; it matches the analytic linear reservoir within
   0.2%; the outflow peak lies on the falling limb of the inflow, as level-pool theory requires.
9. **Why bisection?** The peak level falls steadily as the pond gets bigger, so the smallest pond is where the level just
   reaches the crest; bisection finds it to 0.01 m with a known number of steps.
10. **Why is the orifice sized at the crest?** At the crest it releases exactly the allowed peak; any lower level releases
    less, so if the water stays below the crest the rule is met.
11. **Why two stages?** One orifice sized for the design storm lets a smaller storm out faster than that storm's own
    pre-development peak (0.170 against 0.115 m³/s). A low orifice for the small storm plus a higher one fixes it.
12. **How is the height of the upper orifice chosen?** We try 13 heights; for each we size both orifices and find the
    floor width needed for each storm; we keep the height with the smallest required width (0.82 m).
13. **Why does the 0.75 x storm fail?** Two stages match exactly two storms; between them the release is higher than
    the pre-development peak. A third stage or a shaped weir would control a continuous range.
14. **What is the lower bound check?** The storage an ideal outlet would need if it released the full allowed peak
    whenever water is stored. No real outlet can need less; ours needs 5.9 times more because an orifice releases less
    until the pond is full.
15. **Why does TR-55 give 3,776 m³?** Its curve was made for 24-hour design storms; Fengal lasted 96 hours with several
    peaks. TR-55 itself warns of errors up to 25% in its own range, so it is a comparison only.
16. **What are the weaknesses of the data?** The DEM is a surface model at 60 m; ERA5 is 0.25° and hourly; WorldCover is
    resampled from 10 m. We chose open cropland sites, show the limitations and allow overrides.
17. **How is the same Java code used on the web?** TeaVM translates `WebApi` and everything it uses into JavaScript; the
    page runs it in a Web Worker.
18. **And on Android?** Gradle's `sourceSets` add `src/main/java` to the app, so the app compiles the same files.
19. **Which OOP features matter most?** The `Outlet` interface: the router works with any outlet, and `CompositeOutlet`
    combines them. Immutable value classes and a checked exception for bad input.
20. **How are inputs validated?** Every setting has a range; files are checked for size and values; errors are returned
    as plain messages, never as crashes.
21. **What does 91% line coverage mean?** 91% of the core's executable lines ran during the tests. Coverage shows what was
    run, not that it is correct; the oracles and analytic tests show correctness.
22. **Why avoid `String.format`?** TeaVM's version differs from the JVM's; our own formatter gives the same text
    everywhere.
23. **What would you add with more time?** Design storms from IMD rainfall frequency analysis (for example Das et al.,
    2022), a site survey import, a three-stage outlet, pipe networks inside the layout.
24. **Who would use this and how?** Developers for early land planning; approving engineers for checks; both must still
    follow local rules and survey data.
25. **What did each member do?** See the role table in AST01 and the commit history.

## References

- Das, A.K., Srivastava, P. and Yadav, B.P. (2022). Isopluvial analysis and Intensity Duration Frequency (IDF) curves for different cities in India. *Mausam*, 73(4), 887-898. doi:10.54302/mausam.v73i4.3530.
- USDA NRCS (2007). *National Engineering Handbook, Part 630 Hydrology, Chapter 16: Hydrographs*.
- USDA SCS (1986). *Urban Hydrology for Small Watersheds*, Technical Release 55, 2nd edition.
