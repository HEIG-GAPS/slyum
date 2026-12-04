# 10. Projects of Slyum 5

[Contents](README.md) · Previous: [Export and print](09-export-and-print.md) · Next: [Settings](11-settings.md)

Slyum 6 opens every `.sly` file saved by Slyum 1.x to 5.x, and converts it into its new format, `.slyum`.

> **Warning**: a converted project can **no longer be opened by Slyum 5**. Keep the copy of the original file if
> you, or your students, still need Slyum 5.

## Open a file of Slyum 5

1. **File › Open…** and choose the `.sly` file.
2. Slyum asks: *Convert “name” to the new format?* and reminds you that, once converted and saved, the project can no
   longer be opened by Slyum 5. Choose **Convert**, or **Cancel**.
3. Before anything is written, Slyum makes a **copy of the original file** next to it, named
   `<name> (Slyum 5).sly`. When its folder cannot be written, the copy goes to the backups of the data folder of
   Slyum.
4. The project opens, as a project holding one UML 1.4 class diagram. The status bar names the copy.
5. **Save** the project to keep it in the new format, as a `.slyum` file.

The original `.sly` file is **never modified nor deleted**. Until the project is saved, closing it reminds you that it
is not saved in the new format yet.

## Corrections

The old files may hold what Slyum 6 refuses. Slyum then corrects the project and lists the corrections in the window
*Some elements were corrected*:

- **Name corrected**, **Type corrected**: a name or a type that broke a rule (a space, for example) is corrected;
- **Element left out**: an element referring to a missing element, or breaking a rule of UML, is left out;
- a project without a view gets a diagram showing every classifier.

## Convert a whole folder

**File › Convert old projects…** converts every `.sly` file of a folder at once:

1. Choose the folder.
2. Slyum reminds you that the converted projects can no longer be opened by Slyum 5. Choose
   **Convert the folder**.
3. Each `.sly` file is converted into the new format next to it, after a copy of the original.
4. At the end, Slyum tells how many files were converted, were already converted, or failed.
