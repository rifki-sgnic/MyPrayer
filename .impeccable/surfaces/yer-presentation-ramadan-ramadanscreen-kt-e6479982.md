---
version: 1
slug: "yer-presentation-ramadan-ramadanscreen-kt-e6479982"
primary_target: "app/src/main/java/com/rfksgn/myprayer/presentation/ramadan/RamadanScreen.kt"
related_targets: ["app/src/main/java/com/rfksgn/myprayer/presentation/ramadan/ImsakiyahSection.kt"]
---

# Ruang Ramadhan

Scope: RamadanScreen (Ibadah + Imsakiyah). Mode: Operate. Established world: The Brass Astrolabe (DESIGN.md).

Audience and job: Indonesian Muslims during Ramadan. They open it to see how long until Berbuka or Imsak, tick off the day's ibadah, check the Imsakiyah table, and set the sahur, imsak and berbuka reminders.

Constraints: Material 3 controls; every reminder change that silences announces itself with undo; 48dp targets (ledger cells excepted, the day stepper is the full-size path); tabular numerals; no new palette.

## Direction contract

THESIS: The fasting day is one instrument reading: a sun arc from Imsak to Maghrib over a single timeline of the day's moments. It refuses the stacked-card dashboard (grid card, checklist card, alarms card).

OWN-WORLD: Brass Astrolabe palette on limestone and obsidian; Jadwal's time-of-day sky; the astrolabe plate behind the arc; a cypress rail with nodes; brass marks only for Imsak, now and today; sections separated by air and hairlines, not cards.

STORY: The visitor sees at once how long until Berbuka or Imsak, logs each prayer and reminder at its own moment on the timeline, glances at the month, and checks or corrects the Imsakiyah table without leaving the screen.

FIRST VIEWPORT: Back and title row; a full-width sun arc (Imsak left, Maghrib right) with the target name in display type inside it and the countdown between the end times; the Hari ini / Imsakiyah tabs, which stick on scroll; then the day's header and Status puasa.

FORM: fusion of D (arc hero, my top-ranked structure) over A (day timeline, dealt lead, list position 6), chosen by the user in the browser lab; seed:dcb61f30daf9a182.

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance

Signature interaction: the brass now-dot travels the timeline rail and the sun travels the arc as the day passes; checks fill, then draw their tick; the day ring glides across the 30-day ledger.
