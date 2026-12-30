# PranaNox

Discreet, 100% offline Android app (**pure Java**) for **conscious pranayama breathing, energy discipline streaks, and sleep-frequency guidance**.

## Features
- **True OLED Dark UI + Nocturnal Red Mode** — Animated `BreathingOrbView` with concentric energy halos, phase progress arc, Mula Bandha upward pulse cue, and optional automatic dim amber/red mode for bedtime.
- **Offline Voice Guide + Real-Time Java Audio (`AudioTrack`)** — Zero bundled media files:
  - *Voice + gentle tone* (offline Android `TextToSpeech` announcing *Inhale / Hold / Exhale / nostril side* over a soft harmonic bed)
  - *Harmonic tone* with subtle phase-transition chimes for eyes-closed clarity
  - *Tibetan singing bowl* transition bells
  - *Soft minimalist beeps* with subtle 3-second countdown ticks
  - *Progressive Alpha → Theta → Delta binaural beats* (stereo headphones recommended)
  - *Brown noise* & *organic soft rain*
  - Differentiated haptic vibration patterns
  - Live in-session audio mixer (switch cue style, ambient sound, and volumes anytime without stopping)
- **Guided Library & Sequences (Flows)** — 14 breathing techniques (*1:4:2 Pranayama*, *Nadi Shodhana* with explicit finger/nostril guidance, *Mula Bandha Cycle*, *Kapalabhati*, *Box Breathing*, *Resonance Coherence*, *My Custom Rhythm* starting at `6-8-7`, *Physiological Sigh*, *4-7-8*, *6-7-8 Deep Night*, *7-11 Calming Breath*, *Progressive Sleep Slowdown*, *Extended Exhale*, *Delta Sleep Drift*) with purpose/time-of-day pills, a 1-tap *Which one?* quick guide sheet, and 4 chained multi-step flows (*Quick Redirect*, *Morning Transmutation*, *Midday Reset*, *Deep Sleep Flow*).
- **Pinned Favorites (WhatsApp-style)** — Pin up to 5 practices at the top of Home and Library with custom ordering, visible purpose tags on each card, and long-press full technique details.
- **"What do you need right now?" Assistant** — Intention-based guide recommending the right practice for the moment.
- **Dual Streak Tracker & Calendar** — Discreet *Energy Retention* counter with exact start **date, hour, and minute** picker, live elapsed time (`Xh Ym`), milestones, compassionate reset reflection log, and *Breathing Streak* overlaid on a custom monthly calendar.
- **Privacy & Convenience** — Optional 4-digit PIN / biometric lock, full English & Spanish localization (`en` / `es`), discreet Home Screen widget with 1-tap *Redirect* launch, and foreground audio service for screen-off sleep sessions.

## Download
Download the latest compiled APK (`PranaNox-v1.0.2.apk`) from the [Releases](https://github.com/ismael6499/PranaNox/releases) page.

## Build from Source
- Pure Java, `compileSdk 34`, `minSdk 26`, `targetSdk 34`
- Package: `com.nitsutech.prananox`
- JDK 17 required

```powershell
$env:JAVA_HOME="<path-to-jdk-17>"
.\gradlew.bat assembleDebug
```

Run the i18n & layout parity audit:
```powershell
node tools/test-ui-audit.js
```

## Note
PranaNox is designed for general wellness, breath awareness, and personal discipline practices—it is not a medical device. Always breathe comfortably and never practice breath holds or sleep tracks while driving or operating machinery.

## License
Personal project by Agustín Acosta (`NitsuTech`).
