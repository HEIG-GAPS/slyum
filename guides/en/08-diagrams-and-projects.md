# 8. Diagrams and projects

[Contents](README.md) · Previous: [Layout](07-layout.md) · Next: [Export and print](09-export-and-print.md)

## Model and diagrams

A **project** holds one **model** (the classifiers and the relations) and several **diagrams** of it. A diagram is a
view: it shows some elements of the model, with its own layout. The same class can appear in several diagrams; a
change of its name or of its members is seen in all of them.

Each diagram has a notation and a type, shown as a tag next to its name in the project tree:
`[UML 1.4 · classes]`. The class diagram of UML 1.4 is the only type yet.

## Manage the diagrams

- **Diagram › New diagram**: adds an empty diagram and opens it in a new tab.
- **Diagram › Rename the diagram…**: renames the open diagram; also F2 or the context menu in the project tree, or the
  context menu of its tab.
- **Diagram › Delete the diagram…**: deletes the open diagram after a confirmation. Its elements stay in the project
  and in the other diagrams.
- Open a diagram by a double-click in the project tree (or Enter).

## Add an existing element to a diagram

In the project tree, right-click a classifier or a relation and choose **Add to the current diagram**, or drag it into
the diagram. A classifier comes with its relations to the classifiers already shown, and keeps the size and the colour
it has in another diagram.

## Hide or delete

- **Hide from this diagram** (Edit menu or context menu) removes the selection from the open diagram only: it stays
  in the model and in the other diagrams, and can come back from the project tree.
- **Delete** (⌫ on macOS, Delete elsewhere) removes the selection from the project. When other diagrams show it,
  Slyum asks first: **Delete from the project** or **Cancel**.

## Properties of the project

Select nothing to edit, in the properties panel:

- **Name**, **Description** and **Authors** of the project;
- **Title block in the exports and printing** (ticked by default);
- the display of the classifiers (see [Classifiers](03-classifiers.md#what-is-shown));
- the **Version** of the open diagram.

The name, the description, the authors and the version appear in the title block of the exports and of the printed
diagrams (see [Export and print](09-export-and-print.md)).

## Search

The search field of the tool bar (**Edit › Find…**, ⌘F / Ctrl+F) searches the texts of the open diagram as you type,
without case nor accents: names, stereotypes, attributes, operations, literals, roles, multiplicities, labels and
notes. The element found is selected and the diagram is centred on it; the status bar shows “Result 2 of 5”.

| Command | macOS | Windows, Linux |
|---------|-------|----------------|
| Next result | Enter or ⌘G | Enter, F3 or Ctrl+G |
| Previous result | ⇧Enter or ⇧⌘G | Shift+Enter, Shift+F3 or Ctrl+Shift+G |

## Undo and redo

Every change can be undone: Edit › **Undo** (⌘Z / Ctrl+Z) and Edit › **Redo** (⇧⌘Z / Ctrl+Shift+Z, also Ctrl+Y on
Windows). The menu names the change undone, e.g. “Undo Move”.

## The project file

A project of Slyum 6 is a single `.slyum` file. Its elements are always saved in the same order, which makes it
convenient under version control (Git, for example). A project saved by a newer version of Slyum is refused, with a
message asking to update Slyum.
