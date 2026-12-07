# 1. Erste Schritte

[Inhalt](README.md) · Weiter: [Das Fenster](02-window.md)

## Slyum installieren

Laden Sie das Installationsprogramm Ihres Systems von den
[Versionen von Slyum auf GitHub](https://github.com/HEIG-GAPS/slyum/releases/latest) herunter:

| System | Installationsprogramm |
|--------|-----------------------|
| macOS (Apple silicon oder Intel) | `.dmg` |
| Windows (x64) | `.msi` |
| Linux (x64 oder ARM) | `.deb` oder `.rpm` |

Die Installationsprogramme enthalten Java: Sonst wird nichts benötigt. Slyum funktioniert ohne Netzwerkzugang; es
sucht nur auf GitHub nach neuen Versionen (siehe [Updates](13-updates.md)) und sendet nie etwas über Sie oder Ihre
Projekte.

Slyum spricht Deutsch, Englisch, Französisch und Italienisch, gewählt nach der Sprache Ihres Systems.

## Ihr erstes Diagramm

Beim Öffnen zeigt Slyum ein neues Projekt mit einem leeren Diagramm, «Hauptdiagramm».

1. Drücken Sie **C** (oder wählen Sie das Werkzeug **Klasse** in der Symbolleiste) und klicken Sie dann ins
   Diagramm: Eine Klasse erscheint, ihr Name ist zur Eingabe bereit. Geben Sie `Person` ein, dann die Eingabetaste.
2. Klicken Sie mit der rechten Maustaste auf die Klasse und wählen Sie **Attribut hinzufügen**. Geben Sie
   `- name : String` ein, dann die Eingabetaste.
3. Erstellen Sie ebenso eine zweite Klasse, `Address`.
4. Drücken Sie **A** (Werkzeug **Assoziation**) und ziehen Sie dann von `Person` zu `Address` (oder klicken Sie die
   eine, dann die andere an): Die Assoziation wird gezeichnet.
5. Doppelklicken Sie auf eine Multiplizität oder eine Rolle an einem Ende der Assoziation, um sie einzugeben, z. B.
   `0..*`.

Nach jeder Erstellung kehrt Slyum zum Werkzeug **Auswahl** (V) zurück; Esc bricht eine laufende Erstellung ab.

Jede Änderung kann mit Bearbeiten › Rückgängig rückgängig gemacht werden (⌘Z unter macOS, sonst Ctrl+Z).

## Speichern und öffnen

- **Datei › Speichern** (⌘S / Ctrl+S) speichert das Projekt. Ein Projekt von Slyum 6 ist eine einzige Datei mit der
  Endung `.slyum`. **Datei › Speichern unter…** speichert es unter einem anderen Namen.
- **Datei › Öffnen…** (⌘O / Ctrl+O) öffnet ein Projekt `.slyum` oder eine `.sly`-Datei von Slyum 5 (siehe
  [Projekte von Slyum 5](10-old-projects.md)). Eine auf ein Fenster von Slyum gezogene Datei wird ebenfalls
  geöffnet.
- Unter Windows und Linux öffnet ein Doppelklick auf eine `.slyum`- oder `.sly`-Datei sie in Slyum. Unter macOS
  startet ein Doppelklick Slyum, öffnet die Datei aber noch nicht: Ziehen Sie sie auf das Fenster, oder verwenden Sie
  **Datei › Öffnen…**.
- **Datei › Zuletzt verwendete Projekte** listet die zuletzt geöffneten Projekte auf; **Liste leeren** leert sie.
- **Datei › Neues Projekt** (⌘N / Ctrl+N) beginnt ein leeres Projekt; **Datei › Neues Fenster** (⇧⌘N /
  Ctrl+Shift+N) öffnet ein weiteres Fenster, um an zwei Projekten gleichzeitig zu arbeiten.
- **Datei › Im Finder zeigen** (macOS), **Im Explorer zeigen** (Windows) oder **In der Dateiverwaltung zeigen**
  (Linux) öffnet den Ordner des Projekts; ein nie gespeichertes Projekt hat noch keinen Ordner, und Slyum weist darauf
  hin.

Wenn Sie ein Fenster mit ungespeicherten Änderungen schliessen, fragt Slyum, ob sie gespeichert werden sollen
(**Speichern**, **Nicht speichern**, **Abbrechen**).

Wird die Datei des geöffneten Projekts von einem anderen Programm geändert (einer anderen Instanz von Slyum, einem
synchronisierten Ordner, einer Versionsverwaltung), fragt Slyum, sobald sein Fenster wieder in den Vordergrund kommt,
*„Name“ erneut öffnen?*: **Erneut öffnen** zeigt die Änderungen. Enthält das Fenster ungespeicherte Änderungen, warnt
Slyum, dass sie beim erneuten Öffnen verloren gehen.

## Hilfe erhalten

- **Hilfe › Slyum-Hilfe** (F1 unter Windows und Linux) öffnet dieses Handbuch in der Sprache der Oberfläche.
- **Hilfe › Neuerungen** zeigt die Hinweise zur installierten Version auf GitHub.
- **Hilfe › Problem melden…** öffnet die Issues von Slyum auf GitHub in Ihrem Browser.
