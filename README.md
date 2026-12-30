# PranaNox

Discreet, 100% offline Android app (pure Java) for **conscious pranayama breathing, energy discipline streaks, and sleep-frequency guidance**.

## Features
- **True OLED Dark UI + Nocturnal Red Mode** — Animated `BreathingOrbView` with concentric energy halos, phase progress arc, Mula Bandha upward pulse cue, and optional automatic dim amber/red mode for bedtime.
- **Real-Time Java Audio Synthesis (`AudioTrack`)** — Zero bundled media files:
  - *Harmonic tone* (smooth pitch glides with breath inhale/hold/exhale)
  - *Tibetan singing bowl* phase transition bells
  - *Soft minimalist beeps* with subtle 3-second countdown ticks
  - *Progressive Alpha → Theta → Delta binaural beats* (headphones recommended)
  - *Brown noise* & *organic soft rain*
  - Differentiated haptic vibration patterns for eyes-closed practice
- **Guided Library & Sequences (Flows)** — 14 breathing techniques (1:4:2 Pranayama, Nadi Shodhana with L/R nostril indicator, Mula Bandha Cycle, Kapalabhati, Box Breathing, Resonance Coherence, Custom Rhythm, Physiological Sigh, 4-7-8, 6-7-8 Deep Night, 7-11 Calming Breath, Progressive Sleep Slowdown, Extended Exhale, Delta Sleep Drift) with purpose/time-of-day pills, a 1-tap *Which one?* quick guide sheet, and 4 chained multi-step flows (*Quick Redirect*, *Morning Transmutation*, *Midday Reset*, *Deep Sleep Flow*).
- **Pinned Favorites (WhatsApp-style)** — Pin up to 5 techniques or flows to the top of Home and Library with custom ordering.
- **"What do you need right now?" Assistant** — Intention-based guide recommending the right practice for the moment.
- **Dual Streak Tracker & Calendar** — Discreet *Energy Retention* counter with exact start date/hour/minute picker, live days/hours/minutes elapsed, milestones, compassionate reset reflection log, and *Breathing Streak* overlaid on a custom monthly calendar.
- **Privacy & Convenience** — Optional 4-digit PIN / biometric lock, English & Spanish i18n, discreet Home Screen widget with 1-tap *Redirect* launch, and foreground audio service for screen-off sleep sessions.

## Build
- Pure Java, `compileSdk 34`, `minSdk 26`, `targetSdk 34`
- Package: `com.nitsutech.prananox`
- JDK 17 required

```powershell
$env:JAVA_HOME="<path-to-jdk-17>"
.\gradlew.bat assembleDebug
```

Run the i18n & layout audit:
```powershell
node tools/test-ui-audit.js
```

## License
Personal project by Agustín Acosta (`NitsuTech`).
