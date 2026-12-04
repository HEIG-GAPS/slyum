# 10. Projekte von Slyum 5

[Inhalt](README.md) · Zurück: [Exportieren und drucken](09-export-and-print.md) · Weiter:
[Einstellungen](11-settings.md)

Slyum 6 öffnet jede `.sly`-Datei, die von Slyum 1.x bis 5.x gespeichert wurde, und konvertiert sie in sein neues
Format, `.slyum`.

> **Achtung**: Ein konvertiertes Projekt kann **von Slyum 5 nicht mehr geöffnet werden**. Behalten Sie die Kopie der
> Originaldatei, wenn Sie oder Ihre Studierenden Slyum 5 noch benötigen.

## Eine Datei von Slyum 5 öffnen

1. **Datei › Öffnen…** und die `.sly`-Datei wählen.
2. Slyum fragt: *«Name» ins neue Format konvertieren?* und erinnert daran, dass das Projekt, einmal konvertiert und
   gespeichert, von Slyum 5 nicht mehr geöffnet werden kann. Wählen Sie **Konvertieren** oder **Abbrechen**.
3. Bevor irgendetwas geschrieben wird, legt Slyum eine **Kopie der Originaldatei** daneben an, mit dem Namen
   `<Name> (Slyum 5).sly`. Kann in ihren Ordner nicht geschrieben werden, kommt die Kopie in die Sicherungen des
   Datenordners von Slyum.
4. Das Projekt öffnet sich als Projekt mit einem Klassendiagramm der UML 1.4. Die Statusleiste nennt die Kopie.
5. **Speichern** Sie das Projekt, um es im neuen Format als `.slyum`-Datei zu behalten.

Die ursprüngliche `.sly`-Datei wird **nie verändert oder gelöscht**. Solange das Projekt nicht gespeichert ist,
erinnert Sie Slyum beim Schliessen daran, dass es noch nicht im neuen Format gespeichert ist.

## Korrekturen

Die alten Dateien können enthalten, was Slyum 6 ablehnt. Slyum korrigiert dann das Projekt und listet die Korrekturen
im Fenster *Einige Elemente wurden korrigiert* auf:

- **Name korrigiert**, **Typ korrigiert**: Ein Name oder ein Typ, der eine Regel verletzte (zum Beispiel ein
  Leerzeichen), wird korrigiert;
- **Element ausgelassen**: Ein Element, das auf ein fehlendes Element verweist oder eine Regel der UML verletzt, wird
  ausgelassen;
- ein Projekt ohne Ansicht erhält ein Diagramm mit allen Klassifizierern.

## Einen ganzen Ordner konvertieren

**Datei › Alte Projekte konvertieren…** konvertiert alle `.sly`-Dateien eines Ordners auf einmal:

1. Wählen Sie den Ordner.
2. Slyum erinnert daran, dass die konvertierten Projekte von Slyum 5 nicht mehr geöffnet werden können. Wählen Sie
   **Ordner konvertieren**.
3. Jede `.sly`-Datei wird daneben ins neue Format konvertiert, nach einer Kopie des Originals.
4. Am Ende meldet Slyum, wie viele Dateien konvertiert wurden, bereits konvertiert waren oder fehlgeschlagen sind.
