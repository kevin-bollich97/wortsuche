# Wortsuche

Android-Wortsuchspiel (Kotlin, Package `de.bollich.wortsuche`, minSdk 33).

## Design-Entscheidungen
- UI: klassische Views (kein Compose). Spielfeld = eine Custom View mit Canvas-Zeichnung.
- Wörter: feste Themenlisten als kleine Textdateien in `app/src/main/assets/`.
- Gitter: fest 10×10.
- Umlaute (Ä, Ö, Ü) und ß bleiben als eigene Buchstaben im Gitter (keine Umschreibung zu AE/OE/UE/SS).
- Richtungen: alle 8 (horizontal, vertikal, diagonal, jeweils auch rückwärts).
- Oben über dem Gitter: Liste der zu findenden Wörter; gefundene Wörter werden durchgestrichen.
- Auswahl per Wischen vom ersten zum letzten Buchstaben (rastet auf eine der 8 Richtungen ein).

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
