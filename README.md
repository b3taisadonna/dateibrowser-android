# dateibrowser-android

Android-Dateibrowser für **Handy, Tablet und Android TV** – in **drei komplett unterschiedlichen Designs**, die als drei separate APKs parallel installiert werden können.

## Die drei Designs

**Gewähltes Hauptdesign: Blockpost** – es läuft als „DateiBrowser" ohne Suffix. Nebula und Phosphor bleiben als eigene APKs parallel installierbar.

| Version | Stil | Farbwelt |
|---|---|---|
| **Blockpost** ★ | Neo-Brutalismus: dicke Outlines, harte Offset-Schatten, große Typografie | Knallgelb / Schwarz / Koralle |
| **Nebula** | Glassmorphism, Aurora-Gradienten, weiche Glows, runde schwebende Panels | Violett / Türkis auf Nachtblau |
| **Phosphor** | Terminal/OLED: Monospace, Scanlines, scharfe Kanten | Neon-Grün / Bernstein auf Schwarz |

Eine visuelle Gegenüberstellung (Handy + TV) liegt in [`docs/design-preview.html`](docs/design-preview.html) – einfach im Browser öffnen.

**Universal-APK:** Das Design lässt sich in den Einstellungen live umschalten – ein APK, alle drei Looks. Die App enthält keinen Native-Code, daher gibt es keine ABI-Splits: ein APK pro Variante läuft auf allen Geräten (Handy, Tablet, TV).

Jede Version hat ihr eigenes App-Icon (adaptiv + monochrom) und einen eigenen TV-Banner. Blockpost ist das Hauptdesign (`com.b3ta.dateibrowser`), Nebula und Phosphor haben eigene App-IDs (`…nebula`, `…phosphor`) und können parallel installiert werden.

## Funktionen

- Speicherzugriff über Storage Access Framework (interner Speicher, SD-Karte, USB-OTG)
- Listen- und Rasteransicht, Sortierung (Name/Datum/Größe/Typ), versteckte Dateien
- Breadcrumb-Navigation, Suche im Ordner + tiefe Suche
- Dateioperationen: Kopieren, Ausschneiden, Einfügen, Verschieben, Umbenennen, Löschen
- **Papierkorb mit Wiederherstellung** statt endgültigem Löschen
- Lesezeichen und Verlauf („Zuletzt geöffnet")
- Multi-Select mit Batch-Aktionen
- ZIP/TAR/GZ entpacken, ZIP erstellen
- Viewer: Text, Hex-Dump, Bilder, Audio/Video (Media3-Player); alles andere per „Öffnen mit"
- Eigenschaften-Dialog, Teilen
- Hell/Dunkel-fähige Design-Tokens, Material-3-Basis

## Netzwerk, Cloud & Geräte

- **FTP**-Browser (Passivmodus, Login, Download in den geöffneten Ordner)
- **SMB/CIFS** für NAS-Freigaben (SMB1/SMB2 via jcifs-ng)
- **WebDAV** (Nextcloud, ownCloud, Box, pCloud, HiDrive …) mit Ordner-Navigation und Download
- **Cloud-Dienste**: Google Drive, OneDrive, Dropbox und Box werden über den Android-Speicherpicker eingebunden (ihre Apps stellen Speicheranbieter bereit) – ohne API-Schlüssel nutzbar. Proton Drive und TeraBox bieten keinen offenen WebDAV/SAF-Zugang und bräuchten eine eigene API-Anbindung.
- **Installierte Apps/APKs**: Liste aller installierten Apps mit Version, System-/Benutzer-Filter, App-Info und Deinstallation
- **USB-Erkennung**: Beim Anstecken eines USB-Sticks oder Einlegen einer SD-Karte erscheint automatisch ein Banner mit direktem Öffnen

## Android TV

- Leanback-Launcher-Eintrag (`LEANBACK_LAUNCHER`)
- TV-Banner pro Design, Touchscreen nicht erforderlich
- 10-Foot-Layout: Sidebar + große Kacheln
- D-Pad-Navigation mit design-spezifischem Fokus-Ring (Glow bei Nebula, harter Schatten bei Blockpost, Neon-Rahmen bei Phosphor)
- Automatische TV-Erkennung (`uiMode` + Leanback-Feature)

## Projektstruktur

```
app/src/main/java/com/b3ta/dateibrowser/
├── core/
│   ├── model/      Datenmodelle (FileItem, Bookmark, TrashEntry …)
│   ├── fs/         FileRepository (SAF), ArchiveManager, TrashManager
│   ├── data/       SettingsRepository (DataStore)
│   └── util/       Formatierung, MIME-Erkennung
└── ui/
    ├── design/     DesignTokens + die drei Designsysteme
    ├── components/ Design-Oberflächenbausteine (FocusableSurface, Icons …)
    ├── browser/    Browser-Screen + ViewModel
    ├── viewer/     Text-, Hex- und Bild-Viewer
    ├── misc/       Einstellungen, Lesezeichen/Verlauf, Papierkorb
    └── nav/        Navigation

app/src/nebula|blockpost|phosphor/res/   Icons, TV-Banner, App-Namen je Design
```

## Bauen

Voraussetzung: Android Studio (JDK 17) mit Android SDK 35.

```bash
./gradlew assembleNebulaDebug
./gradlew assembleBlockpostDebug
./gradlew assemblePhosphorDebug
```

Die APKs liegen danach unter `app/build/outputs/apk/<flavor>/debug/`.

### APKs automatisch über GitHub Actions

Der Workflow [`.github/workflows/android.yml`](.github/workflows/android.yml) baut bei jedem Push auf `main` alle drei APKs und lädt sie als Artifact „dateibrowser-apks" hoch. Bei einem Tag wie `v1.0` werden die APKs zusätzlich an ein GitHub-Release angehängt. Einmalig auslösen kannst du ihn auch manuell über *Actions → Android APKs → Run workflow*.

## Roadmap

- Cloud-Direktanbindung per OAuth (Proton Drive, TeraBox) – benötigt registrierte Entwickler-Apps
- Media-Player (Media3), PDF-Rendering
- Duplikatfinder und Speicheranalyse
- Split-Screen und Drag & Drop auf Tablets

## Technik

Kotlin · Jetpack Compose · Material 3 · Navigation Compose · DataStore · Coil · Commons-Compress · Commons-Net (FTP) · OkHttp (WebDAV) · Gradle-Flavors für die drei Designs.
