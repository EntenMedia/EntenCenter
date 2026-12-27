# GitHub Secrets für den APK-Signaturschlüsselwechsel (`lineage`)

Es werden **keine Schlüssel** im Repository gespeichert.

## Benötigte GitHub Secrets (`EntenMedia/EntenCenter`)

| Secret-Name | Format | Bedeutung |
| --- | --- | --- |
| `OLD_KEYSTORE_BASE64` | Base64 (einzeilig, `base64 -w0`) | Bisheriger Release-Keystore aus `EntenCenter2` |
| `OLD_KEYSTORE_PASSWORD` | Klartext | Passwort des alten Keystores |
| `OLD_KEY_ALIAS` | Klartext | Alias des alten Schlüssels |
| `OLD_KEY_PASSWORD` | Klartext | Passwort des alten Schlüssels |
| `NEW_KEYSTORE_BASE64` | Base64 (einzeilig, `base64 -w0`) | Neuer Release-Keystore |
| `NEW_KEYSTORE_PASSWORD` | Klartext | Passwort des neuen Keystores |
| `NEW_KEY_ALIAS` | Klartext | Alias des neuen Schlüssels |
| `NEW_KEY_PASSWORD` | Klartext | Passwort des neuen Schlüssels |
| `SIGNING_LINEAGE_BASE64` | Base64 (einzeilig, `base64 -w0`) | Nachweisdatei (`apksigner rotate`) |

- Release-Signatur nutzt `--rotation-min-sdk-version 28` (ab Android 9) und bleibt über den alten Schlüssel für `minSdk 24` kompatibel.
- Solange die Secrets fehlen, baut der Workflow nur die getrennte `.debug`-Test-APK.
- Releases werden **ohne** `--prerelease` veröffentlicht, damit `/releases/latest` sie findet.
