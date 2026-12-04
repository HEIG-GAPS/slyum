# 5. Beziehungen

[Inhalt](README.md) · Zurück: [Mitglieder](04-members.md) · Weiter: [Notizen](06-notes.md)

## Eine Beziehung zeichnen

Wählen Sie das Werkzeug der Beziehung und **ziehen** Sie dann vom ersten Klassifizierer zum zweiten, oder **klicken**
Sie den ersten, dann den zweiten an. Bei den gerichteten Beziehungen zählt die Reihenfolge: Sie steht in der Tabelle
unten. Slyum kehrt danach zum Werkzeug **Auswahl** zurück; Esc bricht eine begonnene Beziehung ab.

Verletzt die Beziehung eine Regel der UML (zum Beispiel eine Schnittstelle, die von einer Klasse erbt), wird sie
nicht erstellt, und Slyum erklärt den Grund in einer Meldung, oder nur in der Statusleiste, wenn **Erklären, warum
eine Beziehung nicht erstellt werden kann** in den [Einstellungen](11-settings.md) ausgeschaltet ist.

## Notation und Werkzeuge

| Beziehung | Notation der UML 1.4 | Werkzeug | Ziehen |
|-----------|----------------------|----------|--------|
| Assoziation | durchgezogene Linie; Name in der Mitte; Rollenname und Multiplizität an jedem Ende; ein Pfeil zeigt die Navigierbarkeit | Assoziation (A) | von einer Klasse zur anderen |
| Aggregation | Assoziation mit einer **leeren Raute** am Ende des Aggregats (des Ganzen) | Aggregation (R) | vom Ganzen zum Teil |
| Komposition | Assoziation mit einer **gefüllten Raute** am Ende des Aggregats (des Ganzen); das Teil lebt und stirbt mit ihm | Komposition (P) | vom Ganzen zum Teil |
| N-äre Assoziation | eine **Raute**, durch eine Linie mit jeder Klasse verbunden (drei oder mehr) | N-äre Assoziation (M) | jede Klasse anklicken, dann die Eingabetaste |
| Generalisierung | durchgezogene Linie mit einem **leeren Dreieck** zum Elternteil hin | Generalisierung (G) | vom Kind zum Elternteil |
| Realisierung | **gestrichelte** Linie mit einem leeren Dreieck zur Schnittstelle hin | Generalisierung (G) | von der Klasse zur Schnittstelle |
| Abhängigkeit | **gestrichelte** Linie mit einem **offenen Pfeil** zum Lieferanten hin | Abhängigkeit (D) | vom Client zum Lieferanten |
| Innere Klasse | Linie mit einem **eingekreisten Kreuz** (⊕) am Ende der umschliessenden Klasse | Innere Klasse (T) | von der inneren Klasse zur umschliessenden Klasse |

Eine Realisierung ist eine Generalisierung von einer Klasse zu einer Schnittstelle: Slyum zeichnet sie von selbst
gestrichelt. Eine Generalisierung zwischen zwei Schnittstellen bleibt durchgezogen, wie es die UML 1.4 verlangt. Eine
Schnittstelle kann nicht von einer Klasse erben, eine Aufzählung nimmt an keiner Generalisierung teil, und ein
Klassifizierer kann nicht von sich selbst erben, weder direkt noch über andere Generalisierungen.

Die Striche unterscheiden sich: lang für die Abhängigkeiten und die Realisierungen, mittel für die Linie einer
Assoziationsklasse, kurz für die Linien der Notizen.

## Assoziationen: Rollen, Multiplizitäten, Navigierbarkeit

**Multiplizität**: wie viele Objekte an diesem Ende teilnehmen: `untere..obere`, `*` für keine obere Grenze.

| Multiplizität | Bedeutung |
|---------------|-----------|
| `1` | genau eines |
| `0..1` | keines oder eines |
| `0..*` oder `*` | beliebig viele |
| `1..*` | mindestens eines |
| `2..5` | zwei bis fünf |

Die untere Grenze darf die obere nicht überschreiten.

**Bearbeiten**: Doppelklicken Sie im Diagramm auf den Namen der Assoziation, eine Rolle oder eine Multiplizität, um
sie einzugeben; oder wählen Sie die Assoziation aus und bearbeiten Sie in den Eigenschaften:

- **Name**;
- **Art**: Assoziation, Aggregation oder Komposition: Eine Assoziation wird zu einer Aggregation oder einer
  Komposition, ohne neu gezeichnet zu werden;
- **Navigierbarkeit**: In beide Richtungen, Von Ende 1 zu Ende 2, Von Ende 2 zu Ende 1;
- für jedes Ende («Ende 1: *Klasse*»): **Rolle** und **Multiplizität**.

## N-äre Assoziation

Klicken Sie mit dem Werkzeug **N-äre Assoziation** (M) jede zu verbindende Klasse an, mindestens drei: Ein zweiter
Klick auf eine Klasse lässt sie wieder weg. Drücken Sie die **Eingabetaste**, um die Assoziation zu erstellen, Esc, um
abzubrechen. Die Statusleiste erklärt jeden Schritt.

## Abhängigkeit

Eine Abhängigkeit hat eine **Beschriftung**, bearbeitet durch einen Doppelklick oder in den Eigenschaften, z. B. ein
Stereotyp wie `«use»`.

## Kontextmenü einer Beziehung

Klicken Sie mit der rechten Maustaste auf eine Beziehung:

- **Knick hinzufügen**, **Knick entfernen**: siehe [Anordnung](07-layout.md#knicke);
- **Automatischer Verlauf** (Generalisierung): zeichnet sie neu mit rechten Winkeln;
- **Richtung umkehren** (Beziehung zwischen zwei Klassifizierern, keine n-äre Assoziation): siehe unten;
- **Überschreibungen und Implementierungen…** (Generalisierung, Realisierung): siehe unten;
- **Neue Notiz**: erstellt eine Notiz, die bereits mit der Beziehung verbunden ist;
- **Farbe…**, **Zuletzt verwendete Farben**, **Standardfarbe**;
- **Aus diesem Diagramm ausblenden**, **Löschen**.

## Richtung umkehren

**Richtung umkehren** (Kontextmenü der Beziehung oder Menü Diagramm) vertauscht die Klassifizierer ihrer beiden
Enden, z. B. um eine verkehrt herum gezeichnete Generalisierung umzudrehen. Die Rollennamen, die Multiplizitäten, die
Raute einer Aggregation oder einer Komposition und die Navigierbarkeit bleiben an ihrem Ende. Eine Generalisierung,
deren Umkehrung eine Schnittstelle von einer Klasse erben liesse, wird abgelehnt.

## Überschreibungen und Implementierungen

Auf einer Generalisierung oder einer Realisierung öffnet **Überschreibungen und Implementierungen…** (Kontextmenü
oder Menü Diagramm) ein Fenster, das mit je einem Kontrollkästchen die Operationen auflistet, die das Kind von seinem
Elternteil und von allen Vorfahren des Elternteils erbt; Konstruktoren und statische Operationen werden nicht
aufgelistet. Jede Zeile lautet `Operation — Besitzer`; eine abstrakte Operation fügt *abstrakt: zu implementieren*
hinzu. Die Operationen, die das Kind bereits hat, sind angekreuzt.

**Anwenden** fügt dem Kind die angekreuzten Operationen hinzu (konkret in einer konkreten Klasse, abstrakt in einer
abstrakten Klasse oder einer Schnittstelle) und entfernt die nicht angekreuzten. Die Änderung kann rückgängig gemacht
werden. Haben das Elternteil und seine Vorfahren keine solche Operation, meldet Slyum *Nichts zu überschreiben*.

## Linienbrücken

Wo sich zwei Linien desselben Stils kreuzen, springt die später gezeichnete Linie mit einem kleinen Halbkreis über die
andere, auf dem Bildschirm und in den Exporten. Eine Generalisierung springt nicht über eine andere Generalisierung.
Die Brücken und ihre Grösse werden in den [Einstellungen](11-settings.md) gewählt.
