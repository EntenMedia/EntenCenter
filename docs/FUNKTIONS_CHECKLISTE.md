# Funktions-Checkliste EntenCenter (Dual-Pfad: Smartphone/Tablet WebView + Nativer TV-Pfad)

Stand: Kompilierbarer Dual-Pfad-Build (`compile_applet` grün). Endgültig fertig ist erst, was auf echten Geräten (Smartphone/Tablet + Android TV / Google TV) getestet wurde.

## Dual-Pfad-Architektur (eine APK für alle Geräte)
- [x] Smartphone & Tablet (`!isTvDevice`): Startet direkt `de.entencenter.app.PhoneTabletWebActivity` (1:1 `EntenCenter2` mit gebautem React-Frontend in `app/src/main/assets/www/`, allen 87 `JavascriptInterface`-Methoden, `SecureVaultHelper`, `LocalMediaProxyServer`, `ChromecastBridgeHelper`, `NetworkToolsHelper`, `FritzBoxSessionHelper`, `NasProtocolProbeHelper`, `GoogleTvHomeSyncWorker`, `nextlib-media3ext`/FFmpeg und allen 4 Android-Widgets)
- [x] Android TV & Google TV (`isTvDevice`): Bleibt im reinen nativen Jetpack-Compose-Pfad (`com.example.MainActivity`), **ohne** eine WebView zu starten oder im Hintergrund zu laden
- [x] Originale App-Icons, Widget-Layouts & Widget-Drawables aus `EntenCenter2/app/src/main/res` übernommen
- [x] Alle 16 echten Grafiken aus `EntenCenter2/public/assets/` in `res/drawable-nodpi/` übernommen
- [x] Originale Schriften `Inter` und `Space Grotesk` lokal gebündelt (`res/font/`)
- [x] `applicationId = "de.entencenter.app.release"` und `debug`-Suffix `.debug`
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
- [x] Bild-Scanner (`VisionTvScreen`: Android Photo Picker `PickVisualMedia` + Katalog-Poster + echte Gemini-Vision-Analyse über Firebase AI Logic)
- [x] Downloads, Serienkalender, Filmstarts, Statistiken, Benachrichtigungen, Smart Home, Admin-Broadcast, NAS-Login
- [ ] Voller Funktionsumfang aller 159 `/api/*`-Endpunkte, QR-Code-Login & Foto-Diashow-Vollbildmodus

## Nativer Media3/ExoPlayer
- [x] Media3/ExoPlayer 1.8.0 mit `NextRenderersFactory` (HW-Dekoder bevorzugt + echtes Nextlib-FFmpeg-Software-Fallback), begrenztem TV-Puffer (`DefaultLoadControl`: max. `24 MB`, `15–40 s` Vorpuffer, `5 s` Rückpuffer, `1,5 s` Startpuffer, `WAKE_MODE_NETWORK`, `keepScreenOn`) und **einer** wiederverwendeten Player-Instanz mit explizitem `stop()`/`clearMediaItems()` + Coil-Cache-Leerung bei jedem Folgenwechsel
- [x] 1:1-Enten-Player-Steuerungen (`MediaPlayerTvScreen` nach `MediaPlayerModal.tsx` & `playerBottomBarMeta.ts`: Top-Bar mit Schließen `X`, Timeline mit Monospace-Zeitanzeige darunter, 3-Spalten-Transportreihe `Abschließen` | runde Kapsel `[-30s | 70dp runder Amber-Play/Pause | +30s]` | `Nächster`, separate untere Fußzeile rechts `[Ton & UT, Optionen]`) inkl. direktem Fokus auf Play/Pause, entferntem Doppel-Fokus und Fernbedienungs-Mediatasten (`PLAY_PAUSE`, `PLAY`, `PAUSE`, `FAST_FORWARD`, `REWIND`, `NEXT`, `PREVIOUS`, `SPACE`) mit sofortigem Sprung-Update
- [x] Echte Audio- & Untertitelspur-Auswahl (`TrackSelectionOverride` / Untertitel aus)
- [x] Echter Equalizer & `LoudnessEnhancer` (`Flat`, `Stimmen-Boost`, `Nachtmodus`, `Bass-Boost`, `Kino`), Sleep-Timer-Countdown mit Auto-Pause (nur aktiv wenn Timer läuft), persistente Szenen-Lesezeichen (`SharedPreferences`), Warteschlange/`Nächster`/Shuffle/Repeat, PiP (`PictureInPictureParams`), Screenshot (`PixelCopy`) — Chromecast im TV-Modus entfernt (auf Handy/Tablet unverändert enthalten)
- [x] Optimierte Intervalle: TV-Uhr `HH:mm` alle `60 s`, TV- & WebView-Player-Fortschritt `1000 ms`, NAS-Status-Polling `30 s`, Presence `60 s`, optionaler Schalter `Hero-Slider Autoplay` im Handy/Tablet-Profil (Energiesparmodus)
- [x] Schneller Fortschritts-Sync im TV-Pfad: lokales Sofort-Update + `Weiterschauen`-Sortierung nach vorn + Auto-Resume, Push an `POST /api/nas/watch-state` (`positionUpdatedAtMs`, `15 s` beim Abspielen sowie sofort bei Pause/Seek/Abschließen/Beenden -> WebSocket-Push `nas:history_updated` an Handy/Tablet) und Refresh bei `onResume()`
- [x] NAS-Aufrufe für Handover (`/api/nas/handover`) & Watch Together (`/api/nas/watch-together/rooms`)
- [x] Fehlerkarte mit Retry & Extern öffnen
- [x] Einmalige Datenübernahme im TV-Modus (`LegacyMigrationManager`): liest `entencenter_prefs`, entschlüsselt `entencenter_secure_vault` (`SecureVaultHelper`, AES-256-GCM) und übernimmt per einmaliger unsichtbarer WebView auf `https://app.entencenter.local/` alle wichtigen `localStorage`-Werte inkl. `entencenter_auth_session` (Token verschlüsselt gespeichert), Design-Auswahl, `AutoTheme`, `Design4`/`Design5`-Farben, `entencenter_saved_nas_profile_v1` und Sehverlauf — danach wird die WebView zerstört, alte Daten bleiben unverändert, bei Fehler erfolgt beim nächsten Start automatisch ein Neuversuch
- [x] Migrierter Bearer-Token wird in `/api/nas/catalog` und `POST /api/nas/watch-state` mitgesendet (`EntenAppViewModel`)
- [x] Robolectric-JVM-Tests (`LegacyMigrationRobolectricTest`) grün
- [ ] Echtes Drüberinstallieren über eine installierte `EntenCenter2`-APK auf Android TV / Google TV testen (hier ohne Emulator/ADB nicht möglich)
- [ ] CPU- und RAM-Messung auf echtem TV (Alt vs. Neu)
- [ ] Endgültiger Test auf echtem Smartphone/Tablet + Android TV / Google TV & Key-Rotation-Secrets (`lineage`)
