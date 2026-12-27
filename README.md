# Wortsuche

Ein schlichtes Wortsuchspiel für Android – auf Deutsch, mit Umlauten und ß, ohne Werbung,
ohne Internet und so sparsam, dass es auch auf älteren Geräten flüssig läuft.

## Spielen

1. Oben stehen die Wörter, die im Buchstabengitter versteckt sind.
2. Mit dem Finger vom ersten bis zum letzten Buchstaben eines Wortes wischen –
   waagerecht, senkrecht oder diagonal, vorwärts oder rückwärts.
3. Gefundene Wörter werden im Gitter farbig markiert und in der Liste durchgestrichen.
4. Sind alle Wörter gefunden: **„Level geschafft!“** – mit **Weiter** geht es zur nächsten Runde.

Über den Kategorie-Namen oben links lässt sich eine feste Kategorie wählen;
standardmäßig kommt jede Runde eine **zufällige Kategorie**.

## Funktionen

- **67 Kategorien mit rund 2 800 Wörtern** – von Tieren, Obst und Berufen über Hauptstädte und Flüsse
  bis zu Weltall, Märchen, Piraten und Weihnachten
- **Viel Abwechslung:** Jede Kategorie kommt einmal dran, bevor sich eine wiederholt
- **Gut lesbar, auch bei großer Schrift:** Das Gitter passt sich Bildschirm und eingestellter
  Schriftgröße an (normal 9 × 12, bei großer Schrift 7 × 9 mit größeren Buchstaben)
- **Knöpfe mit Text** statt reiner Symbole
- **Dunkelmodus** (folgt der Systemeinstellung)

## Installation

Die aktuelle APK gibt es unter [Releases](https://github.com/kevin-bollich97/wortsuche/releases).

1. `wortsuche-vX.Y.Z.apk` auf dem Handy herunterladen und öffnen.
2. Falls Android nachfragt: Installation aus dieser Quelle erlauben.
3. Neue Versionen lassen sich einfach darüber installieren – die Einstellungen bleiben erhalten.

Voraussetzung: Android 13 oder neuer.

## Datenschutz

Die App benötigt **keine einzige Berechtigung** – auch keinen Internetzugriff.
Es werden keine Daten gesammelt oder gesendet. Gespeichert wird lokal nur,
welche Kategorie gewählt ist und welche als Nächstes an der Reihe sind.

## Entwicklung

### Voraussetzungen

- Android Studio (aktuelle Version) oder JDK 25 + Android SDK (Plattform 37)

### Bauen und testen

```bash
./gradlew assembleDebug        # Debug-APK bauen
./gradlew installDebug         # auf verbundenem Gerät/Emulator installieren
./gradlew testDebugUnitTest    # Unit-Tests
./gradlew lintDebug            # Lint
```

### Aufbau

| Datei | Aufgabe |
|---|---|
| `MainActivity.kt` | Spielablauf, Kategorien, Gittergröße, Pop-up am Rundenende |
| `PuzzleGenerator.kt` | Versteckt die Wörter im Gitter und füllt den Rest auf |
| `LetterGridView.kt` | Zeichnet das Gitter und verarbeitet das Wischen |
| `WordListView.kt` | Liste der gesuchten Wörter |
| `FireworksView.kt` | Kurzes Feuerwerk beim Rundenende |
| `TextScale.kt` | Begrenzte Textskalierung für große Schrifteinstellungen |
| `assets/themen/*.txt` | Die Wortlisten der Kategorien |

Bewusst ohne zusätzliche Bibliotheken: nur die Android-Plattform, ein eigenes
Canvas-Gitter statt vieler Einzel-Views und Neuzeichnen nur bei Änderungen.

### Neue Kategorie hinzufügen

Eine Textdatei in `app/src/main/assets/themen/` anlegen, z. B. `pflanzen.txt`:

```text
# Pflanzen
Kaktus
Farn
Efeu
…
```

- erste Zeile: `# Anzeigename`
- danach ein Wort pro Zeile, 3–10 Buchstaben, nur Buchstaben (Umlaute und ß erlaubt)
- mindestens 30 Wörter, keine doppelten

`./gradlew testDebugUnitTest` prüft alle Dateien auf diese Regeln.

### Release veröffentlichen

```bash
git tag v1.2.3
git push origin v1.2.3
```

Die GitHub Action [`release.yml`](.github/workflows/release.yml) führt die Tests aus, baut eine
signierte Release-APK und legt sie als Release mit diesem Tag ab. Die Versionsnummer ist der Tag
ohne „v“; der Versionscode zählt automatisch hoch. Der Signaturschlüssel liegt als
GitHub-Secret vor und ist nicht Teil des Repositorys.
