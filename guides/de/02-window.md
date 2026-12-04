# 2. Das Fenster

[Inhalt](README.md) · Zurück: [Erste Schritte](01-getting-started.md) · Weiter: [Klassifizierer](03-classifiers.md)

Das Fenster von Slyum hat fünf Teile.

| Teil | Ort | Rolle |
|------|-----|-------|
| Menüleiste | oben im Fenster (unter macOS oben auf dem Bildschirm) | alle Befehle |
| Symbolleiste | unter den Menüs | die Werkzeuge zum Erstellen, Rückgängig, Wiederholen, Löschen, Farben, Duplizieren, Suche |
| Projektbaum | links | die Diagramme, Klassifizierer und Beziehungen des Projekts |
| Diagramm | Mitte, ein Tab pro geöffnetem Diagramm | die Zeichnung, bearbeitet mit Maus und Tastatur |
| Eigenschaften | rechts, volle Höhe | die Eigenschaften der Auswahl, oder des Projekts, wenn nichts ausgewählt ist |

Eine Statusleiste unten zeigt die Anzahl der ausgewählten Elemente und den Zoom und erklärt die laufende Aktion.

## Menüs

| Menü | Inhalt |
|------|--------|
| **Datei** | Neues Projekt, Neues Fenster, Öffnen…, Zuletzt verwendete Projekte, Speichern, Speichern unter…, Im Finder zeigen (macOS) / Im Explorer zeigen (Windows) / In der Dateiverwaltung zeigen (Linux), Exportieren, Seite einrichten…, Drucken…, Alte Projekte konvertieren…, Fenster schliessen; Beenden. Unter macOS befindet sich hier auch **Einstellungen…**. |
| **Bearbeiten** | Rückgängig, Wiederholen, Alles auswählen, Nichts auswählen, Farbe…, Zuletzt verwendete Farben, Duplizieren, Aus diesem Diagramm ausblenden, Löschen, Suchen…, Weitersuchen, Rückwärts suchen. Unter Linux befindet sich hier auch **Einstellungen…**. |
| **Ansicht** | Vergrössern, Verkleinern, Originalgrösse, Diagramm einpassen, Auf Auswahl zoomen, Projektbaum, Eigenschaften, Nur Diagramm, Raster, Vollbild. |
| **Diagramm** | Neues Diagramm, Diagramm umbenennen…, Diagramm löschen…, Rasterabstand, Breite anpassen, Anordnen, Richtung umkehren, Überschreibungen und Implementierungen…, dann alle Werkzeuge zum Erstellen. |
| **Extras** | Nur unter Windows: **Optionen…**. |
| **Hilfe** | Slyum-Hilfe, Neuerungen, Nach Updates suchen…, Projektseite, Problem melden…, Über Slyum. |

Die Einstellungen befinden sich also unter **Datei › Einstellungen…** unter macOS, **Extras › Optionen…** unter
Windows und **Bearbeiten › Einstellungen…** unter Linux (siehe [Einstellungen](11-settings.md)).

## Werkzeuge

Ein Werkzeug wird in der Symbolleiste oder im Menü Diagramm gewählt, oder durch Drücken seines Buchstabens, wenn das
Diagramm den Fokus hat.

| Werkzeug | Buchstabe | Verwendung |
|----------|-----------|------------|
| Auswahl | V | auswählen, verschieben, Grösse ändern, bearbeiten |
| Klasse | C | dorthin klicken, wo die Klasse hinkommt |
| Schnittstelle | I | dorthin klicken, wo die Schnittstelle hinkommt |
| Aufzählung | E | dorthin klicken, wo die Aufzählung hinkommt |
| Assoziationsklasse | X | von einer Klasse zur anderen ziehen |
| Generalisierung | G | vom Kind zum Elternteil ziehen |
| Innere Klasse | T | von der inneren Klasse zur umschliessenden Klasse ziehen |
| Assoziation | A | von einer Klasse zur anderen ziehen |
| Aggregation | R | vom Aggregat (dem Ganzen) zum Teil ziehen |
| Komposition | P | vom Aggregat (dem Ganzen) zum Teil ziehen |
| N-äre Assoziation | M | jede Klasse anklicken (mindestens drei), dann die Eingabetaste |
| Abhängigkeit | D | vom Client zum Lieferanten ziehen |
| Notiz | N | dorthin klicken, wo die Notiz hinkommt |
| Notiz verbinden | L | von der Notiz zu einem Element ziehen |

Eine Verbindung kann statt durch Ziehen auch durch zwei Klicks gezeichnet werden: einen auf ihr erstes Element, einen
auf ihr zweites.

## Projektbaum

Der Baum listet unter dem Projekt auf:

- **Diagramme**: jedes mit einer Markierung seiner Notation und seines Typs, z. B. `[UML 1.4 · Klassen]`.
  Doppelklicken Sie auf ein Diagramm, oder wählen Sie es aus und drücken Sie die Eingabetaste, um es zu öffnen; F2
  oder sein Kontextmenü benennt es um.
- **Klassifizierer** und **Beziehungen**: jedes Element des Modells, ob es in einem Diagramm angezeigt wird oder
  nicht. Wird eines ausgewählt, wird es im Diagramm ausgewählt. Sein Kontextmenü **Zum aktuellen Diagramm
  hinzufügen** zeigt es im geöffneten Diagramm an; Sie können es auch ins Diagramm ziehen.

## Eigenschaften

Der Bereich bearbeitet die Auswahl:

- **Nichts ausgewählt**: die Eigenschaften des Projekts (Name, Beschreibung, Autoren, Schriftfeld in den Exporten und
  beim Drucken, die Anzeige der Klassifizierer) und des geöffneten Diagramms (Version).
- **Ein Klassifizierer**: sein Name; bei einer Klasse oder einer Schnittstelle ihre Sichtbarkeit; bei einer Klasse
  Abstrakt; dann die Tabellen seiner Mitglieder (siehe [Mitglieder](04-members.md)).
- **Eine binäre Assoziation**: ihr Name, ihre Art, ihre Navigierbarkeit und für jedes Ende Rolle und Multiplizität
  (siehe [Beziehungen](05-relations.md)). **Eine Abhängigkeit**: ihre Beschriftung.
- **Mehrere Elemente**: «*n* Elemente ausgewählt», über den Eigenschaften des Projekts.

## Bereiche

Ansicht › **Projektbaum** (⌃⌘S unter macOS, sonst Alt+1) und Ansicht › **Eigenschaften** (⌥⌘I, Alt+2) zeigen oder
verbergen jeden Bereich; Ansicht › **Nur Diagramm** (⌥⌘0, Alt+0) verbirgt beide und überlässt dem Diagramm das ganze
Fenster. Ziehen Sie den Rand eines Bereichs, um seine Breite zu ändern. Slyum merkt sich die Breiten und welche
Bereiche angezeigt werden.

Ansicht › **Vollbild** (⌃⌘F, F11) füllt den Bildschirm.
