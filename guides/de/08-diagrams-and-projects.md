# 8. Diagramme und Projekte

[Inhalt](README.md) · Zurück: [Anordnung](07-layout.md) · Weiter: [Exportieren und drucken](09-export-and-print.md)

## Modell und Diagramme

Ein **Projekt** enthält ein **Modell** (die Klassifizierer und die Beziehungen) und mehrere **Diagramme** davon. Ein
Diagramm ist eine Ansicht: Es zeigt einige Elemente des Modells, mit seiner eigenen Anordnung. Dieselbe Klasse kann in
mehreren Diagrammen erscheinen; eine Änderung ihres Namens oder ihrer Mitglieder ist in allen zu sehen.

Jedes Diagramm hat eine Notation und einen Typ, die als Markierung neben seinem Namen im Projektbaum angezeigt
werden: `[UML 1.4 · Klassen]`. Das Klassendiagramm der UML 1.4 ist bisher der einzige Typ.

## Die Diagramme verwalten

- **Diagramm › Neues Diagramm**: fügt ein leeres Diagramm hinzu und öffnet es in einem neuen Tab.
- **Diagramm › Diagramm umbenennen…**: benennt das geöffnete Diagramm um; ebenso F2 oder das Kontextmenü im
  Projektbaum, oder das Kontextmenü seines Tabs.
- **Diagramm › Diagramm löschen…**: löscht das geöffnete Diagramm nach einer Bestätigung. Seine Elemente bleiben im
  Projekt und in den anderen Diagrammen.
- Öffnen Sie ein Diagramm durch einen Doppelklick im Projektbaum (oder mit der Eingabetaste).

## Ein vorhandenes Element zu einem Diagramm hinzufügen

Klicken Sie im Projektbaum mit der rechten Maustaste auf einen Klassifizierer oder eine Beziehung und wählen Sie
**Zum aktuellen Diagramm hinzufügen**, oder ziehen Sie das Element ins Diagramm. Ein Klassifizierer kommt mit seinen
Beziehungen zu den bereits angezeigten Klassifizierern und behält die Grösse und die Farbe, die er in einem anderen
Diagramm hat.

## Ausblenden oder löschen

- **Aus diesem Diagramm ausblenden** (Menü Bearbeiten oder Kontextmenü) entfernt die Auswahl nur aus dem geöffneten
  Diagramm: Sie bleibt im Modell und in den anderen Diagrammen und kann über den Projektbaum zurückkommen.
- **Löschen** (⌫ unter macOS, sonst Entf) entfernt die Auswahl aus dem Projekt. Wenn andere Diagramme sie zeigen,
  fragt Slyum zuerst: **Aus dem Projekt löschen** oder **Abbrechen**.

## Eigenschaften des Projekts

Wählen Sie nichts aus, um in den Eigenschaften zu bearbeiten:

- **Name**, **Beschreibung** und **Autoren** des Projekts;
- **Schriftfeld in den Exporten und beim Drucken** (standardmässig angekreuzt);
- die Anzeige der Klassifizierer (siehe [Klassifizierer](03-classifiers.md#was-angezeigt-wird));
- die **Version** des geöffneten Diagramms.

Der Name, die Beschreibung, die Autoren und die Version erscheinen im Schriftfeld der Exporte und der gedruckten
Diagramme (siehe [Exportieren und drucken](09-export-and-print.md)).

## Suchen

Das Suchfeld der Symbolleiste (**Bearbeiten › Suchen…**, ⌘F / Ctrl+F) durchsucht die Texte des geöffneten
Diagramms während der Eingabe, ohne Gross- und Kleinschreibung oder Akzente zu beachten: Namen, Stereotype, Attribute,
Operationen, Literale, Rollen, Multiplizitäten, Beschriftungen und Notizen. Das gefundene Element wird ausgewählt und
das Diagramm darauf zentriert; die Statusleiste zeigt «Treffer 2 von 5».

| Befehl | macOS | Windows, Linux |
|--------|-------|----------------|
| Nächster Treffer | Eingabetaste oder ⌘G | Eingabetaste, F3 oder Ctrl+G |
| Vorheriger Treffer | ⇧Eingabetaste oder ⇧⌘G | Shift+Eingabetaste, Shift+F3 oder Ctrl+Shift+G |

## Rückgängig und wiederholen

Jede Änderung kann rückgängig gemacht werden: Bearbeiten › **Rückgängig** (⌘Z / Ctrl+Z) und Bearbeiten ›
**Wiederholen** (⇧⌘Z / Ctrl+Shift+Z, unter Windows auch Ctrl+Y). Das Menü nennt die rückgängig gemachte Änderung,
z. B. «Verschieben rückgängig machen».

## Die Projektdatei

Ein Projekt von Slyum 6 ist eine einzige `.slyum`-Datei. Seine Elemente werden immer in derselben Reihenfolge
gespeichert, was die Arbeit mit einer Versionsverwaltung (zum Beispiel Git) erleichtert. Ein Projekt, das von einer
neueren Version von Slyum gespeichert wurde, wird abgelehnt, mit einer Meldung, Slyum zu aktualisieren.
