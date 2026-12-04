# 2. The window

[Contents](README.md) · Previous: [Getting started](01-getting-started.md) · Next: [Classifiers](03-classifiers.md)

The window of Slyum has five parts.

| Part | Place | Role |
|------|-------|------|
| Menu bar | top of the window (top of the screen on macOS) | every command |
| Tool bar | under the menus | the tools of creation, undo, redo, delete, colours, duplicate, search |
| Project tree | left | the diagrams, classifiers and relations of the project |
| Diagram | centre, one tab per open diagram | the drawing, edited with the mouse and the keyboard |
| Properties panel | right, full height | the properties of the selection, or of the project when nothing is selected |

A status bar at the bottom tells the number of selected elements, the zoom and explains the action in progress.

## Menus

| Menu | Content |
|------|---------|
| **File** | New project, New window, Open…, Recent projects, Save, Save as…, Show in Finder (macOS) / Show in Explorer (Windows) / Show in the file manager (Linux), Export, Page setup…, Print…, Convert old projects…, Close window; Quit (Exit on Windows). On macOS, **Settings…** is here too. |
| **Edit** | Undo, Redo, Select all, Select none, Colour…, Recent colours, Duplicate, Hide from this diagram, Delete, Find…, Find next, Find previous. On Linux, **Preferences…** is here too. |
| **View** | Zoom in, Zoom out, Actual size, Fit the diagram, Zoom to the selection, Project tree, Properties, Diagram only, Grid, Full screen. |
| **Diagram** | New diagram, Rename the diagram…, Delete the diagram…, Grid spacing, Adjust the width, Arrange, Reverse the direction, Overrides and implementations…, then every tool of creation. |
| **Tools** | Windows only: **Options…**. |
| **Help** | Slyum help, What’s new, Check for updates…, Project page, Report an issue…, About Slyum. |

The settings are therefore in **File › Settings…** on macOS, **Tools › Options…** on Windows and
**Edit › Preferences…** on Linux (see [Settings](11-settings.md)).

## Tools

A tool is chosen from the tool bar, from the Diagram menu, or by pressing its letter while the diagram has the focus.

| Tool | Letter | Use |
|------|--------|-----|
| Select | V | select, move, resize, edit |
| Class | C | click where the class goes |
| Interface | I | click where the interface goes |
| Enumeration | E | click where the enumeration goes |
| Association class | X | drag from a class to another |
| Generalization | G | drag from the child to the parent |
| Inner class | T | drag from the inner class to the enclosing class |
| Association | A | drag from a class to another |
| Aggregation | R | drag from the aggregate (the whole) to the part |
| Composition | P | drag from the aggregate (the whole) to the part |
| N-ary association | M | click each class (at least three), then Enter |
| Dependency | D | drag from the client to the supplier |
| Note | N | click where the note goes |
| Link a note | L | drag from the note to an element |

A link can also be drawn by two clicks instead of a drag: one on its first element, one on its second.

## Project tree

The tree lists, under the project:

- **Diagrams**: each with a tag giving its notation and type, e.g. `[UML 1.4 · classes]`. Double-click a diagram, or
  select it and press Enter, to open it; F2 or its context menu renames it.
- **Classifiers** and **Relations**: every element of the model, whether it is shown in a diagram or not. Selecting
  one selects it in the diagram. Its context menu **Add to the current diagram** shows it in the open diagram; you can
  also drag it into the diagram.

## Properties panel

The panel edits the selection:

- **Nothing selected**: the properties of the project (Name, Description, Authors, Title block in the exports and
  printing, the display of the classifiers) and of the open diagram (Version).
- **A classifier**: its Name; for a class or an interface, its Visibility; for a class, Abstract; then the tables of
  its members (see [Members](04-members.md)).
- **A binary association**: its Name, its Kind, its Navigability, and for each end its Role and Multiplicity (see
  [Relations](05-relations.md)). **A dependency**: its Label.
- **Several elements**: “*n* elements selected”, above the properties of the project.

## Panels

View › **Project tree** (⌃⌘S on macOS, Alt+1 elsewhere) and View › **Properties** (⌥⌘I, Alt+2) show or hide each
panel; View › **Diagram only** (⌥⌘0, Alt+0) hides both to give the whole window to the diagram. Drag the border of a
panel to change its width. Slyum remembers the widths and which panels are shown.

View › **Full screen** (⌃⌘F, F11) fills the screen.
