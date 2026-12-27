# Wortsuche

Android-Wortsuchspiel (Kotlin, Package `de.bollich.wortsuche`, minSdk 33).

## Design-Entscheidungen
- UI: klassische Views (kein Compose). Spielfeld = eine Custom View mit Canvas-Zeichnung.
- Keine AndroidX-/Material-Bibliotheken: plain `android.app.Activity`, Plattform-Theme, Form-Drawables für Knöpfe/Karten.
- Wörter: Kategorien als Textdateien in `app/src/main/assets/themen/<key>.txt`.
  Erste Zeile `# Anzeigetitel`, danach ein Wort pro Zeile (3–10 Buchstaben, nur Buchstaben, keine Duplikate, mind. 30 Wörter).
  `CategoryFilesTest` prüft diese Regeln. Neue Kategorie = einfach neue Datei anlegen.
- Kategorien werden lazy geladen: beim Start nur die Titelzeile, die Wörter erst wenn die Kategorie gespielt wird.
- Standard ist „Zufällig“: Mischbeutel (in SharedPreferences), jede Kategorie kommt einmal dran, bevor sich eine wiederholt.
  Alternativ kann eine feste Kategorie gewählt werden.
- Gitter: Hochformat, passt sich dem Gerät an (`MainActivity.gridDimensions`). Spalten so, dass jede Zelle
  mind. 38 dp × Schriftfaktor (max. 1,3) breit ist (7–10 Spalten), Zeilen im Verhältnis 3:4, begrenzt durch die freie Höhe.
  Normal ≈ 9×12, große Schrift ≈ 7×9. Wortanzahl = Felder / 12 (6–10). Keine Schwierigkeitsstufen.
- Umlaute (Ä, Ö, Ü) und ß bleiben als eigene Buchstaben im Gitter (keine Umschreibung zu AE/OE/UE/SS).
- Richtungen: alle 8 (horizontal, vertikal, diagonal, jeweils auch rückwärts).
- Oben über dem Gitter: Liste der zu findenden Wörter; gefundene Wörter werden durchgestrichen.
- Auswahl per Wischen vom ersten zum letzten Buchstaben (rastet auf eine der 8 Richtungen ein).
- Rundenende: Pop-up „Level geschafft!“ mit „Weiter“ → nächste Runde. Keine Punkte, Zähler oder Level-Nummern.
  Dazu ein kurzes Feuerwerk (`FireworksView`): ~2 s, feste Partikelzahl, Positionen analytisch aus der Zeit,
  keine Allokation pro Frame, danach kein Neuzeichnen mehr; entfällt bei ausgeschalteten System-Animationen.

## Regeln

### Commits
- Commit-Nachrichten **ohne** `Co-Authored-By: Claude ...`-Zeile und ohne sonstige Claude/KI-Attribution.

### Performance (höchste Priorität)
Das Spiel soll möglichst wenig Leistung vom Gerät fordern (CPU, GPU, RAM, Akku, APK-Größe).
- Keine unnötigen Abhängigkeiten/Bibliotheken; vor jeder neuen Dependency abwägen, ob es auch ohne geht.
- Kein Dauer-Rendering / keine Game-Loop: nur neu zeichnen, wenn sich etwas ändert (`invalidate()` gezielt).
- Spielfeld als eine einzige Custom `View` mit `onDraw` statt vieler einzelner Views pro Buchstabe.
- In `onDraw` / Touch-Handlern keine Objekte allokieren (Paint, Rect, Path etc. vorab anlegen und wiederverwenden).
- Keine aufwändigen Animationen, Schatten oder Blur-Effekte; wenn Animation, dann kurz und sparsam.
- Wortlisten klein und effizient laden (einmalig, nicht bei jeder Runde neu parsen).
- Keine Hintergrund-Services, kein Netzwerk, keine Tracking-/Analytics-SDKs.

### Große Schrift / Anzeigegröße
Die App muss bei maximaler Schriftgröße (200 %) UND maximaler Anzeigegröße spielbar bleiben – das Gitter hat Vorrang.
- Textgrößen nie fest in XML, sondern per `setCappedTextSize` / `setAutoShrinkTextSize` / `Resources.cappedSp` (`TextScale.kt`): folgt der System-Schrift, max. 150 %.
- Einzeilige Kopfzeilen-Texte schrumpfen automatisch statt umzubrechen; die Wortliste darf max. ~22 % der Bildschirmhöhe belegen.
- Knöpfe immer mit Text (Zielgruppe auch ältere Menschen), keine reinen Symbol-Knöpfe.
  „Neues Spiel“ oben rechts: max. ~40 % Breite; passt es mit Symbol nicht in eine Zeile, ohne Symbol zweizeilig („Neues / Spiel“).
- Testen: `adb shell settings put system font_scale 2.0` und `adb shell wm density 560` (danach zurücksetzen: `font_scale 1.0`, `wm density reset`).

### Sicherheit & Dauerbetrieb
- Keine Berechtigungen (insbesondere kein INTERNET). Nur die Launcher-Activity ist exportiert.
- Gespeichert werden nur unkritische Spieldaten (Kategorie-Wahl, Mischbeutel) in SharedPreferences.
- `launchMode="singleTask"`: immer genau eine Activity-Instanz.
- Dialoge in `onDestroy` schließen; keine statischen Referenzen auf Activity/Views.
- Stresstest: `adb shell monkey -p de.bollich.wortsuche --pct-nav 0 --pct-majornav 0 --pct-syskeys 0 -v 20000`, Speicher vorher/nachher mit `dumpsys meminfo` vergleichen.

### Release
- GitHub Action `.github/workflows/release.yml`: Tag `v*` pushen (z. B. `git tag v1.0.0 && git push origin v1.0.0`)
  → Tests, signierte Release-APK, GitHub-Release mit `wortsuche-vX.Y.Z.apk`.
- versionName = Tag ohne „v“, versionCode = Lauf-Nummer der Action (steigt automatisch).
- Signatur über Secrets `SIGNING_KEYSTORE_BASE64`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`.
  Der Schlüssel liegt nur lokal außerhalb des Repos und darf nie committet werden. Ohne denselben Schlüssel keine Updates.
- Lokal ohne diese Umgebungsvariablen wird unsigniert gebaut (normaler Entwicklungs-Build bleibt unverändert).
