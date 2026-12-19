# Slyum

Slyum is a desktop editor of modelling diagrams, designed for teaching. It keeps only the useful elements, its
interface is quick to learn and its diagrams are pleasant to read. Today it edits the **class diagrams of UML**,
drawn in the notation of UML 2.5.1, the latest version of UML.

Slyum is developed at the HEIG-VD and published under the [MIT licence](LICENSE).

> **Version 6 in progress.** Slyum is being rewritten with JavaFX (see
> [the migration plan](doc/javafx-migration-plan.md)). The projects of Slyum 6 use a new file format: a `.sly` file of
> Slyum 5 is converted when it is opened, and the converted project can no longer be opened by Slyum 5. The original
> file is never modified, and a copy of it is kept.

## Downloads

- [Latest release](https://github.com/HEIG-GAPS/slyum/releases/latest)
- [All releases](https://github.com/HEIG-GAPS/slyum/releases), including the pre-releases of version 6 (tags
  `slyum-X.Y.Z-alpha.N`, `-beta.N`, `-rc.N`)

The installers include Java, nothing else is needed:

| System | Architectures | Installer |
|--------|---------------|-----------|
| macOS | Apple silicon (aarch64), Intel (x64) | `.dmg` |
| Windows | x64 | `.msi` |
| Linux | x64, aarch64 | `.deb` and `.rpm` |

The application is installed as **Slyum 6** (package `slyum6` on Linux): its name holds its major version, so that it
is installed next to Slyum 5 instead of replacing it.

Slyum looks for a new release at start-up (this can be turned off in the settings) and on request from the Help menu.
It then downloads the installer of your system, checks it and opens it. The pre-releases are never offered by this
automatic update.

## Features

- **Class diagrams of UML 2.5.1**: classes, interfaces, enumerations, association classes; attributes, operations,
  constructors («Create»), receptions («signal») and literals, in the whole notation of UML 2.5.1, typed in the
  diagram: visibility, derived attribute (`/`), type, multiplicity, default value, class scope, abstraction
  (`{abstract}`), the modifiers of an attribute (`{readOnly}`, `{ordered}`, `{id}`, `{subsets …}`…), the properties
  of an operation (`{query}`, `{redefines …}`…) and the direction and properties of a parameter; binary and n-ary
  associations with their roles, cardinalities (multiplicities) and navigability, aggregations, compositions, generalizations, dependencies, inner classes; notes attached to the
  elements, their text wrapped at their width and written with a simple subset of Markdown: `**bold**`, `*italic*` or
  `_italic_`, `` `code` `` and bullet lists (lines starting with `- ` or `* `).
- **Projects**: a project holds one model and several diagrams (views) of it; an element can be hidden from a diagram
  without being deleted from the model, and a classifier is added to a diagram from the tree (context menu or drag),
  with its relations to the classifiers shown; a relation appears by itself in every diagram that shows its
  classifiers, an association class with its association, and once hidden it is shown again from the tree in the same
  way. The notes belong to the project too: a note is shown by
  several diagrams, added to one from the tree, with the same text and the same attachments everywhere, its line to
  an element drawn wherever both are shown. The tree of the project lists the diagrams, each with the tag of its
  notation and type (e.g. "[UML · classes]"), the classifiers and the relations, each with the icon of its kind, and
  the notes, those that the current diagram does not show being dimmed, those that no diagram shows being red and
  deleted from the project by their context menu; selecting one brings it into view in the diagram; a new diagram is
  named after its type ("Class diagram"); a diagram is opened by a click in the tree, added from the context menu of
  the group of the diagrams, renamed by a double-click on it or on its tab, F2 or a context menu, and duplicated
  (the copy shows the same elements, its layout evolving on its own) or deleted from its context
  menu; the items of the Diagram menu that rename and delete name the diagram shown.
- **Editing**: tools chosen from the tool bar, the Diagram menu or a single letter; the names and members are edited in
  place, the shadow of a new class following the pointer as in Slyum 5; a relation is drawn by a drag or by two
  clicks, an n-ary association by a click on each of its classes then a click on the background or Enter, its roles
  and cardinalities edited in place at its classes or in its properties; an existing class becomes the association class of an association by a drag from one to the other with the
  association class tool; links, the dashed lines of the association classes and the lines of the notes are moved by
  a drag on a segment and bent from the context menu, the name, roles and cardinalities of a link are moved by a drag
  and follow it, kept off its line and off the elements, and a generalization is routed automatically with right
  angles; an end of a selected relation dragged onto another classifier attaches the relation to it, when UML allows it;
  a selected link shows the boxes of its labels, the empty name and roles included, edited in place by a
  double-click; the elements snap to a grid of dots whose spacing is
  chosen per diagram, their width and height fill whole steps of it, and the ends of the links and the bends of the
  automatic routes follow it; the properties panel, on the right of the diagram, edits
  the selection, and lists the attributes, operations, parameters, receptions or literals of a classifier in tables to
  edit, add, duplicate, reorder and remove them, the member selected showing every other part in its details; the context menu of a member makes it static or abstract and moves it;
  classifiers are duplicated (Ctrl+D) with their members; a part of a diagram, its classifiers, the relations shown
  between them and its notes, is copied (Ctrl+C) and pasted (Ctrl+V) into another diagram of the
  project, which shows the same elements; the selection is aligned and brought to the front or sent
  to the back (Diagram › Arrange); a relation is reversed; the operations inherited by a class are chosen and added to
  it (Overrides and implementations); a note is attached to an element from its context menu; undo and redo of every
  change, the current diagram staying in front.
- **Colours**: each element has its colour, chosen in a palette that offers its default colour too, or reset to
  its default on request; a new class is cream, as in Slyum 5, or of the colour chosen in the settings; the
  colours used the most by the project, then the last chosen (three by default, up to ten), are offered again by the Edit menu, the context menu and the tool bar.
- **Display**: zoom by the menus (to fit the diagram or the selection), Ctrl/⌘ and the wheel, or a pinch of a
  touchpad; the display of the attributes,
  operations and parameters is chosen per project, and the compartments of a class per diagram (context menu or
  properties); light and dark appearance, following the system or not; the lines
  jump over each other where they cross (their size, or none, chosen in the settings); the project tree and the properties panel keep their widths, and are hidden,
  alone or together to show the diagram only, from the View menu, a shortcut or their button at each end of the tool bar.
- **Search**: a field of the tool bar (Ctrl+F, ⌘F on macOS) finds the elements of the current diagram whose texts
  hold a query, without case nor accent, selects them and centres the diagram on them; F3 or Enter (⌘G on macOS) shows
  the next result.
- **Exports**: PNG, JPEG, SVG, EPS and PDF, drawn exactly as on the screen, without background (transparent), as in
  Slyum 5; a JPEG image, which has no transparency, is on white. The file proposed is named after the project, the
  diagram and its version, in the folder of the project.
- **Title block**: the exports and the printed diagrams have a frame and, at the bottom right, a title block as on a
  technical drawing: the name of the project, the name of the view, the type of the diagram, its version, the authors
  and, when there is one, the description of the project. The authors and the title block (shown by default) are
  properties of the project, the version a property of each diagram, all edited in the properties panel when nothing
  is selected.
- **Printing**: File › Print… (Ctrl+P, ⌘P on macOS) prints the current diagram on one page, as its exports, on white
  paper, reduced to fit the page and in landscape when it is wider than high; File › Page setup… chooses the
  paper, its orientation and its margins for the next printings. On macOS, "Open in Preview" of the PDF menu of the
  print dialog is not supported by Java and sends the page to the printer: choose "Save as PDF…" instead, or
  File › Export › As PDF… for a vector document.
- **Projects of Slyum 5**: every `.sly` file saved by Slyum 1.x to 5.x opens, after a clear warning, and is converted
  into the new format and to UML 2.5.1, the changes made to the model listed; a whole folder can be converted at
  once. A copy of each original file is kept, named `<name> (Slyum 5).sly`. A project of the pre-releases of Slyum 6
  (alphas, 6.0.0-beta.1) opens after the same warning, its changes listed.
- **Settings**: appearance, update check, colour of the new classes, background of the diagrams, colour and opacity
  of the grid, size of the text, jumps of the lines, number of colours offered again, automatic route of the new
  generalizations, messages when a relation cannot be created, display of the members of a new project.
- **Files**: the folder of the project is shown by the file manager of the system; when another program changes the
  content of the file of the open project, Slyum offers to open it again.
- **Help**: the user manual, in the folder [`guides`](guides/README.md), opens on GitHub in the language of the
  interface (Help › Slyum help); Help › What's new shows the notes of the version installed.
- **Native integration**: menu bar, shortcuts, dialogs and folders of each system (macOS, Windows, Linux).
- **Languages**: English, French, German and Italian, chosen from the language of the system.
- **Offline**: Slyum works without network access. Its only network calls are the check of the releases on GitHub
  (a pre-release is offered the newer pre-releases too) and the download of an installer; nothing about the user or the projects is ever sent.

## Building from the sources

### Requirements

- **JDK 25** (`JAVA_HOME` pointing to it).
- **Apache Maven 3.9** or later.

JavaFX is downloaded by Maven, for the system running the build.

### Commands

| Task | Command |
|------|---------|
| Run the application | `mvn compile javafx:run` |
| Check the style | `mvn checkstyle:check` |
| Run the tests | `mvn test` |
| Full quality gate (style, tests, coverage, Javadoc) | `mvn clean verify` |
| Build the installer of the current system | `mvn -P installer clean verify` |
| Look for outdated dependencies and plugins | `mvn versions:display-dependency-updates versions:display-plugin-updates` |

The installer is written to `target/installer/dist/`. `jpackage` cannot cross-compile: each installer is built on its
own system (the GitHub workflow `release.yml` builds all of them on a version tag). The installed application can be
checked with its smoke test: `Slyum --smoke-test`.

The tests of the user interface run without a display (TestFX with Monocle), and never touch the settings of the
user: they use the folder `target/test-data`.

### Contributing

The rules of the project (architecture, quality gate, tests, documentation, languages) are in [`AGENTS.md`](AGENTS.md),
those of the user interface in [`DESIGN.md`](DESIGN.md). Every change passes `mvn clean verify`: no Checkstyle
violation, every test green, the coverage threshold of Jacoco met, the Javadoc without warning.

Bugs and suggestions: [issues on GitHub](https://github.com/HEIG-GAPS/slyum/issues).

## Architecture

Slyum is a single Java module, `ch.heig.sipa.slyum`, in layers: the user interface depends on the services, which
depend on the model, never the opposite.

| Package | Role |
|---------|------|
| `model` | The project (diagrams, layout of the elements, notes) and the UML class model; no JavaFX |
| `history` | Undo and redo |
| `geometry` | Points, rectangles, colours |
| `render` | The drawing surface (`Painter`) and the figures of the diagrams, shared by the screen and the exports (SVG, EPS, PDF, PNG) |
| `persistence` | The project format, the import of the `.sly` files, the settings and the folders of the user |
| `update` | The automatic update from the releases on GitHub |
| `app` | The JavaFX application: main window, diagram view, tree, properties panel, dialogs, texts |

## Dependencies

Their versions are in [`pom.xml`](pom.xml).

| Dependency | Scope | Role |
|------------|-------|------|
| JavaFX (`javafx-controls`, `javafx-fxml`) | runtime | User interface |
| Apache PDFBox | runtime | Export of a diagram as PDF |
| commonmark-java | runtime | Notes of a release, in Markdown, shown by the offer of an update |
| JUnit Jupiter | test | Unit tests |
| TestFX, Monocle | test | Tests of the user interface, without display |

## Licence

Copyright © 2011-2026, HEIG-VD. Released under the [MIT licence](LICENSE).
