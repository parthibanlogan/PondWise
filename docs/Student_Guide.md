---
title: "How to use this exemplar"
subtitle: "A guide for BACSE102 teams"
---

PondWise is a complete worked example of a lab project: one advanced problem from the problem bank (P018), taken from
proposal to tested web and Android app. It shows what a full-marks submission looks like. It is not a template to hand
in: P018 is now taken by this exemplar, so choose a different problem from the bank for your team.

## What to copy (the practices) and what not to copy (the content)

| Copy the practice | Do not copy |
|--------------------------------------------|--------------------------|
| One Java core with no libraries, used by every front end | The hydrology code, unless your problem needs it; then cite this project |
| Settings as `key = value` text, results as JSON | The text of these reports |
| Every input checked with a range and a plain-language message | The screenshots, numbers or video |
| Hand-worked example in the design report that the program must match | |
| Tests against an independent reference (hand calculation, library, analytic solution) | |
| A self-check panel in the app (mass balance, bounds) | |
| An improvement log where each change has a cause and evidence | |
| Limitations stated in the app and in the report | |
| A rubric evidence matrix that points to each item | |

## A weekly rhythm that works

1. Weeks 1 to 3 (AST01): pick the problem; open the data; compute one number by hand; write the proposal with roles.
2. Weeks 4 to 7 (AST02): compare methods; write equations and pseudocode; do the worked example by hand; draw the
   architecture before coding.
3. Weeks 6 to 10 (AST03): code the core first with tests, then the console program, then the web page, then Android.
4. Weeks 10 to 14 (AST04): integrate, test on real data, record every bug and fix in the improvement log.
5. Weeks 14 to 17 (AST05): polish, rehearse the 8-minute demonstration, practise the viva questions.

## Running this exemplar

| What | How |
|----------------------|------------------------------------------------|
| Web page on a laptop (JDK 17 or newer only) | `bash tools/run-dev.sh` then open http://localhost:8080 |
| All local checks | `bash tools/verify-local.sh` (needs the JUnit console jar; see the script header) |
| Publish | Create a GitHub repository, push, and set Settings → Pages → Source: GitHub Actions. The workflow runs the tests, builds the web app with TeaVM, publishes it, and builds the Android APK |
| Android app | Download the `pondwise-apk` artifact from the Actions run, or open `android/` in Android Studio |

## Adding a project entry to the lab site

`projects-entry.json` is a ready entry in the format of the lab's `projects/projects.json`. Replace the team, members and
links with your own when you submit your project.

## Academic integrity

Using an exemplar to learn the standard is encouraged; submitting its code or text as your own is not. If you reuse a
class (for example the JSON writer), keep its file header, say so in your report, and explain how you changed it. If you
use an AI assistant, follow the course rules and say where it was used.
