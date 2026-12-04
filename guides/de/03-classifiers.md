# 3. Klassifizierer

[Inhalt](README.md) · Zurück: [Das Fenster](02-window.md) · Weiter: [Mitglieder](04-members.md)

Ein *Klassifizierer* ist eine Klasse, eine Schnittstelle, eine Aufzählung oder eine Assoziationsklasse. Slyum
zeichnet sie so, wie es die UML 1.4 verlangt (OMG UML 1.4, «Static Structure Diagrams»).

## Klasse

**Notation**: ein Rechteck mit drei Abschnitten: der Name, die Attribute, die Operationen. Eine **abstrakte** Klasse
hat ihren Namen in *Kursivschrift*.

**Erstellen**: Werkzeug **Klasse** (C), dann ins Diagramm klicken. Die Klasse erscheint mit dem Namen «Klasse», zur
Eingabe bereit: Geben Sie den Namen ein, dann die Eingabetaste (Esc behält den alten Namen). Ein Name enthält kein
Leerzeichen: Ein eingegebenes Leerzeichen wird zu `_`.

**Abstrakt machen**: Kreuzen Sie **Abstrakt** in den Eigenschaften an, oder kreuzen Sie **Abstrakt** im
Kontextmenü der Klasse an.

## Schnittstelle

**Notation**: eine Klasse mit dem Stereotyp «interface» über ihrem Namen. Die Operationen einer Schnittstelle sind
immer abstrakt.

**Erstellen**: Werkzeug **Schnittstelle** (I), dann ins Diagramm klicken.

## Aufzählung

**Notation**: eine Klasse mit dem Stereotyp «enumeration» über ihrem Namen und einem Abschnitt, der ihre *Literale*
(ihre Werte) auflistet, z. B. `MONDAY`, `TUESDAY`.

**Erstellen**: Werkzeug **Aufzählung** (E), dann ins Diagramm klicken. Fügen Sie die Literale über ihr Kontextmenü
(**Literal hinzufügen**) oder über die Tabelle **Literale** der Eigenschaften hinzu.

## Assoziationsklasse

**Notation**: eine Klasse, die durch eine **gestrichelte Linie** an eine Assoziation gebunden ist: Die Assoziation
hat die Eigenschaften einer Klasse (Attribute, Operationen). Beispiel: `Enrolment` zwischen `Student` und `Course`,
mit der Note `grade`.

**Erstellen**: Werkzeug **Assoziationsklasse** (X), dann von einer Klasse zur anderen ziehen (oder beide anklicken).
Slyum zeichnet die Assoziation und darunter, in ihrer Mitte, die Klasse, verbunden durch die gestrichelte Linie. Das
Ende der gestrichelten Linie gleitet entlang der Assoziation: Ziehen Sie es, um es zu platzieren.

Eine Assoziationsklasse kann Ende einer anderen Assoziation sein, auch einer, die ihre eigene Assoziationsklasse
hat, aber nie Ende ihrer eigenen Assoziation, auch nicht indirekt (über die Assoziation einer an sie gebundenen
Assoziationsklasse).

## Einen Klassifizierer bearbeiten

- **Umbenennen**: Doppelklicken Sie auf seinen Namen, oder wählen Sie ihn aus und drücken Sie F2 oder die
  Eingabetaste; oder bearbeiten Sie **Name** in den Eigenschaften.
- **Grösse ändern**: Ziehen Sie seine rechte untere Ecke. Ein Klassifizierer wird von selbst breiter, wenn ein Name
  oder ein Mitglied nicht mehr hineinpasst; **Breite anpassen** (Kontextmenü, oder Menü Diagramm für die Auswahl) gibt
  ihm die Breite seiner Texte.
- **Farbe**: **Farbe…** (Menü Bearbeiten, Kontextmenü oder Symbolleiste) wählt seine Farbe; **Zuletzt verwendete
  Farben** bietet die zuletzt gewählten Farben erneut an; **Standardfarbe** gibt ihm die Farbe der Einstellungen
  zurück.
- **Duplizieren**: Bearbeiten › **Duplizieren** (⌘D unter macOS, sonst Ctrl+D), die Symbolleiste oder das
  Kontextmenü. Jede Kopie hat den Namen, die Mitglieder, die Grösse, die Farbe und die Anzeige ihres Originals, einen
  Rasterschritt tiefer und weiter rechts, und ist ausgewählt. Ihre Beziehungen werden nicht kopiert; eine
  Assoziationsklasse wird als Klasse kopiert.
- **Ausblenden oder löschen**: siehe [Diagramme und Projekte](08-diagrams-and-projects.md).

## Kontextmenü eines Klassifizierers

Klicken Sie mit der rechten Maustaste auf einen Klassifizierer (unter macOS mit einer Maustaste: Ctrl+Klick):

- **Attribut hinzufügen**, **Operation hinzufügen** (Klasse, Schnittstelle) oder **Literal hinzufügen**
  (Aufzählung);
- **Abstrakt** (Klasse, angekreuzt, wenn sie abstrakt ist);
- **Breite anpassen**, **Duplizieren**;
- **Anordnen**: ausrichten und Reihenfolge (siehe [Anordnung](07-layout.md));
- **Neue Notiz**: erstellt eine Notiz, die bereits mit dem Klassifizierer verbunden ist (siehe
  [Notizen](06-notes.md));
- **Farbe…**, **Zuletzt verwendete Farben**, **Standardfarbe**;
- **Aus diesem Diagramm ausblenden**, **Löschen**.

## Was angezeigt wird

Die Eigenschaften des Projekts (nichts ausgewählt) bestimmen, wie alle Klassifizierer gezeichnet werden:

| Eigenschaft | Möglichkeiten |
|-------------|---------------|
| Angezeigte Abschnitte | Attribute und Operationen, Nur Attribute, Nur Operationen, Nur Name |
| Angezeigte Parameter | Namen und Typen, Nur Typen, Nur Namen, Keine |
| Literale der Aufzählungen anzeigen | ja / nein |
| Typen anzeigen | ja / nein |

Diese Einstellungen ändern nur die Zeichnung, nie das Modell. Ein neues Projekt beginnt mit der Anzeige, die in den
[Einstellungen](11-settings.md#neue-projekte) gewählt ist.
