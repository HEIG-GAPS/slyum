# 7. Anordnung

[Inhalt](README.md) · Zurück: [Notizen](06-notes.md) · Weiter: [Diagramme und Projekte](08-diagrams-and-projects.md)

Die Anordnung (Positionen, Grössen, Farben, Verläufe der Linien) gehört zu jedem Diagramm: Dieselbe Klasse kann in
zwei Diagrammen verschieden platziert sein.

## Auswählen

Mit dem Werkzeug **Auswahl** (V):

- **klicken** Sie auf ein Element, um es auszuwählen; **Shift+Klick** oder **⌘+Klick** (sonst Ctrl+Klick) fügt es
  der Auswahl hinzu oder entfernt es daraus;
- **ziehen** Sie auf einer leeren Fläche, um jedes Element im Rechteck auszuwählen;
- Bearbeiten › **Alles auswählen** (⌘A / Ctrl+A) und Bearbeiten › **Nichts auswählen** (⇧⌘A / Ctrl+Shift+A);
- Esc leert die Auswahl.

Die Statusleiste zeigt, wie viele Elemente ausgewählt sind.

## Verschieben und Grösse ändern

- **Ziehen** Sie die Auswahl, um sie zu verschieben; die Elemente rasten am Raster ein.
- Die **Pfeiltasten** verschieben die Auswahl um einen Rasterschritt; **Shift+Pfeil** um einen grossen Schritt.
- **Ziehen Sie die rechte untere Ecke** eines Klassifizierers oder einer Notiz, um ihre Grösse zu ändern.

Beim Verschieben eines Klassifizierers bleiben die Knicke seiner Verbindungen erhalten.

## Ausrichten

**Diagramm › Anordnen** (oder **Anordnen** im Kontextmenü eines Klassifizierers) richtet die ausgewählten
Klassifizierer und Notizen aus, mindestens zwei, wie in Slyum 5:

- **Oben ausrichten**: am oberen Rand des höchsten Elements;
- **Unten ausrichten**: am unteren Rand des tiefsten Elements;
- **Links ausrichten**: am linken Rand des Elements ganz links;
- **Rechts ausrichten**: am rechten Rand des Elements ganz rechts.

Die Elemente werden zudem entlang der anderen Achse gleichmässig verteilt.

## Reihenfolge

Wenn sich Klassifizierer überlappen, ändert **Anordnen** auch, welcher über den anderen gezeichnet wird:

- **In den Vordergrund**: über allen Klassifizierern;
- **Eine Ebene nach vorne**: eine Ebene höher;
- **Eine Ebene nach hinten**: eine Ebene tiefer;
- **In den Hintergrund**: unter allen Klassifizierern.

Die Reihenfolge gilt nur für die Klassifizierer: Die Notizen werden immer über ihnen gezeichnet.

## Raster

Die Elemente rasten an einem Punktraster ein.

- Ansicht › **Raster** zeigt oder verbirgt die Punkte, in allen Diagrammen.
- Diagramm › **Rasterabstand** wählt den Abstand des Rasters des geöffneten Diagramms, von 10 bis 50 px, oder
  **Kein Raster**.

Die Farbe und die Deckkraft der Punkte sowie der Hintergrund des Diagramms werden in den
[Einstellungen](11-settings.md) gewählt.

## Zoom

| Befehl | macOS | Windows, Linux |
|--------|-------|----------------|
| Ansicht › Vergrössern | ⌘+ | Ctrl++ |
| Ansicht › Verkleinern | ⌘− | Ctrl+− |
| Ansicht › Originalgrösse (100 %) | ⌘0 | Ctrl+0 |
| Ansicht › Diagramm einpassen | ⇧⌘0 | Ctrl+Shift+0 |
| Ansicht › Auf Auswahl zoomen | | |
| Zoomen mit dem Mausrad | ⌘ + Mausrad | Ctrl + Mausrad |
| Zoomen mit einem Touchpad | Zwei-Finger-Zoom | Zwei-Finger-Zoom |

**Diagramm einpassen** zeigt die ganze Zeichnung, höchstens zu 100 %; **Auf Auswahl zoomen** zeigt die ausgewählten
Elemente. Die Statusleiste zeigt den Zoom.

## Knicke

Die Linien der Beziehungen, die gestrichelte Linie einer Assoziationsklasse und die Linien der Notizen können geknickt
werden:

- wählen Sie die Linie aus und **ziehen** Sie dann an einem ihrer Punkte: Dort wird ein Knick hinzugefügt;
- **ziehen Sie den Griff** eines Knicks, um ihn zu verschieben;
- klicken Sie mit der rechten Maustaste auf die Linie: **Knick hinzufügen**, **Knick entfernen** (der Knick, der dem
  Klick am nächsten ist).

Ein Knick, der fast mit seinen Nachbarn ausgerichtet ist, wird begradigt, und ein nutzloser Knick wird entfernt.

Das Ende der gestrichelten Linie einer Assoziationsklasse gleitet entlang ihrer Assoziation: Ziehen Sie es, um es zu
verschieben.

## Automatischer Verlauf

Eine neue Generalisierung wird mit rechten Winkeln gezeichnet (dies kann in den [Einstellungen](11-settings.md)
ausgeschaltet werden). Ihr Kontextmenü **Automatischer Verlauf** führt sie neu, z. B. nachdem ihre Klassen verschoben
wurden.
