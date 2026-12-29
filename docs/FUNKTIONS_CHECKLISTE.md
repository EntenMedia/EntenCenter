# Funktions-Checkliste EntenCenter

**Regel (Nachbesserung Punkt 16):** Es wird ausschließlich `[x]` abgehakt, was nachweislich im GitHub-Actions-Build grün war **oder** auf einem echten Gerät (Smartphone/Tablet bzw. Android TV / Google TV) getestet wurde. Alle übrigen Punkte bleiben bewusst offen (`[ ]`), mit ehrlichem aktuellem Status.

## A) Build & GitHub Actions (`.github/workflows/android.yml`)
- [ ] A1: Build-Tools-`PATH` im selben Shell-Step exportiert (`zipalign` / `apksigner` sofort auffindbar) — *umgesetzt, GitHub-Run noch offen*
- [ ] A2: Test-Debug-APK ohne eingecheckten Schlüssel baubar; stabile Signatur über Secret `DEBUG_KEYSTORE_BASE64` — *umgesetzt, Secret & GitHub-Run noch offen*
- [ ] A3: Release-APK unsigniert via `gradle/ci-unsigned-release.init.gradle`, Signierung per `apksigner` mit dem Schlüssel der installierten App (Secrets `OLD_*`, kein `my-upload-key.jks`, kein `STORE_PASSWORD`) — *umgesetzt, GitHub-Run noch offen*
- [ ] A4: Test-Debug-APK als Workflow-Artefakt (`EntenCenter-debug-apk`) hochgeladen — *umgesetzt, GitHub-Run noch offen*
- [ ] A5: Unit-Tests (`:app:testDebugUnitTest`) im Workflow ausgeführt & Test-Report hochgeladen — *lokal grün (10/10), GitHub-Run noch offen*

## B) Funktionen & Parität mit EntenCenter2
- [ ] B6: Serienkalender (`/api/nas/calendar` inkl. Internet-Update, Online-Suche, Manuell hinzufügen/löschen), Filmstarts (`/api/nas/filmstarts`) & Smart Home (`/api/nas/smarthome`, `/command`, `/config`, maskierter Token & Rotation) mit echten NAS-Daten — *umgesetzt, Live-NAS- & TV-Test offen*
- [ ] B7: TV-Anmeldung mit Benutzername, Passwort & echter Prüfung an `POST /api/nas/login` (Token verschlüsselt gespeichert) inkl. scannbarem QR-Code über `LocalMediaProxyServer` — *umgesetzt, Live-NAS- & TV-Test offen*
- [ ] B8: Paritätsabgleich aller TV-Ansichten & Player-Funktionen inkl. aller 12 Admin-Unterbereiche, nativem Offline-Download-Manager, Vollbild-Foto-Diashow, Statistiken (`/api/nas/statistics`) & Benachrichtigungen (`/api/nas/notifications`) — *nativ auf TV umgesetzt, GitHub-Run & Volltest auf echtem TV offen*
- [ ] B9: Smartphone-/Tablet-Web-Quellcode (`web/src`, `package.json`, `bun.lock`, `vite.config.ts`, `public/assets`) im Repo und Build im Workflow via `bun run build` — *umgesetzt, GitHub-Run noch offen*
- [ ] B10: Handy-/Tablet-Updater auf `EntenMedia/EntenCenter` umgestellt + APK-Download & Installer-Bridge (`installUpdateApkFromUrl`) — *umgesetzt, Geräte-Update-Test offen*

## C) Datenübernahme beim Drüberinstallieren
- [ ] C11: Design-2-Erkennung (`silver-glass`, `customTheme.activeFor == "design2"`, `designVariant == "design2"`) — *JVM-Test lokal grün, echtes Update-Testen auf TV offen*
- [ ] C12: Übernahme aller gespeicherten Player-Einstellungen & Szenen-Lesezeichen (`entencenter_bookmarks_*`) — *JVM-Test lokal grün, echtes Update-Testen auf TV offen*
- [ ] C13: Alte Daten bleiben unberührt; nicht übernehmbare Werte (EC2-Session-Lautstärke/Tempo/Spur, WebCrypto-Key, Offline-IDB) offen benannt — *umgesetzt, echtes Update-Testen auf TV offen*

## D) Aufräumen
- [ ] D14: Versehentliche Datei `]*` im Hauptverzeichnis entfernt — *lokal gelöscht, Push auf `main` offen*
- [ ] D15: Fake-/Demodaten aus `EntenCatalogState.kt` entfernt (nur ehrliche Leerzustände) — *umgesetzt, Push & TV-Prüfung offen*
- [ ] D16: Checkliste enthält keine voreiligen Haken — *umgesetzt*

## E) Geräte- & Praxistests (nur durch Benutzer auf echter Hardware abhakbar)
- [ ] GitHub-Actions-Build auf `main` grün und ohne Warnungen
- [ ] Echtes Drüberinstallieren über `EntenCenter2` auf Android TV / Google TV ohne Neueingabe
- [ ] Login mit Passwort, Serienkalender, Filmstarts, Smart Home, Admin-Broadcast & Player-Marathon auf echtem TV getestet
- [ ] Update & APK-Installation auf echtem Smartphone / Tablet getestet
