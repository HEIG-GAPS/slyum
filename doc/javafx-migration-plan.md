# Migration plan — from Swing to JavaFX

This plan drives the migration of Slyum from Swing (version 5.x) to JavaFX 25 (version 6.0). It applies the rules
of [`AGENTS.md`](../AGENTS.md) and [`DESIGN.md`](../DESIGN.md). It is updated at the end of every phase: status of
the phase, decisions taken, gaps discovered.

---

## 1. Starting point

State of `master` at the start of the migration (version 5.1.3-SNAPSHOT):

| Package | Files | Lines | Swing / AWT | Role |
|---|---|---|---|---|
| `classDiagram` | 37 | 4 700 | 5 files | UML model, name validation; calls the UI through singletons (`Slyum`, `PanelClassDiagram`, `GraphicView`) |
| `change` | 22 | 1 000 | 3 files | Undo / redo (`Change` singleton), buffers that restore the model **and** the graphic components |
| `utility` | 11 | 1 500 | 7 files | Helpers, dialogs, icons, file watching |
| `update` | 3 | 370 | 1 file | Update check: GitHub API with Jackson, semver4j, `github-api`; a dialog that redirects to the release page |
| `graphic` | 65 | 14 800 | 58 files | Retained-mode graphic components (entities, relations, text boxes, grips, factories) painted with `Graphics2D` by `GraphicView`; exports with Batik (SVG), FOP (PDF, EPS) |
| `swing` | 71 | 15 000 | 64 files | Main window, menus, toolbars, project tree, properties panel, views in tabs, dialogs, `.sly` reader (`XMLParser`, SAX) and writer, settings (`PropertyLoader`), recent projects |
| **Total** | **212** | **37 200** | **138 files** | |

Other observations:

- Packages without a root (`classDiagram`, `swing`…), no module, Java 25 already required by `pom.xml`.
- Tests: a single JUnit 4 test (`Tests/utility/UtilityTest.java`), no coverage; Checkstyle not bound to the build.
- Legacy build files: `build-slyum.xml` (Ant), `tools/appbundler-1.0.jar`, `proguard_app.conf`, `SlyumUpdater/`,
  `bin/` (released binaries in the repository).
- No internationalization: texts in English, hard-coded.
- Settings in `Application Support/Slyum` (macOS), `%APPDATA%\Slyum` (Windows), `~/.Slyum` (Linux).
- `src/main/resources/fonts/segoeui.ttf`: font of Microsoft, not redistributable.
- The branch `copilot/migrate-project-to-javafx` (kept, not merged) mixes Swing containers and JavaFX painting through
  `SwingFXUtils`, with features stubbed out (vector exports, names of the entities, context menus): it is not used as
  a base. The migration restarts from `master` on the branch `javafx-migration`.

---

## 2. Target

- Module `ch.heig.sipa.slyum`, packages of [`AGENTS.md`](../AGENTS.md) §1: `model`, `history`, `geometry`, `render`,
  `persistence`, `update` without any graphical toolkit; `app` in JavaFX. No Swing, no AWT: the module does not
  require `java.desktop`.
- Same features as 5.x, on the notion of **project** ([`AGENTS.md`](../AGENTS.md) §1): a project holds models and
  diagrams; the model is split into `model.project` (common core and layout of the diagrams) and `model.uml` (the
  class diagram of 5.x), so that the other diagrams and notations of the roadmap (§7) plug into the same framework.
- A new **project format** (ZIP + `project.xml`, versioned); the `.sly` files of every released version are
  **imported** (read only) and converted into it, one by one or a whole folder at once. The original files are never
  modified.
- The diagram is drawn on a JavaFX `Canvas` through a `Painter`; the exports SVG, EPS and PDF use the same `Painter`
  on other back-ends, without Batik nor FOP.
- Automatic update taken from Jass Tournament: check of the latest release on GitHub, download of the installer of the
  platform, verification of its SHA-256, opening of the installer.
- Installers for the six targets of [`AGENTS.md`](../AGENTS.md) §7, built by GitHub Actions on a tag.
- Interface in four languages (fr-CH, de-CH, it-CH, en-GB), native on macOS, Windows and Linux ([`DESIGN.md`](../DESIGN.md)).

---

## 3. Strategy

The migration is a **reimplementation guided by the legacy code**, layer by layer. The legacy graphic layer is
tangled with the Swing singletons (main window, diagram panel, history) and specific to the class diagram, while the
roadmap (§7) needs a framework shared by several notations: porting it file by file would cost as much as rewriting
it, without reaching the rules of [`AGENTS.md`](../AGENTS.md). The legacy sources are kept, not compiled, under
`legacy/` as the reference of the behaviour; what they hold of value is **kept and moved**: the UML model and its
validation, the notation of each element, the algorithms of the graphic components (routing of the relations, grips,
magnetic anchors, layout of the text boxes), the reading of the `.sly` files. Their dependencies on Swing / AWT are
replaced by:

| Swing / AWT | Replacement |
|---|---|
| `java.awt.Point`, `Rectangle`, `Dimension`, `Polygon`, `geom.*` | `geometry.Point`, `Rectangle`, `Dimension`, `Polygon`, `Line` (same mutable API subset, so that the arithmetic of the components is kept) |
| `java.awt.Color` | `geometry.Rgb` (record, ARGB), converted to `javafx.scene.paint.Color` by the `app` |
| `Graphics2D` | `render.Painter` (lines, rectangles, round rectangles, polygons, ellipses, text, strokes and dashes, transforms, clip, alpha) |
| `FontMetrics` | `render.TextMeasurer` (width, ascent, descent, line height of a `render.FontSpec`), measured by JavaFX `Text` in the `app` |
| `JComponent.paintComponent`, `repaint(Rectangle)` | `app.diagram.DiagramView` (a `ScrollPane` holding the `Canvas`), redrawn after each change |
| `MouseListener`, `MouseMotionListener` | The JavaFX `MouseEvent`, `ScrollEvent`, `ZoomEvent` and `ContextMenuEvent`, handled by `DiagramView`, their position divided by the zoom |
| `JPopupMenu`, `JMenuItem` | `ContextMenu`, `MenuItem` built by `DiagramView`, calling the same methods as the menu bar |
| `JTextField` over a text box | `TextField` in an overlay `Pane` above the canvas |
| `JFrame`, `JMenuBar`, `JToolBar`, `JSplitPane`, `JTabbedPane`, `JTree`, `JTable` | `Stage`, `MenuBar` (system menu bar on macOS), `ToolBar`, `SplitPane`, `TabPane`, `TreeView`, `TableView` |
| `JOptionPane`, `JDialog`, `JFileChooser`, `JColorChooser` | `Alert`, `Dialog`, `FileChooser`, `ColorPicker`, through `Dialogs` |
| `java.util.Observable` / `Observer` | Typed listeners (`Consumer<…>` or small interfaces) |
| `ImageIO`, `BufferedImage` | `Canvas.snapshot` + a PNG encoder of `render` (no `javafx-swing`) |
| `java.awt.print` | `javafx.print.PrinterJob` |
| `java.awt.datatransfer` (clipboard) | `javafx.scene.input.Clipboard` |
| Batik, FOP | `render.export.SvgPainter`, `EpsPainter`, `PdfPainter` (PDFBox), `PngEncoder`, driven by `DiagramExport` |
| Jackson, `github-api`, semver4j, `maven-model` | `java.net.http.HttpClient`, the `update` package of Jass Tournament, `version.properties` filtered by Maven |

Each phase ends with a project that **compiles and passes `mvn clean verify`**; from phase 3 on, the application
starts and is usable. `legacy/` is deleted at the end of the migration, once every feature has its replacement: the
two toolkits never run together.

---

## 4. Phases

### Phase 0 — Foundations

- Branch `javafx-migration` from `master`; submodule `wiki/`.
- `AGENTS.md`, `DESIGN.md`, this plan; `LICENSE` (MIT), `changelog.md`.
- `pom.xml`: coordinates `ch.heig.sipa:slyum:6.0.0-SNAPSHOT`; JavaFX 25; JUnit Jupiter, TestFX, Monocle; Checkstyle
  (`slyum_java_checks.xml`) bound to `validate`; Jacoco with the ratchet of [`AGENTS.md`](../AGENTS.md) §4.3; Javadoc
  in `verify`; enforcer (Maven ≥ 3.9.0, Java 25); resources filtered (`version.properties`); `javafx:run`.
- Removal of the legacy build files: `build-slyum.xml`, `tools/`, `proguard_app.conf`, `SlyumUpdater/`, `bin/`,
  `Tests/` (its test ported to JUnit Jupiter), `.checkstyle`, `gaps_idea_style.xml`, `slyum.iml`.

### Phase 1 — Repackaging and toolkit-free core

- `git mv` of every package under `ch.heig.sipa.slyum` (`classDiagram` → `model.uml`, `change` → `history`, …); `model.project` (project, diagrams, layout of the elements) introduced, so that the graphic components read and write their geometry in the model, the
  history of the files kept.
- `geometry` (`Point`, `Rectangle`, `Dimension`, `Polygon`, `Line`, `Rgb`) and `render` (`Painter`, `FontSpec`,
  `TextMeasurer`, `Stroke`) with their tests.
- The model and the history without Swing / AWT nor calls to the UI: the singletons `Slyum`, `PanelClassDiagram` and
  the static calls of `GraphicView` are replaced by listeners (`ModelListener`, `HistoryListener`) registered by the
  `app`.

### Phase 2 — Diagram on a JavaFX canvas

- `graphic` → `render.uml` (figures painted through `Painter`) and `app.diagram` (events of JavaFX).
- `DiagramView` (canvas, scroll, zoom, grid, rubber band), `FxPainter`, `FxTextMeasurer`.
- Context menus (`ContextMenu`) and inline edition (`TextField` overlay).
- Factories of the tools (creation of the entities and the relations by click / drag).
- Keyboard of the diagram ([`DESIGN.md`](../DESIGN.md) §7, §10).

### Phase 3 — Application shell

- `Launcher` (does not extend `Application`), `SlyumApplication`, `AppContext` (data folder, locale, clock, natives,
  updater), `SmokeTest`.
- Main window ([`DESIGN.md`](../DESIGN.md) §6): menu bar per system, toolbars, project tree (`TreeView`), views in tabs
  (`TabPane`), properties panel per kind of element, status bar.
- `Dialogs` (alerts, file choosers, colour chooser, through natives replaced in the tests), dialogs of the views,
  overrides and implementations, settings, about.
- One window per project (File › New window), unsaved changes on close and on quit, recent projects, drag and drop,
  full screen.
- Theme: light / dark / system, accent of the system, high contrast, reduced motion.
- Settings: `persistence.SettingsStore` (`settings.properties` in the data folder of [`DESIGN.md`](../DESIGN.md) §2.5),
  keys of 5.x read once from the legacy folder (`~/.Slyum` on Linux) when the new one does not exist.

### Phase 4 — Persistence, exports, printing

- Project format: XSD, reader and writer (StAX, XXE disabled, ZIP entries checked, atomic save), format version 1.
- Importer of the legacy `.sly` files (`persistence.legacy`, StAX) into a project; before the conversion, a warning that the converted project no longer opens in Slyum 5.x and an automatic copy of the original (`<name> (Slyum 5).sly`, [`AGENTS.md`](../AGENTS.md) §1); File › Open accepts both formats,
  a `.sly` opens as an unsaved project ("Save" asks where to write the new file); File › Convert old projects… converts
  a folder of `.sly` files, with a report. Tests with `.sly` files of the released versions in `src/test/resources`.
- Exports: PNG (snapshot, scale chosen), SVG, EPS, PDF (PDFBox), copy of the selection to the clipboard as an image.
- Printing and page setup through `javafx.print`.

### Phase 5 — Internationalization

- Every text in `ch/heig/sipa/slyum/app/messages*.properties` (en-GB default, fr-CH, de-CH, it-CH), `Languages`,
  `Messages`, mnemonics; Checkstyle `Translation`.
- Error messages of the name validation and of the reader localized through codes.

### Phase 6 — Automatic update

- Port of the package `update` of Jass Tournament: `Updater`, `GitHubUpdater` (latest release of `HEIG-GAPS/slyum`,
  `SHA256SUMS` and `release-notes.md` of its assets, HTTPS only, installer downloaded into the folder of the updates and
  checked against its digest, folder emptied at the next check), `Version` (accepts the tags `slyum-x.y.z`; a
  qualifier `alpha.N`, `beta.N` or `rc.N` makes a pre-release, which reads the feed of the releases and is offered the
  newer pre-releases and releases; any other qualifier makes a development version, which never looks for an update), `Target` (installer of the six targets), `Release`,
  `UpdateException` + `UpdateError`.
- `UpdateController` (check at start-up if enabled in the settings, nothing shown on failure; Help › Check for
  updates…, with a message when up to date or offline; offer with the notes rendered by `Markdown`; download with
  progress and cancellation; the installer opened once the projects are saved, then quit).
- Removal of Jackson, `github-api`, semver4j, `maven-model`, `imgscalr`, Batik, FOP.

### Phase 7 — Packaging and CI

- Profiles `installer` and `installer-<os>-<arch>` (`jlink`, `jpackage`), `src/packaging/*.args`, icons, file
  association `.sly`, desktop entry on Linux.
- `.github/workflows/`: `ci.yml` (quality gate), `codeql.yml`, `dependency-review.yml`, `release.yml` (matrix of the
  six targets, smoke test, `SHA256SUMS`, `release-notes.md` from `changelog.md`, release on the tag `slyum-x.y.z`).
- `.gitlab-ci.yml`: quality gate, SAST, Secret Detection, `github_sync` (snapshot without the private paths).

### Pre-releases

As soon as the application starts and opens, edits and saves a project (end of phase 4), pre-releases are published
on GitHub ([`AGENTS.md`](../AGENTS.md) §7): `slyum-6.0.0-alpha.N` while features of 5.x are missing, up to
`alpha.4`, the last alpha (decided 2026-12-10); then `-beta.N`, from `beta.1`, which bring the class diagram to a
100 % conformance with UML 2.5.1; then `-rc.N`; 6.0.0 is released once the class diagram is conformant. Each one is tagged on GitLab (protected tag), published by
`github_sync`, built by `release.yml` and marked as a pre-release on GitHub, with notes warning that the converted
`.sly` files no longer open in Slyum 5.x.

### Phase 8 — Tests, documentation, release

- Tests up to the threshold of [`AGENTS.md`](../AGENTS.md) §4.3 (ratchet then 80 %), TestFX on the main scenarios
  (create a class, a relation, edit, undo, save, open, export).
- `README.md` (requirements, build, run, package, features, dependencies), `changelog.md`, wiki (architecture,
  format `.sly`, rendering, update — in French, with Mermaid diagrams).
- Release 6.0.0.

---

## 5. Risks and decisions

| Topic | Risk / decision | Status |
|---|---|---|
| Opening from the Finder | JavaFX has no open-file events on macOS; `java.awt.Desktop` receives them only when AWT starts before JavaFX, which breaks the menu bar of the system, `apple.laf.useScreenMenuBar` and NSMenuFX not restoring it (tested 2026-12-07, JDK 25.0.5.1, JavaFX 25.0.5.1 and 27.0.1.1) | Limitation accepted (decided 2026-12-07, [`DESIGN.md`](../DESIGN.md) §14): tested again with each update of the JDK or of JavaFX |
| Text measure | `Graphics2D` and JavaFX measure text differently: the widths of the entities change slightly; the saved bounds of 5.x stay valid (the entities are resized to their content when needed) | Accepted |
| Clean diagram | 5.x had Edit › Clean diagram and a setting to clean the diagrams when a project is opened, which removed the graphic components left without an element | Dropped (decided 2026-12-07): an element removed from the model is hidden from every diagram with its relations and the lines of its notes, the reader of the project format rejects a reference to a missing element, and the importer of `.sly` files ignores the components without an element |
| Gradients | 5.x paints the entities and the background with optional gradients | Dropped (decided 2026-12-04): the classifiers are filled with their colour |
| EPS export | Batik + FOP removed; a simple PostScript back-end (`EpsPainter`) replaces them | Kept |
| Shortcuts | Some shortcuts of 5.x conflict with the conventions of the systems ([`DESIGN.md`](../DESIGN.md) §14) | Decided (2026-11-30): the shortcuts of each system |
| Name of the project format | Extension of the new format and MIME type, used by the file associations of the installers | Decided (2026-11-30): `.slyum`, `application/x-slyum-project` |
| Version of UML | Two versions of UML side by side (1.4 complete, then 2.5.1) or the latest one only | Decided (2026-12-07): the latest version of UML, 2.5.1; the older diagrams converted when they are opened, without loss, never blocked; the diagrams other than the class diagram not implemented in UML 1.4 |
| Types of the UML diagrams | Identifier of the UML notation and of its types: with a version (`uml14`, `uml25`) or without | Decided (2026-12-07): without version, notation `uml`, class diagram `uml.class`; `uml14.class`, written by 6.0.0-alpha.1, is still read as `uml.class`, the format version unchanged (an exception granted for the alpha) |
| Notations of UML 1.4 | Notations of UML 1.4 taught at the HEIG-VD that must stay drawable once UML 2.5.1 is implemented (active class, physical components) | Decided (2026-12-10): none kept, Slyum follows UML 2.5.1; the class diagram of UML 2.5.1 supported completely ([`uml-class-diagram-plan.md`](uml-class-diagram-plan.md)) |
| Sources of truth of the new notations | Merise (reference work), MADS (reference work), Entity-relationship (reference), PowerDesigner (formats and versions) | Decision of the maintainer pending ([`AGENTS.md`](../AGENTS.md) §2) |
| Windows on ARM | JavaFX publishes no `win-aarch64` artifact on Maven Central (25.0.5.1 up to 28-ea checked): no installer `windows-aarch64` can be built; the job is commented out in `release.yml` | Decision of the maintainer pending (another JavaFX distribution, or the target dropped) |
| GitLab CI | Runner tag (`docker`?) and the variables `GITHUB_SYNC_TOKEN`, `GITHUB_SYNC_NAME`, `GITHUB_SYNC_EMAIL` to create; tags `slyum-*` protected | To do by the maintainer |
| Updater of 5.x | The installed 5.x versions read the latest release on GitHub and take the version after `slyum-` in its tag: the tags keep this form, so that 5.x users are told about 6.0 | Kept |
| Coverage | 37 000 lines with almost no test: the threshold is a ratchet ([`AGENTS.md`](../AGENTS.md) §4.3) | Accepted |

---

## 6. Progress

| Phase | Status |
|---|---|
| 0 — Foundations | Done: documents, wiki submodule, `pom.xml`, Checkstyle, legacy build files removed, legacy sources under `legacy/`; automatic update (phase 6, core) ported from Jass Tournament with its tests |
| 1 — Repackaging and toolkit-free core | Done for `geometry`, `model.uml` (100 % covered), `model.project`; integrity gaps of the model listed in §8 |
| 2 — Diagram on a JavaFX canvas | First version: `render` (Painter, figures of the classifiers, links, notes, n-ary associations, hit test), `app.diagram` (canvas, selection, move, resize, tools, two-click links, inline edition, context menu, zoom) |
| 3 — Application shell | First version: `Launcher`, `SlyumApplication`, `MainWindow` (menus per system, tools, tree, tabs, properties, status bar, recent projects, drag and drop, settings, about), `Session` with undo/redo by snapshots, conversion with warning and copy, folder conversion, search (#113), duplicate, printing and page setup; the remaining features of 5.x ported on 2026-12-04 (alignment, order of drawing, reversal of a relation, overrides and implementations, note attached, flags and order of a member from the diagram, zoom to the selection, folder of the project, file changed elsewhere, user manual in `guides/` and notes of the version, the settings of the diagrams); "Clean diagram" (no layout of a missing element can remain, decided 2026-12-07), the grips mode, the zoom presets and the copy as an image dropped |
| 4 — Persistence, exports, printing | Done: `.sly` importer (41 files of 2011–2023), project format (ZIP + XSD, lossless round trip of every file), conversion with copy, folder conversion, exports PNG/SVG/EPS/PDF (`render.export`, 100 % covered), printing on one page through `javafx.print` (`Printing`, printer of the system behind `Dialogs.Natives`) |
| 5 — Internationalization | Bundles en-GB, fr-CH, de-CH, it-CH (330 keys) |
| 6 — Automatic update | Core done (package `update`, tests); `UpdateController` with the application |
| 7 — Packaging and CI | Written: profiles `installer*`, `src/packaging/`, GitHub workflows, `.gitlab-ci.yml` with `github_sync`; macOS app image built locally; first real run on GitHub pending (needs the application) |
| 8 — Tests, documentation, release | Whole bundle covered (Jacoco 2026-12-09: 100 % of the branches, 99.7 % of the instructions, only the adapters of the printing uncovered, TestFX scenarios of the main window, the diagram, the panels, the dialogs and the update included); coverage ratchet at 0.99; README, wiki, removal of `legacy/` to do |
| 9 — MCP server (§10) | To do in 6.1.0; dependency to decide |

---

## 7. Roadmap after the migration

Decided by the maintainer on 2026-11-29, MADS added on 2026-12-01, the step "UML 1.4 complete" dropped on
2026-12-07 for the latest version of UML, the versions fixed on 2026-12-10 (the entity-relationship diagrams before
MADS), the MCP server brought forward to 6.1.0 and the following versions moved by one minor on 2026-12-15 ([`AGENTS.md`](../AGENTS.md) §1). Each step starts
with the table of the rules of its notation in [`AGENTS.md`](../AGENTS.md) §2, citing its source of truth; the details
of each step are specified with the maintainer before it starts.

| Step | Content | Prerequisites | Version |
|---|---|---|---|
| R1 — Projects | Project explorer (models, diagrams), several diagrams per project, a model element shown in several diagrams, diagram of a given type created from the project; started: the diagrams form a flat typed list (decided 2026-12-01), each with its `DiagramType` (notation and kind) saved in the project format and shown as a tag in the tree, the UML 1.4 class diagram being the only type yet | Phases 1–4 (model `model.project`, project format) | 6.0.0 |
| R2 — UML 2.5.1 | The latest version of UML, followed by Slyum (decided 2026-12-07): the model `model.uml` brought to UML 2.5.1; the class diagram first, the UML 1.4 class diagrams (`.slyum` and `.sly`) converted when they are opened, without loss, the changes of their model listed to the user (keywords of dependency removed by 2.5.1, compositions, arrays…; the notation changes are not listed, decision D18 of the plan of the betas), following the plan of the betas, [`uml-class-diagram-plan.md`](uml-class-diagram-plan.md); then the other structure diagrams (object, package, composite structure, component, deployment, profile) and the behaviour diagrams (use case, activity, state machine, sequence, communication, timing, interaction overview), none of them in UML 1.4 | R1 | 6.0.0 (class diagram, the betas), 6.2.0 (the other diagrams) |
| MCP server (§10) | `slyum --mcp`: an AI agent creates, changes and exports the diagrams of Slyum, the UML class diagram first | 6.0.0; dependency decided | 6.1.0 |
| R3 — Merise | Model `model.merise`: MCD (entities, associations, cardinalities, CIF), MLD and MPD derived from the MCD, treatment models (MCT, MOT); generation of SQL if requested | R1; source of truth fixed | 6.3.0 |
| R4 — PowerDesigner import | Importers of the conceptual and physical models of PowerDesigner into a Merise project | R3; formats and versions fixed | 6.3.0 |
| R5 — Entity-relationship | Model `model.er`: entities, relationships, attributes, keys, cardinalities, weak entities, in the notation of the reference fixed | R1; source of truth fixed | 6.4.0 |
| R6 — MADS | Model `model.mads`, in the notation of the reference work fixed by the maintainer; its types of diagram added to `DiagramType` | R1; source of truth fixed | 6.5.0 |

---

## 8. Gaps found in the model (fixed)

Found by the tests of `model.uml`, fixed on 2026-12-04 with a test naming each rule:

- The setters of the relations (`Role.setEntity`, `Inheritance`, `InnerClass`, `Dependency`,
  `AssociationClass.setAssociation`, `Multi.addEntity`) check that the classifier or the association is in the model
  (`UNKNOWN_ELEMENT`), as `ClassModel.add`.
- An association class is never an end of its own association, even through other association classes
  (`ASSOCIATION_CLASS_CYCLE`); it may be an end of another association with its own association class (decided by the
  maintainer). An end of an n-ary association cannot take the classifier of another end (`DUPLICATE_ELEMENT`).
- `InterfaceEntity.addAttribute`/`addMethod` check the position before changing the member.
- `Method.setAbstract(false)` is refused on an operation of an interface (`CONCRETE_METHOD_IN_INTERFACE`).
- No classifier inherits from itself, directly or through a cycle of generalizations (`INHERITANCE_CYCLE`).

## 9. Issues of GitHub

The open issues of `github.com/HEIG-GAPS/slyum` (read on 2026-11-29) are taken into account by the migration: each
one is fixed by the new version, or planned. An issue is closed on GitHub with the release that fixes it, its number
cited in `changelog.md`: the release workflow closes the open issues cited in the notes of the release.

| Issue | Subject | Status in 6.0 |
|---|---|---|
| #58 | Open a project by opening its file | Fixed on Windows and Linux: file associations of the installers (`.slyum`, `.sly`) and file given on the command line; on macOS, a double-click starts Slyum without opening the file, a limitation of JavaFX ([`DESIGN.md`](../DESIGN.md) §14) |
| #84 | Notifications of the model sent too often | Fixed by the architecture: typed listeners, one refresh per change, one snapshot per action; checked by a test of the rename (`PropertiesPanelTest`) and cited in `changelog.md`, to be closed by the next release |
| #96 | Elements sorted in the saved file | Fixed: the project format writes the elements by identifier, the same project always as the same bytes (`ProjectWriter`, fixed ZIP date) |
| #108 | Notes on several lines | Fixed: a note is edited in a text area (Shortcut+Enter validates) and drawn line by line; formatted text (bold, lists) not planned |
| #113 | Search of the elements | Done in phase 3: Ctrl+F searches the current diagram, F3 or Ctrl+G the next result ([`DESIGN.md`](../DESIGN.md) §10); the conflict with the shortcut of the PDF export of 5.x disappears |
| #115 | Automatic width of a classifier | Fixed: the height follows the content, the width grows after an edition when a text no longer fits (never narrowed automatically); "Adjust the width" kept |
| #116 | Notes shared between diagrams | Fixed in 6.0.0-alpha.4: a note belongs to the project and may be shown by several diagrams, with the same text and attachments (format version 2); cited in `changelog.md`, to be closed by the release |
| #117 | Reset the colour of an element | Fixed: context menu "Default colour" |
| #119 | Removing a class from a view deleted its relations from the project | Fixed by the separation of "Hide from this diagram" (the element stays in the project) and "Delete" (from the project, every diagram); when the element is shown by other diagrams, Delete asks which one is meant (phase 3) |
| #122 | The constant attributes lost when a file is opened again | Fixed: Slyum 5.x wrote `const="false"` for every attribute (the field of its superclass); the project format saves `constant`, tested by the round trip; the files already damaged by 5.x cannot be recovered |
| #123 | A click on a class with the association tool linked it to itself | Fixed: a link is drawn by a drag, or by a click on each of its two elements; a link of a classifier with itself needs two clicks on it |

---

## 10. MCP server — driving Slyum from an AI agent

Requested by the maintainer on 2026-11-29: an AI agent can drive Slyum to produce diagrams, through the Model Context
Protocol (MCP).

- **Transport**: standard input and output only (`slyum --mcp`, the process launched by the agent), so that Slyum
  stays an offline application ([`AGENTS.md`](../AGENTS.md) §5): no port opened, no network.
- **Package** `ch.heig.sipa.slyum.mcp`, pure Java (no JavaFX): it works on the same model, persistence and rendering
  as the application, so that a diagram made by an agent opens in the application exactly as drawn.
- **Tools** (first set): create, open (project format or `.sly`, converted) and save a project; list and describe the
  elements of the model; add, rename and remove classifiers, members and relations; add a diagram, show or hide an
  element in it, place it; lay out a diagram automatically; export a diagram (SVG, PDF, EPS). **Resources**: the
  project as text (model and diagrams). Every tool validates its arguments with the rules of the model and answers
  with the codes of `ValidationError`.
- **Text measures without JavaFX**: the exports of the server measure the texts with the metrics of the bundled font
  (read by FontBox), so that the layout matches the application.
- **Dependency**: the official MCP Java SDK (`io.modelcontextprotocol.sdk:mcp`, MIT) or a small JSON-RPC layer of our
  own; the SDK brings Jackson and Reactor: **decision of the maintainer pending** after the review of CVEs and licences
  ([`AGENTS.md`](../AGENTS.md) §5).
- **Security**: the tools read and write only the files whose paths the agent gives, inside the folders allowed by
  the command line (`--mcp --allow <folder>`); no execution of content, the same limits of size as the application.
- **Order**: version 6.1.0 (decided by the maintainer, 2026-12-15), once the class diagram is conformant (6.0.0) and
  before the other diagrams of UML and the other notations, which are added to the server as they come.
