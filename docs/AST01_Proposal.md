---
title: "AST01: Problem identification and proposal"
subtitle: "PondWise: detention pond sizing for a new housing layout (problem P018)"
---

| Course | BACSE102 Problem Solving using Java (lab only), Winter Semester 2026-27 |
|---------|-------------------------------------------------------------|
| Assessment | AST01, due 05 January 2027, 20 marks |
| Problem | P018 "Detention pond sizing" (Advanced), VIT Civil Engineering Innovation Lab problem bank |
| Team | Exemplar team of five (replace with your names, register numbers and GitHub user names) |

## 1. Problem relevance (rubric item, 5 marks)

**The problem in one sentence.** When fields are replaced by roofs and roads, a storm produces more runoff and the
runoff arrives sooner, so the peak flow leaving the site rises; a detention pond stores part of that water and
releases it through a small outlet so that the peak does not rise. P018 asks: *how large must the pond of a new housing
layout be?*

**Who needs the answer.**

| User | Decision the tool supports |
|---------------------------|-------------------------------------------|
| Developer or site engineer | How much land to set aside for the pond, how deep to dig it, what outlet to build |
| Approving authority (municipal or planning engineer) | Whether a submitted layout keeps the post-development peak at or below the pre-development peak |
| Students and teachers | How land cover, soil and storm shape change runoff, seen on real data |

**Why it matters here.** The lab's own data show the effect. For an 8 x 8 cell (23.8 ha) cropland site at
12.9385 N, 79.1354 E on the lab grid, the preliminary run of our method for the Cyclone Fengal storm (ERA5, 115.3 mm in
96 hours at the site) gives:

| Quantity | Before development | After development (65% roofs and paving) | Change |
|----------------------|--------------|---------------------------|--------|
| Runoff depth | 74.8 mm | 88.8 mm | +19% |
| Time of concentration | 37.5 min | 18.0 min | about half |
| Peak flow at the site outlet | 0.357 m³/s | 0.443 m³/s | +24% |

Without a pond the development would raise the peak by about a quarter during a real storm that the region
experienced in 2024. These are our own preliminary numbers; AST02 to AST04 explain and check how they are computed.

**Why a Java tool.** The calculation needs many repeated steps (rainfall at a 2-minute step for 96 hours, routing
through a pond, and a search for the smallest pond), which is tedious and error-prone by hand or in a spreadsheet. A
tested Java core can run the same calculation in a web page and on an Android phone, so engineers can try options on
site.

## 2. Objectives and scope (rubric item, 5 marks)

**Aim.** Build PondWise, a web and Android application that sizes the smallest detention pond and outlet that keep the
peak outflow of a new housing layout at or below the pre-development peak, using open data.

**Objectives (specific and measurable).**

| No. | Objective | Measure of success | Due |
|---|--------------------------------|----------------------------------|---|
| O1 | Read the lab terrain grid (DEM and land cover) and ERA5 rainfall, and describe any square site on the grid | Area, land-cover shares, flow length and slope reported for any site; ERA5 at the lab catchment centre reproduces the lab CSV within 0.001 mm | AST02 |
| O2 | Compute pre- and post-development runoff hydrographs (SCS curve number, SCS unit hydrograph) | Hand calculation and lab library agree to 1e-9; volume of the hydrograph equals runoff depth x area | AST03 |
| O3 | Route the post-development hydrograph through a pond with an orifice and a spillway (modified Puls) | Mass balance error below one part per million; matches the analytic linear-reservoir solution within 0.2% | AST03 |
| O4 | Find the smallest pond and outlet that meet the rule, for one storm (single orifice) and for two storms (two-stage outlet) | Routed peak at most the allowed peak; smallest floor width within 0.01 m | AST03 |
| O5 | Validate and test the whole chain | At least 40 automated tests, line coverage above 80%, independent checks reported in the app | AST04 |
| O6 | Deliver a web app (GitHub Pages) and an Android app from the same Java core, with a recorded demonstration | Both run the same calculation; demo shows the full workflow in under 8 minutes | AST05 |

**In scope.** Square sites on the lab grid (3 x 3 to 30 x 30 cells, about 3 ha to 340 ha); hydrologic soil groups A to D;
layouts described by roof and paving shares; ERA5 Fengal storm at the site or an uploaded hourly CSV; trapezoidal pond,
rectangular orifices, broad-crested spillway; single and two-stage outlets; checks with wetter and drier storms.

**Out of scope (stated so that results are read correctly).** Pipe networks inside the development; water quality;
infiltration ponds; groundwater; structural design of the outlet; sediment; legal approval. Final design always needs a
site survey and the approving authority's rules.

## 3. Proposed solution (rubric item, 5 marks)

**Method (details in AST02).**

1. **Site** from the lab grid: about 60 m cells with Copernicus GLO-30 elevation and ESA WorldCover 2021 land cover.
2. **Storm**: ERA5 hourly rainfall of Cyclone Fengal (29 November to 3 December 2024), interpolated to the site.
3. **Runoff depth**: SCS curve number (USDA SCS, 1986), computed surface by surface.
4. **Timing**: Kirpich time of concentration with surface adjustment factors.
5. **Hydrograph**: SCS dimensionless unit hydrograph (USDA NRCS, 2007).
6. **Routing**: storage-indication (modified Puls) level-pool routing.
7. **Sizing**: bisection search for the smallest pond; a two-stage outlet so that a small storm is also controlled.
8. **Checks**: mass balance, an independent lower bound on storage, the TR-55 shortcut, wetter and drier storms.

**Architecture.** One Java core (no external libraries) used by three front ends:

![System architecture: one Java core, three front ends](figures/architecture.png){width=58%}

**Deliverables.** Java core with tests; web app on GitHub Pages (works offline as an installable page); native Android
app built by GitHub Actions; documentation for AST01 to AST05; a recorded demonstration.

**What makes it different from a spreadsheet.** Real terrain, land-cover and rainfall data for any site the user taps;
a full hydrograph instead of a single peak formula; an automatic search for the smallest pond; and built-in checks that
show whether the answer can be trusted.

## 4. Team plan and roles (rubric item, 5 marks)

**Roles.** Every member writes Java code and tests; each also owns one area.

| Member | Role | Owns | Java packages |
|---|-----------------|---------------------------------|------------------|
| M1 | Team lead and integration | Repository, GitHub Actions, weekly plan, `PondWiseEngine`, `WebApi` | `app`, `app.design` |
| M2 | Hydrology | Curve numbers, Kirpich, unit hydrograph, data readers | `app.hydrology`, `app.data` |
| M3 | Pond and outlet design | Pond geometry, outlets, routing, sizing search | `app.pond`, `PondDesigner` |
| M4 | User interface and Android | Web page, charts, 3D view, Android app | `web/`, `android/` |
| M5 | Testing and documentation | Test plan, validation cases, reports, demo video | `src/test`, `docs/` |

**Working method.** One GitHub repository; a branch per feature; pull requests reviewed by one other member; the
workflow must pass (tests and build) before merging; one stand-up of 15 minutes per lab session; decisions recorded in
the repository's issues.

**Schedule (week 1 starts on Monday 22 December 2026; the five due dates are fixed by the course).**

| Work package (week) | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 | 9 | 10 | 11 | 12 | 13 | 14 | 15 | 16 | 17 |
|-------------------------------------------------|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Problem study, data check, proposal | X | X | X | | | | | | | | | | | | | | |
| **AST01 due 05 Jan 2027** | | | X | | | | | | | | | | | | | | |
| Method selection, algorithms, design | | | X | X | X | X | X | | | | | | | | | | |
| **AST02 due 02 Feb 2027** | | | | | | | X | | | | | | | | | | |
| Java core, web and Android prototype | | | | | | X | X | X | X | X | | | | | | | |
| **AST03 due 25 Feb 2027** | | | | | | | | | | X | | | | | | | |
| Integration, tests, validation, fixes | | | | | | | | | | X | X | X | X | X | | | |
| **AST04 due 25 Mar 2027** | | | | | | | | | | | | | | X | | | |
| Polish, user testing, demo, viva practice | | | | | | | | | | | | | | X | X | X | X |
| **AST05 due 15 Apr 2027** | | | | | | | | | | | | | | | | | X |

**Risks and how we handle them.**

| Risk | Effect | Mitigation |
|---------------------|-------------------|------------------------------|
| The terrain model includes trees and roofs (surface model) | Slope and flow length may be wrong on built or wooded sites | Presets on open cropland; Tc can be overridden; limitation stated in the app |
| ERA5 smooths local downpours | Peaks may be underestimated | Storm factor and CSV upload let users test wetter storms; stated as a limitation |
| TeaVM does not support every Java class | Web build fails | Core uses a small, common subset of the Java library; a JVM development server allows testing without TeaVM |
| A member is absent before a deadline | Work stalls | Every package has a second reviewer who can continue it |

## References

- Hersbach, H. et al. (2020). The ERA5 global reanalysis. *Quarterly Journal of the Royal Meteorological Society*, 146, 1999-2049. ERA5 hourly data on single levels, doi:10.24381/cds.adbb2d47.
- USDA Natural Resources Conservation Service (2007). *National Engineering Handbook, Part 630 Hydrology, Chapter 16: Hydrographs*.
- USDA Soil Conservation Service (1986). *Urban Hydrology for Small Watersheds*, Technical Release 55, 2nd edition.
- Zanaga, D. et al. (2022). ESA WorldCover 10 m 2021 v200. doi:10.5281/zenodo.7254221.
- VIT Civil Engineering Innovation Lab (2026). Problem bank, problem P018, and catchment dataset. github.com/parthibanlogan/JAVA.
