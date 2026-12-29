# GitHub Secrets für die APK-Signatur

Es werden **keine Schlüssel** im Repository gespeichert.

Die Release-APK wird mit demselben Schlüssel signiert wie die zuletzt installierte App,
damit sie sich darüber installieren lässt.

## Benötigte GitHub Secrets (`EntenMedia/EntenCenter`)

| Secret-Name | Format | Bedeutung |
| --- | --- | --- |
| `OLD_KEYSTORE_BASE64` | Base64 (einzeilig, `base64 -w0`) | Release-Keystore der installierten App |
| `OLD_KEYSTORE_PASSWORD` | Klartext | Passwort des Keystores |
| `OLD_KEY_ALIAS` | Klartext | Alias des Schlüssels |
| `OLD_KEY_PASSWORD` | Klartext | Passwort des Schlüssels (leer = wie Keystore) |

- Solange die Secrets fehlen, baut der Workflow nur die getrennte `.debug`-Test-APK.
- Releases werden **ohne** `--prerelease` veröffentlicht, damit `/releases/latest` sie findet.
