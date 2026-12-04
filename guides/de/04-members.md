# 4. Mitglieder

[Inhalt](README.md) · Zurück: [Klassifizierer](03-classifiers.md) · Weiter: [Beziehungen](05-relations.md)

Die Mitglieder eines Klassifizierers sind seine **Attribute**, seine **Operationen** (Konstruktoren inbegriffen) mit
ihren **Parametern** und, bei einer Aufzählung, seine **Literale**.

## Notation

| Mitglied | Notation der UML 1.4 | Beispiel |
|----------|----------------------|----------|
| Attribut | `Sichtbarkeit Name : Typ` | `- name : String` |
| Konstantes Attribut | gefolgt von `{const}` | `+ MAX : int {const}` |
| Operation | `Sichtbarkeit Name(Parameter) : Rückgabetyp` | `+ area(scale : double) : double` |
| Statisches Mitglied (Klassenbereich) | <u>unterstrichen</u> | <u>`+ count : int`</u> |
| Abstrakte Operation | *kursiv* | *`+ draw() : void`* |
| Literal | sein Name | `RED` |

**Sichtbarkeit**:

| Symbol | Sichtbarkeit | Bedeutung |
|--------|--------------|-----------|
| `+` | Öffentlich | überall sichtbar |
| `#` | Geschützt | in der Klasse und ihren Nachkommen sichtbar |
| `-` | Privat | nur in der Klasse sichtbar |
| `~` | Paket | im Paket sichtbar |

Nur eine abstrakte Klasse kann eine abstrakte Operation haben; die Operationen einer Schnittstelle sind immer
abstrakt. Ein Konstruktor ist weder statisch noch abstrakt und hat keinen Rückgabetyp.

## Ein Mitglied hinzufügen

- **Kontextmenü** des Klassifizierers: **Attribut hinzufügen**, **Operation hinzufügen** oder **Literal
  hinzufügen**. Das neue Mitglied ist zur Eingabe bereit.
- **Eigenschaften**: Die Tabellen **Attribute**, **Operationen** und **Literale** haben die Schaltflächen
  **Hinzufügen**, **Konstruktor hinzufügen** (Operationen), **Duplizieren**, **Nach oben**, **Nach unten** und
  **Entfernen**.

## Ein Mitglied im Diagramm bearbeiten

Doppelklicken Sie auf das Mitglied und geben Sie seinen ganzen Text so ein, wie er im Diagramm steht, dann die
Eingabetaste (Esc bricht ab):

- Attribut: `[Sichtbarkeit] Name [: Typ]`, z. B. `# balance : double`;
- Operation: `[Sichtbarkeit] Name[(Name : Typ, …)] [: Typ]`, z. B. `+ deposit(amount : double) : void`.

Die nicht eingegebenen Teile behalten ihren Wert; die Eingabe der Klammern ersetzt die Parameter. Ein Name oder ein
Typ enthält kein Leerzeichen; die Dimensionen eines Arrays werden `[]` oder `[n]` geschrieben, z. B. `int[]`. Ein
abgelehnter Text bleibt im Feld, umrandet, mit dem Grund in seinem Tooltip.

## Ein Mitglied in den Eigenschaften bearbeiten

Wählen Sie den Klassifizierer aus: Seine Mitglieder werden in Tabellen aufgelistet und direkt darin bearbeitet.

- **Attribute**: Name, Typ, Sichtbarkeit, **Konstant**, **Statisch**.
- **Operationen**: Name, Rückgabetyp, Sichtbarkeit, **Abstrakt**, **Statisch**. Wählen Sie eine Operation aus, um
  ihre Parameter in der Tabelle **Parameter der ausgewählten Operation** (Name und Typ) aufzulisten, mit der
  Schaltfläche zum Hinzufügen eines Parameters.
- **Literale**: ihre Namen.

Tab geht zum nächsten Namen oder Typ. Ein abgelehnter Name oder Typ wird unter seiner Tabelle erklärt.

## Kontextmenü eines Mitglieds

Klicken Sie im Diagramm mit der rechten Maustaste auf ein Mitglied:

| Mitglied | Einträge |
|----------|----------|
| Attribut | **Statisch**, **Nach oben**, **Nach unten** |
| Operation | **Statisch**, **Abstrakt** (nicht in einer Schnittstelle, deren Operationen immer abstrakt sind), **Nach oben**, **Nach unten** |
| Konstruktor, Literal | **Nach oben**, **Nach unten** |

**Statisch** macht das Mitglied zu einem Mitglied des Klassenbereichs (unterstrichen), oder nicht; **Abstrakt** macht
die Operation abstrakt (kursiv), oder nicht; **Nach oben** und **Nach unten** ändern seinen Platz in seinem
Abschnitt.

## Geerbte Operationen

Um einer Klasse die Operationen ihrer Eltern hinzuzufügen, verwenden Sie **Überschreibungen und Implementierungen…**
auf ihrer Generalisierung oder Realisierung (siehe
[Beziehungen](05-relations.md#überschreibungen-und-implementierungen)).
