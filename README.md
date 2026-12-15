# PondWise: detention pond sizing for a new housing layout

**Problem P018 (Advanced, Urban flooding and drainage)** from the VIT Civil Engineering Innovation Lab problem bank:
*"A new housing layout must not increase peak runoff. How large must its detention pond be?"*

PondWise is an exemplar project for **BACSE102 Problem Solving using Java** (Winter Semester 2026-27). It compares a
site before and after development, then sizes the smallest detention pond and outlet that keep the peak flow leaving
the site at or below the pre-development peak. One tested Java core runs in a web app (translated by TeaVM), in a native
Android app, and on the command line.

![Results](docs/screenshots/web_results.jpg)

## What it does

1. **Site.** Tap any square of 3 x 3 to 30 x 30 cells (about 3 ha to 340 ha) on the lab grid near VIT Vellore:
   Copernicus GLO-30 elevation and ESA WorldCover 2021 land cover. The lowest cell is the pond's outlet.
2. **Storm.** ERA5 hourly rainfall of Cyclone Fengal (29 November to 3 December 2024) interpolated to the site, a scale
   factor, or your own hourly CSV.
3. **Runoff.** SCS curve number per surface (TR-55), Kirpich time of concentration, SCS unit hydrograph (NEH 630,
   Chapter 16), before and after development.
4. **Pond.** Storage-indication (modified Puls) routing; bisection search for the smallest pond; two-stage outlet so
   that a small storm is also held to its own pre-development peak; broad-crested spillway.
5. **Checks in every run.** Design rule, mass balance, an independent lower bound on storage, routing accuracy, TR-55
   comparison, wetter and drier storms, bank safety.

Default site result: storm 115.3 mm; peak 0.357 m³/s before, 0.443 m³/s after without a pond, **0.351 m³/s** with a
pond of **2,574 m³** (floor 52.4 m x 26.2 m, 1.5 m to the spillway, 1.0% of the 23.8 ha site).

## Quick start

| Task | Command |
|---|---|
| Run the web app on a laptop (JDK 17 or newer, no internet) | `bash tools/run-dev.sh` then open http://localhost:8080 |
| Command-line design | see `docs/AST03_Implementation.md`, Section 5 |
| Tests and checks without Maven | `bash tools/verify-local.sh` |
| Full build: tests, coverage, TeaVM web app in `dist/` | `bash build.sh` (Maven and internet) |
| Publish web app and Android APK | push to GitHub; Settings → Pages → Source: GitHub Actions |

## Folder structure

```
src/main/java/app/     Java core (data, site, hydrology, pond, design, util) + WebApi + ConsoleApp
src/test/java/         51 JUnit 5 tests; civiltech/ holds the lab library classes used as a test oracle
web/                   web app: index.html, css/, js/ (worker, map, charts, drawing, 3D), data/, vendor/
android/               native Android app using the same Java core (Gradle sourceSets)
tools/                 run-dev.sh, verify-local.sh, DevServer, coverage report, demo recorder, TeaVM stub
docs/                  AST01 to AST05 reports, rubric matrix, student guide, figures, screenshots, demo video
.github/workflows/     tests, coverage, TeaVM build, GitHub Pages, Android APK
```

## Documents (one per assessment)

| Due | Assessment | Document |
|---|---|---|
| 05 Jan 2027 | AST01 Problem identification and proposal | `docs/AST01_Proposal.md` |
| 02 Feb 2027 | AST02 Methodology, data and system design | `docs/AST02_Methodology_and_Design.md` |
| 25 Feb 2027 | AST03 Java implementation and prototype | `docs/AST03_Implementation.md` |
| 25 Mar 2027 | AST04 Integration testing and validation | `docs/AST04_Testing_and_Validation.md` |
| 15 Apr 2027 | AST05 Final demonstration and viva | `docs/AST05_Demo_and_Viva.md`, `docs/demo/PondWise_demo.mp4` |
| | Where each rubric item is evidenced | `docs/Rubric_Evidence_Matrix.md` |
| | How students should use this exemplar | `docs/Student_Guide.md` |

PDF copies of every document are in `docs/pdf/`. The checks run while preparing the package are recorded in
`docs/verification_log.txt`. A preview Android APK is in `releases/` (see the note there).

## Verification status

| Check | Status |
|---|---|
| Java core compiles for Java 11 with `-Xlint:all -Werror` | Passed locally |
| 51 JUnit 5 tests | Passed locally (JUnit 5.10); the workflow uses JUnit 5.11 through Maven |
| Coverage (JaCoCo) | 91% of lines, 73% of branches, all 44 classes |
| Web app end to end in Chrome, desktop and phone-sized screens | Passed locally through the JVM development server |
| Android sources and the shared core against the Android class library; signed debug APK with SDK tools | Passed locally (the APK was not run on a device) |
| TeaVM translation (`mvn package`) and the Gradle APK | Run by GitHub Actions; they could not be run in the environment where this exemplar was prepared, because Maven Central and Google's repository were not reachable there. Check the first workflow run after you push |

## Data and licences

- Copernicus GLO-30 DEM: © DLR e.V. 2010-2014 and © Airbus Defence and Space GmbH 2014-2018, provided under COPERNICUS
  by the European Union and ESA.
- ESA WorldCover 10 m 2021 v200 (Zanaga et al., 2022, doi:10.5281/zenodo.7254221), CC BY 4.0.
- ERA5 hourly data on single levels (Hersbach et al., 2020, doi:10.24381/cds.adbb2d47). Contains modified Copernicus
  Climate Change Service information 2024.
- The three data files come unchanged from the lab dataset at github.com/parthibanlogan/JAVA (`site/data/catchment`).
- Chart.js 4.4.7 (MIT) and Three.js r170 (MIT) in `web/vendor`, with their licence files.
- Code: MIT licence (`LICENSE`). Results are for learning; a final design needs a site survey and the approving
  authority's rules.
