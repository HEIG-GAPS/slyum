# 1. Getting started

[Contents](README.md) · Next: [The window](02-window.md)

## Install Slyum

Download the installer of your system from the
[releases of Slyum on GitHub](https://github.com/HEIG-GAPS/slyum/releases/latest):

| System | Installer |
|--------|-----------|
| macOS (Apple silicon or Intel) | `.dmg` |
| Windows (x64) | `.msi` |
| Linux (x64 or ARM) | `.deb` or `.rpm` |

The installers include Java: nothing else is needed. Slyum works without network access; it only looks for new
versions on GitHub (see [Updates](13-updates.md)) and never sends anything about you or your projects.

Slyum speaks English, French, German and Italian, chosen from the language of your system.

## Your first diagram

When Slyum opens, it shows a new project with an empty diagram, “Main diagram”.

1. Press **C** (or choose the tool **Class** in the tool bar), then click in the diagram: a class appears, its name
   ready to be typed. Type `Person`, then press Enter.
2. Right-click the class and choose **Add an attribute**. Type `- name : String`, then Enter.
3. Create a second class, `Address`, the same way.
4. Press **A** (tool **Association**), then drag from `Person` to `Address` (or click one, then the other): the
   association is drawn.
5. Double-click a multiplicity or a role at an end of the association to type it, e.g. `0..*`.
After each creation, Slyum comes back to the tool **Select** (V); Escape cancels a creation in progress.

Every change can be undone with Edit › Undo (⌘Z on macOS, Ctrl+Z elsewhere).

## Save and open

- **File › Save** (⌘S / Ctrl+S) saves the project. A project of Slyum 6 is a single file with the extension
  `.slyum`. **File › Save as…** saves it under another name.
- **File › Open…** (⌘O / Ctrl+O) opens a project, `.slyum`, or a `.sly` file of Slyum 5 (see
  [Projects of Slyum 5](10-old-projects.md)). A file dragged onto a window of Slyum opens too.
- On Windows and Linux, a double-click on a `.slyum` or `.sly` file opens it in Slyum. On macOS, a double-click
  starts Slyum but does not open the file yet: drag it onto the window, or use **File › Open…**.
- **File › Recent projects** lists the projects opened lately; **Clear the list** empties it.
- **File › New project** (⌘N / Ctrl+N) starts an empty project; **File › New window** (⇧⌘N / Ctrl+Shift+N) opens
  another window, to work on two projects at once.
- **File › Show in Finder** (macOS), **Show in Explorer** (Windows) or **Show in the file manager** (Linux) opens
  the folder of the project; a project never saved has no folder yet, and Slyum says so.

When you close a window with unsaved changes, Slyum asks whether to save them (**Save**, **Don’t save**, **Cancel**).

If the file of the open project is changed by another program (another copy of Slyum, a synchronisation folder, a
version control tool), Slyum asks, when its window comes back to the front, *Open “name” again?*: **Open again**
shows the changes. When the window holds unsaved changes, Slyum warns that opening the file again loses them.

## Getting help

- **Help › Slyum help** (F1 on Windows and Linux) opens this manual in the language of the interface.
- **Help › What’s new** shows the notes of the installed version on GitHub.
- **Help › Report an issue…** opens the issues of Slyum on GitHub, in your browser.
