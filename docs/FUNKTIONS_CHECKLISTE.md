# Funktions-Checkliste EntenCenter (Nativer TV-Pfad)

Stand: Erster kompilierbarer Build (`compile_applet` grün). Endgültig fertig ist erst, was auf einem echten Android TV / Google TV getestet wurde.

## Grundgerüst & Ressourcen
- [x] Originale App-Icons & Widget-Drawables aus `EntenCenter2/app/src/main/res` übernommen
- [x] Alle 16 echten Grafiken aus `EntenCenter2/public/assets/` in `res/drawable-nodpi/` übernommen
- [x] Originale Schriften `Inter` und `Space Grotesk` lokal gebündelt (`res/font/`)
- [x] `applicationId = "de.entencenter.app.release"` und `debug`-Suffix `.debug`
- [x] Keine WebView im TV-Modus geladen oder im Hintergrund aktiv
- [x] Coil-Speicherfreigabe bei `onTrimMemory()`
- [x] GitHub-Actions-Workflow `.github/workflows/android.yml` vorbereitet (Key-Rotation `lineage`, `--rotation-min-sdk-version 28`, ohne `--prerelease`, ohne hart kodierte Passwörter)

## Designs & Farbschemata
- [x] Alle 11 `ThemePresetId`-Werte übernommen (`cinema-amber`, `nordic-cyan`, `emerald-vault`, `crimson-premiere`, `amethyst-studio`, `silver-glass`, `obsidian-gold`, `nachtviolett`, `design5`, `light`, `high-contrast`)
- [x] Startseiten-Designs `design1`–`design4` und `design5` (12-Kachel-Raster)
- [x] Design-4-Presets (Nachtviolett Akzent & Grundfarben)
- [x] Design-5-Presets & Auto-Theme (Tag/Nacht)

## Ansichten (nativ in Jetpack Compose)
- [x] Startseite (`HomeTvScreen`: Frag die Ente, Hero-Karussell, Weiterschauen, Enten-Radar, Design-5-Grid)
- [x] 1:1-Sidebar (`EntenSidebar`: Header mit Gummi-Ente & Einklappen, exakte `navItems`-Reihenfolge inkl. `Bild-Scanner`, aufklappbare Gruppen `Kalender`, `Admin` mit 12 Unterpunkten, `Über das EntenCenter`, Badges & Footer mit Avatar/Abmelden)
- [x] EntenTheke (`LibraryTvScreen`: Suche, Kategorie-Filter, Grid, Detail-Dialog)
- [x] Profil & Einstellungen (`ProfileThemesTvScreen`)
- [x] System-Update (`SystemUpdateTvScreen` + `AppUpdater`: `releases/latest` auf `EntenMedia/EntenCenter`, Download, `REQUEST_INSTALL_PACKAGES` + `FileProvider`)
- [x] Enten-Assistent (`AssistantTvScreen`: Multi-Turn-Streaming-Chat über `gemini-4-hydrogen`/`gemini-3.5-flash-lite` Failover, TTS über `gemini-3.1-flash-tts-preview`, 1K/2K/4K-Bildgenerierung über `gemini-nano-banana-2.1` mit Firebase AI Logic & App Check)
- [x] Downloads, Serienkalender, Filmstarts, Statistiken, Benachrichtigungen, Smart Home, Admin-Broadcast, NAS-Login
- [ ] Voller Funktionsumfang aller 159 `/api/*`-Endpunkte & QR-Code-Login (aktuell Basis-Health, Katalog & Admin-Broadcast verdrahtet)
- [ ] Bild-Scanner (`VISION`) & Foto-Diashow-Vollbildmodus

## Nativer Media3/ExoPlayer
- [x] Media3/ExoPlayer 1.8.0 mit Hardware-Dekoder bevorzugt + Software-Fallback-Schalter
- [x] 1:1-Enten-Player-Steuerungen (`MediaPlayerTvScreen` nach `MediaPlayerModal.tsx` & `playerBottomBarMeta.ts`: Top-Bar mit Schließen `X`, Timeline mit Monospace-Zeitanzeige darunter, 3-Spalten-Transportreihe `Abschließen` | runde Kapsel `[-30s | 70dp runder Amber-Play/Pause | +30s]` | `Nächster`, separate untere Fußzeile rechts `[Ton & UT, Optionen]`, aufklappbare `TRACKS`- und `OPTIONS`-Sheets mit allen 12 Werkzeugen)
- [x] Fehlerkarte mit Retry & Extern öffnen
- [ ] Echte Backend-Logik für Audio-/Untertitelspur-Wechsel, Equalizer-DSP, Night-Mode, Kapitel/Lesezeichen, Sleep-Timer-Countdown, PiP, Chromecast, Handover, Watch Together, Screenshot & Nextlib-FFmpeg-Extension
- [ ] CPU- und RAM-Messung auf echtem TV (Alt vs. Neu)
- [ ] Endgültiger Test auf echtem Android TV / Google TV & Key-Rotation-Secrets (`lineage`)
