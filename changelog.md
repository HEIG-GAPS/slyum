# Changelog

All notable changes of Slyum are recorded here. The section of a version is the notes of its release on GitHub.

## [Unreleased]

## [6.0.0-beta.3] - 2026-12-19

Third beta of Slyum 6, for testing: it is not offered to the users of Slyum 5. It opens and saves the projects of
beta.2 unchanged. A `.sly` file converted and saved by Slyum 6 can no longer be opened by Slyum 5; Slyum keeps a copy
of the original file next to it, named "(Slyum 5)". The application is now named "Slyum 6" and is installed next to
Slyum 5 instead of replacing it: an earlier beta installed as "Slyum" (on macOS, or the package `slyum` on Linux) stays
installed and can be removed. The installers are not signed yet: on macOS, open the application the first time with a
right click › Open; on Windows, choose "More info › Run anyway" when SmartScreen warns.

- **Attributes in UML 2.5.1**: an attribute shows its whole notation, `- /books : Book [0..*] = none {readOnly,
  ordered}`: derived (`/`), multiplicity after the type, default value, and the modifiers `readOnly`, `union`,
  `subsets`, `redefines`, `ordered`, `nonunique`, `seq`, `id` and constraints; the order and the uniqueness are shown
  only when they are not the default (unordered, unique). The whole notation is typed in the diagram too.

- **Operations in UML 2.5.1**: an operation shows the multiplicity of its result and its properties, `{query}`,
  `{redefines …}`, the order and the uniqueness of its result and its constraints, beside `{abstract}`; each parameter
  shows its direction (`out`, `inout`), multiplicity, default value and properties (`ordered`, `nonunique`, `seq`,
  `exception`, `stream`). The whole signature is typed in the diagram too.

- **Receptions**: the receptions of a class, the signals it reacts to, are shown in a compartment below its operations,
  `«signal» + Overdue (days : int)`, hidden with the operations; they are edited in the diagram, moved up or down, and
  found by the search.

- **Details of a member**: the properties panel shows, under the tables of the members, the details of the attribute,
  operation, parameter or reception selected: every part that the tables do not edit, such as the multiplicity, the
  default value, the modifiers, the constraints, the direction of a parameter or the exceptions raised by an
  operation. A class has a table of its receptions, which adds, duplicates, moves and removes them.

- **Compartments aligned**: the first member of a compartment no longer touches the separator above it; every
  compartment keeps the same margin above its first member and below its last one, and the room added to fill whole
  steps of the grid is shared between the top and the bottom of the classifier instead of being left under its last
  member.

- **Sharp diagram**: the diagram is as sharp as the panels around it once scrolled: it was drawn a fraction of a pixel
  away from the pixels of the screen, and blurred.

- **Slyum 6**: the application is named "Slyum 6", so that it no longer replaces Slyum 5 when it is installed: the
  application on macOS, the folder of the installation and the Start menu on Windows, the packages `slyum6` on Linux,
  the window title and the About box. The settings and the recent projects are kept.

- **Icon on macOS**: the icon follows the other applications of macOS: the logo on a square with rounded corners, with
  its margin and shadow, sharp on every screen, Retina included, up to 1024 pixels.

## [6.0.0-beta.2] - 2026-12-18

Second beta of Slyum 6, for testing: it is not offered to the users of Slyum 5. It saves the projects in a new format,
version 3, which holds the model of UML 2.5.1 and which beta.1 cannot open: a project of beta.1 or of an alpha opens
after a warning and its changes are listed. A `.sly` file converted and saved by Slyum 6 can no longer be opened by
Slyum 5; Slyum keeps a copy of the original file next to it, named "(Slyum 5)". The installers are not signed yet: on
macOS, open the application the first time with a right click › Open; on Windows, choose "More info › Run anyway"
when SmartScreen warns.

- **Copy and paste**: the classifiers and the notes selected are copied (Ctrl+C) with the relations shown between them
  and pasted (Ctrl+V) into another diagram of the project, which shows the same elements, never copies of them: the
  tree of the project does not change.

- **Duplicate a diagram**: the Diagram menu, the tree and the tab of a diagram duplicate it: the copy shows the same
  elements, and its layout evolves without changing the one of the original.

- **Elements not shown**: the tree of the project dims the elements and the notes that the current diagram does not
  show, named by a tooltip too; those that no diagram shows are red, and their context menu deletes them from the
  project.

- **Relation moved**: an end of a selected relation is dragged onto another classifier, framed under the pointer, to
  attach the relation to it, with its name, its roles and its cardinalities, in every diagram; an end that UML does not
  allow is refused with its reason. An n-ary association is not concerned.

- **Link of a note**: the tool of the links of the notes attaches a note to an element from the element too, as Slyum 5,
  and not only from the note.

- **Relation selected in the tree**: the diagram scrolls to it, as for a classifier or a note.

- **Groups of the tree**: the groups of the project tree stay expanded or collapsed as they were left after every
  change, e.g. hiding a relation or showing it again, instead of going back to their first state.

- **Offer of an update**: its window keeps a reasonable width, in the middle of the application, whatever the length of
  the notes of the version, instead of spreading over every screen.

- **Colours of the project**: the colours offered again by the Edit menu, the tool bar and the context menu are those
  that the project uses the most, then the last chosen, so that a project opened again finds its palette; their
  number, three by default, is chosen in the settings.

- **Hidden relation**: a relation hidden from a diagram is shown again from the tree, by its context menu or by a
  drag into the diagram; Slyum says so when the diagram does not show its classifiers.

- **Conversion listed**: opening a file of Slyum 5 or a project of a pre-release of Slyum 6 lists the changes that
  UML 2.5.1 asks of its model: a composition made an aggregation, a generalization or a nesting left out, the name of
  an association merged into its association class, a dependency keyword that UML 2.5.1 no longer has, an array of a
  class made a multiplicity (`Student[]` becomes `Student [0..*]`). A project of a pre-release opens after a warning,
  as a file of Slyum 5, and closing it unsaved leaves its file as it was.

- **Association class**: as in UML 2.5.1, an association class is one element, a class and its association with one
  name: deleting it or its line deletes both, its form edits its class and its association, and a class attached to
  an association takes its place. A file of Slyum 5 or of an alpha merges the class and its association, the name of
  the association lost.

- **Diagram selected**: a project opens again on the diagram that was in front when it was closed; Slyum writes it
  into the file on closing, without the changes abandoned, when the file can be written.

- **Note on an association class**: a note attached to a class and to its association, in a file of Slyum 5 or of an
  earlier pre-release or before the class is attached to the association, keeps one line to the association class, the
  first one.

- **Notes of the project**: a note hidden from every diagram stays in the project and in its tree, to be shown again
  in a diagram by dragging it from the tree; deleting it removes it from the project.

- **Project format version 3**: a project is saved in the format version 3, which holds the model of UML 2.5.1 as
  the specification names it, the packages, several models and the notes of the project; the projects of the alphas
  and of beta.1 (format versions 1 and 2) open as before and are saved in the new version, which beta.1 cannot open.

- **Nested classifiers**: as in UML 2.5.1, a classifier is nested in one class or interface only, and never in
  itself, directly or through other classifiers; an enumeration encloses no classifier. A file of Slyum 5 nesting a
  classifier twice keeps its first nesting, the other one listed when it is opened.

- **Kinds of dependency**: the label of a dependency gives its kind and its name, as UML 2.5.1 asks: «use» and the
  stereotypes «Call», «Create», «Instantiate», «Send», «Responsibility» make a usage, «abstraction», «Derive», «Refine»,
  «Trace» an abstraction, «substitute» a substitution, the keyword shown in guillemets before the name; «realize»
  makes a realization, a dashed line with a hollow triangle; any other text is the name of the dependency. A keyword
  is recognized without its guillemets and without case, when a file is opened and when the label is typed; a new
  dependency is a usage, «use», as in Slyum 5.

## [6.0.0-beta.1] - 2026-12-11

First beta of Slyum 6, for testing: it is not offered to the users of Slyum 5. The betas bring the class diagram to
the latest version of UML, 2.5.1; this one draws it in UML 2.5.1 and checks its rules; Slyum 6.0.0 follows once it
fully conforms. A `.sly` file converted and saved by Slyum 6 can no longer be opened by Slyum 5; Slyum keeps a copy of
the original file next to it, named "(Slyum 5)". The installers are not signed yet: on macOS, open the application
the first time with a right click › Open; on Windows, choose "More info › Run anyway" when SmartScreen warns.

- **Class diagram drawn in UML 2.5.1**: the keywords are written between guillemets («interface»), an enumeration
  shows «enumeration», a read-only attribute `{readOnly}` instead of `{const}`, an abstract operation `{abstract}`
  after it instead of italics, an operation without result nothing after its parentheses instead of `: void`, a
  constructor the keyword «Create» and its class as result (`«Create» + Person (name : String) : Person`); the name of
  an interface is upright and its operations, always abstract, are not marked `{abstract}`. The column "Constant" of
  the attributes is named "Read-only". The project files keep their format.
- **Diamonds**: the diamond of an aggregation or of a composition is smaller (16 × 10) than the one of an n-ary
  association, now 30 × 30 when it is created, as UML 2.5.1 asks.
- **Rules of UML 2.5.1**: the whole of a composition has a cardinality of at most 1, and no end of the association of
  an association class specializes it; a change that breaks them is refused with its reason, a kind of association
  refused bringing the list of the properties back to the previous kind. A file of Slyum 5 or of an alpha that breaks
  them still opens: such a composition becomes an aggregation, such a generalization is left out, each correction
  listed for a file of Slyum 5.
- **Operation typed in the diagram**: an operation typed with its parentheses and without type after them has no
  result.
- **Icons in the dark appearance**: the icons of the menus, of the context menu of the diagram and of the tool bar are
  drawn for the dark appearance, their black lines light and their colours lightened, so that they stay visible on a
  dark menu, under the translucency of the menus of macOS too; the menu bar of macOS follows the appearance of the
  system.
- **Texts shortened**: a label, a check box or a radio button of the settings or of the properties too narrow for its
  text shows its whole text in a tooltip, without widening the panel.
- **Loading**: while a project is opened or a file of Slyum 5 converted, the area of the diagrams shows a progress
  indicator with the name of the file.
- **Panel buttons**: a button at the left end of the tool bar shows or hides the project tree, a button at the right
  end the properties panel, so that the diagram can be shown alone in two clicks; their tooltip gives their shortcut.
- **Association class moved with a selection**: after Select All, an association class moved with the other elements
  moves by the same offset as them, no longer twice as far.
- **Colour of an association class**: colouring an association class no longer colours its dashed line to its
  association; the line keeps its colour, which it gets when it is selected itself.
- **Line of an association class moved with a selection**: after Select All, the dashed line of an association class
  moves with its association in every direction; moved horizontally, its end on the association no longer stayed in
  place. A line of a note attached to an association follows it the same way.
- **Grid**: the grid places and sizes the elements: an element moved comes onto the grid, the width and the height of
  the classifiers and of the notes fill whole steps of it, the ends of the links on the borders of the classifiers
  follow it, and the automatic route puts its bends on it.
- **Origin of the diagram**: an element can no longer be moved above nor left of the origin of the diagram, out of
  reach of the scroll bars, with the mouse as with the keyboard.
- **Large diagrams drawn**: the diagram is drawn on a surface of the size of the window, which follows the scroll, so
  that a large diagram, zoomed in, no longer exceeds the size the graphics card can draw and no longer fills the
  console with errors.
- **Large images exported**: a diagram exported as a PNG or a JPEG image is drawn tile by tile, so that a large
  diagram no longer exceeds the size the graphics card can draw.
- **Folder of an export**: the chooser of an export starts in the folder of the project, to save the export next to
  it.
- **Palette of the colour chooser**: the colour chooser shows its palette at once, with the default colour first, which
  gives each selected element back its own default colour, and a picker of any other colour below the palette.
- **Order of the buttons of the panels**: the colour chooser, the settings and the choice of the methods to override
  show Cancel and Apply in the order of the system, Apply at the right on macOS and Linux, as default button.

## [6.0.0-alpha.4] - 2026-12-10

Fourth and last alpha of Slyum 6, for testing: it is not offered to the users of Slyum 5. The next pre-releases, the
betas of 6.0.0, bring the class diagram to the latest version of UML, 2.5.1; Slyum 6.0.0 follows once it conforms.
A `.sly` file converted and saved by Slyum 6 can no longer be opened by Slyum 5; Slyum keeps a copy of the original
file next to it, named "(Slyum 5)". The installers are not signed yet: on macOS, open the application the first time
with a right click › Open; on Windows, choose "More info › Run anyway" when SmartScreen warns.

- **Links moved as in Slyum 5**: a drag on a link, a dashed line of an association class or a line of a note moves its
  segment as a whole, without adding a bend; a bend is added only from the context menu.
- **Labels following their link**: the roles and cardinalities placed on a link follow its ends while it is moved, its
  name its middle; once moved, a label that crosses the line or hides behind an element is moved to the closest free
  place.
- **Boxes of the labels**: as in Slyum 5, a selected link shows each of its labels (name, roles, cardinalities) in a
  grey box joined to its place on the link, the empty name and roles included, so that a double-click edits them in
  place without going through the properties panel.
- **Compartments of a class**: the context menu of a class or an interface (Compartments) and its properties choose
  the compartments it shows in the diagram: those of the project, attributes and operations, attributes only,
  operations only or name only, as in Slyum 5.
- **Cardinality**: the properties and the messages say "cardinality" instead of "multiplicity"; the field is a list of
  the usual cardinalities (1, 0..1, 0..\*, 1..\*) where any other one can be typed.
- **Name of a class centred**: the name of a class showing no compartment is centred vertically.
- **Recent colours of the tool bar**: their buttons have the size and the spacing of the other buttons.
- **Diagrams in the tree**: the context menu of the group of the diagrams adds one, the context menu of a diagram
  deletes it; a click opens a diagram, a double-click on it or on its tab renames it.
- **Name of a new diagram**: a new diagram is named after its type, "Class diagram", numbered when that name is
  taken, instead of "Main diagram".
- **Diagram menu**: its items that rename and delete name the diagram shown, e.g. "Delete “Domain”…", so that the
  diagram they act on is clear when another one is selected in the tree.
- **Name of an export**: the file proposed by an export is named after the project, the diagram and its version,
  e.g. "Library - Domain - 1.2.png".
- **Notes shared by the diagrams** (#116): a note belongs to the project and can be shown by several diagrams, added
  to one from the tree of the project (context menu or drag); its text and the elements it is attached to are the same
  in every diagram, and its line to an element is drawn wherever both are shown, so that attaching it in one diagram
  attaches it in the others. Deleting a note shown elsewhere asks first. The project files are of format version 2;
  those of the previous alphas are read, each note of their own.
- **Tree of the project**: each classifier, relation and note shows the icon of its kind before its name; the notes
  are listed in their own group; a relation no longer has a context menu: it appears by itself in every diagram that
  shows its classifiers, including the diagrams other than the one where it is created, an association class with its
  association and an n-ary association once all its classes are shown.
- **Shadow of a new class**: as in Slyum 5, the shadow of the class, interface or enumeration to create follows the
  pointer while its tool is chosen.
- **Cardinalities of an n-ary association**: as in Slyum 5, the roles and the cardinalities of an n-ary association
  are edited in place at its classes, by a double-click, and in its properties, with its name; they are moved by a
  drag and keep their place when the diamond moves.
- **Labels out of the classes**: a role or a cardinality placed automatically at the end of a link or of a line of an
  n-ary association slides along the line out of its class, instead of hiding behind it when the line leaves the
  class upwards or downwards.
- **End of an n-ary association**: a click on the background of the diagram ends the tool of the n-ary associations,
  creating the association from three classes chosen, giving up with fewer; Enter still creates it.

## [6.0.0-alpha.3] - 2026-12-09

Third pre-release of Slyum 6, for testing: it is not offered to the users of Slyum 5. A `.sly` file converted and
saved by Slyum 6 can no longer be opened by Slyum 5; Slyum keeps a copy of the original file next to it, named
"(Slyum 5)". The installers are not signed yet: on macOS, open the application the first time with a right click ›
Open; on Windows, choose "More info › Run anyway" when SmartScreen warns.

- **Notifications of the model** (#84): a change made by the user, a rename for instance, is notified once to
  the model and refreshes each view once, instead of the five redrawings of an element in Slyum 5.x; a test checks it.
- **Icon in the Linux menus**: the Debian and RPM packages show the icon of Slyum in the menus of the system instead of
  that of Java.
- **Notes of an update in the dark appearance**: the notes of the release offered by an update are written in the
  colour of the text of the appearance, instead of black, unreadable on the dark background; their headings and their
  strong emphasis are bold, their emphasis italic and their code in a monospaced font.
- **Markdown in the notes**: the text of a note is written with a simple subset of Markdown, drawn on the screen and
  in the exports: `**bold**`, `*italic*` or `_italic_`, `` `code` `` (without its back quotes) and bullet lists, a
  line starting with `- ` or `* `; any other text is drawn as written, and the text stored is unchanged.
- **Labels of the links moved**: the name, the roles and the multiplicities of a link are moved by a drag, and follow
  their classifier when it moves; placed automatically, the labels of the end of a link coming from the left are no
  longer drawn under its classifier.
- **Association class placed at its association**: a new association class is placed next to the middle of its
  association, also when the link is drawn by two clicks, instead of under the second class, which hid its dashed
  line.
- **Class attached to an association**: with the association class tool, a drag from an existing class to a binary
  association, or the other way round, makes the class its association class, with its members and its relations; an
  association has one association class at most.
- **Undo with several diagrams**: undo and redo keep the current diagram in front, with its zoom and its scroll,
  instead of showing the last diagram.
- **File changed by another program**: the question to open the file again is asked only when its content changed,
  no longer when a program only touched it or when a save was still in progress on coming back to the window
  (Alt+Tab, Cmd+Tab).
- **Drag from the tree**: an element dragged from the tree of the project onto a diagram is added to it, as before; its
  identifier was lost on the way by JavaFX 25.

## [6.0.0-alpha.2] - 2026-12-07

Second pre-release of Slyum 6, for testing: it is not offered to the users of Slyum 5. A `.sly` file converted and
saved by Slyum 6 can no longer be opened by Slyum 5; Slyum keeps a copy of the original file next to it, named
"(Slyum 5)". The installers are not signed yet: on macOS, open the application the first time with a right click ›
Open; on Windows, choose "More info › Run anyway" when SmartScreen warns.

- **Abstract classes in italics**: the name of an abstract class and the abstract operations are drawn in italics
  again on the screen, the faces bold, italic and bold italic of the font of the diagrams being bundled too.
- **Quicker tooltips**: the tooltips appear after half a second, as on Windows and Linux, instead of a second.
- **Icons on Linux**: the windows show the icon of Slyum instead of that of Java, and the `.slyum` and `.sly` files
  get the icon of Slyum.
- **About**: the window about Slyum is aired: the logo of Slyum beside the name and the version, the description, the
  copyright and the licences, each on its own line; below a separator, the logo of the HEIG-VD beside Close.
- **Clean diagram**: the command Edit › Clean diagram of Slyum 5 and its setting are not taken over: an element
  removed is removed from every diagram with its relations and the lines of its notes, so that no diagram keeps a
  component without an element.
- **Opening a file from the system** (#58): on Windows and Linux, a double-click on a `.slyum` or `.sly` file opens
  it in Slyum. On macOS, a double-click starts Slyum without opening the file, JavaFX not receiving the requests of the
  Finder: drag the file onto the window, or use File › Open….
- **Version of UML**: the tag of a diagram, its accessible name and the title block show the notation without its
  version, "UML · classes", Slyum following from now on the latest version of UML.
- **Type of the diagrams in the project files**: a class diagram is saved with the type `uml.class` instead of
  `uml14.class`. The projects saved by 6.0.0-alpha.1 still open; once saved again, they no longer open in
  6.0.0-alpha.1.

## [6.0.0-alpha.1] - 2026-12-04

First pre-release of Slyum 6, rewritten with JavaFX, for testing: it is not offered to the users of Slyum 5. A `.sly`
file converted and saved by Slyum 6 can no longer be opened by Slyum 5; Slyum keeps a copy of the original file next
to it, named "(Slyum 5)". The installers are not signed yet: on macOS, open the application the first time with a
right click › Open; on Windows, choose "More info › Run anyway" when SmartScreen warns.

- **JavaFX**: the user interface is rewritten with JavaFX, native on macOS, Windows and Linux (menu bar of the
  system, shortcuts, order of the dialog buttons, light and dark appearance).
- **Projects**: a new project format, `.slyum`; the `.sly` files of the previous versions are opened and converted into it, one
  by one or a whole folder at once, without modifying them.
- **Automatic update**: the installer of the new version is downloaded, checked and opened from the application.
- **Installers**: installers for macOS and Linux (Intel/AMD and ARM) and for Windows (Intel/AMD), with Java
  included.
- **Languages**: the interface is available in French, German, Italian and English.
- **Old projects**: before a `.sly` file is converted, Slyum says clearly that the converted project can no longer be
  opened by Slyum 5, and keeps a copy of the original file next to it, named "(Slyum 5)".
- **Pre-releases**: pre-releases of 6.0 are published on GitHub (alpha, beta, release candidate); they are never
  offered to the users of a release, but a pre-release is offered the newer pre-releases and releases by the
  automatic update.
- **Members in the properties**: as in Slyum 5, the properties of a class or an interface list its attributes, its
  operations and the parameters of the selected operation in tables, edited in place (name, type, visibility,
  constant, abstract, static), with buttons to add (an operation or a constructor), move up, move down and remove;
  the properties of an enumeration list its literals the same way. Tab goes to the next name or type, a rejected name
  or type is explained under its table, and every change can be undone.
- **Hide or delete**: "Hide from this diagram" removes an element from the current diagram only; "Delete" removes it
  from the project, after a confirmation when other diagrams show it (#119).
- **Constant attributes**: the constant attributes are saved and opened again (#122).
- **Links in two clicks**: a relation is drawn by a drag, or by a click on each of its two classifiers; a click on a
  single classifier no longer links it to itself (#123).
- **Automatic width**: a classifier grows when a name or a member no longer fits (#115).
- **Default colour**: the colour of an element can be reset to its default (#117).
- **Title block**: the exports and the printed diagrams have a title block at the bottom right, as on a technical
  drawing: project, view, type of diagram, version, authors and description. It replaces the name of the diagram at
  the top left and the box of the description; the authors, the version of each diagram and the choice to show the
  title block are edited in the properties of the project.
- **About**: the window about Slyum shows the logos of Slyum and of the HEIG-VD again, as in Slyum 5.
- **Icons of the menus on macOS**: the icons of the menus are shown from the first opening of the menus.
- **JPEG export**: as in Slyum 5, the diagram can be exported as a JPEG image, from its own item of the Export menu.
- **Exports without background**: as in Slyum 5, the exports no longer fill the page with the grey background of the
  diagram; the PNG images are transparent.
- **Printing**: as in Slyum 5, File › Print… prints the current diagram on one page, reduced to fit it, on white
  paper and under the name of the diagram, and File › Page setup… chooses the paper and its orientation. On macOS,
  "Open in Preview" of the print dialog is not supported by Java: "Save as PDF…" makes the PDF.
- **Recent colours**: the last three colours chosen are offered again by the Edit menu, the context menu and the
  tool bar, as in Slyum 5.
- **Icons**: the menus and the tool bar show the icons of Slyum 5; the tool bar also undoes, redoes, deletes and
  colours.
- **Pinch to zoom**: a pinch of a touchpad zooms the diagram.
- **Shortcuts**: the shortcuts are those of each system (Ctrl+Y also redoes on Windows, ⌫ and ⌦ delete on macOS);
  some shortcuts of Slyum 5 change, and the exports no longer have one. The letters of the tools follow their names:
  V select, G generalization, R aggregation, T inner class, N note.
- **Bends**: as in Slyum 5, a drag on a selected link adds a bend, a bend is moved by its handle, and the context
  menu of a link adds or removes one; a bend nearly aligned is straightened, a useless one removed. Moving a classifier
  keeps the bends of its links.
- **Automatic route**: as the "Autopath" of Slyum 5, a new generalization is drawn with right angles, and its context
  menu routes it again.
- **Grid**: the dots of the grid are drawn again; the View menu hides them, the Diagram menu changes the spacing of the
  grid of a diagram (10 to 50 px, or none).
- **Links of old projects**: the links of the projects of Slyum 5, generalizations and lines of notes included, touch
  their classifiers again.
- **Context menu**: a click on the diagram closes it.
- **Association classes**: the end of the dashed line of an association class slides along its association again,
  as in Slyum 5, instead of staying in its middle.
- **Dashed lines**: a click selects the dashed line of an association class or the line of a note, as in Slyum 5:
  its bends are added, moved and removed like those of a relation, and its colour is chosen alone; the line of a note
  is deleted from its context menu, the note staying.
- **Editing a note**: the text of a note is edited in a large field, whatever the size of the note.
- **Text of a note**: as in Slyum 5, the text of a note is wrapped at its width, and the note grows in height to show
  all of it; resizing a note wraps its text again.
- **Renaming a diagram**: Enter renames the diagram in the dialog, instead of closing it; a diagram is also renamed
  from the tree of the project (F2 or its context menu) and from the context menu of its tab.
- **Panel sizes**: the widths of the project tree and of the properties panel are kept when the window is resized and
  given back, in pixels, when Slyum opens again; whether each panel is shown is kept too.
- **Diagram only**: the View menu shows the diagram alone, hiding the project tree and the properties panel, and shows
  them again; the tree (⌃⌘S on macOS, Alt+1 elsewhere), the properties (⌥⌘I, Alt+2) and the diagram alone (⌥⌘0,
  Alt+0) have a shortcut.
- **Line jumps**: as in Slyum 5, a line jumps over the lines of the same style drawn before it with a small half
  circle where they cross, on the screen and in the exports; a generalization does not jump over another one.
- **Realization**: as in Slyum 5 and UML 1.4, a generalization of a class towards an interface is drawn dashed; a
  generalization between two interfaces stays solid, as UML 1.4 asks.
- **Dashes**: the dashes of Slyum 5 are back: long for the dependencies and the realizations, medium for the line of
  an association class, short for the lines of the notes.
- **N-ary associations**: as in Slyum 5, the tool "N-ary association" (M) joins the classes clicked, at least three,
  when Enter is pressed; a second click on a class leaves it out, Escape cancels, and the status bar explains it.
- **Add to the diagram**: as in Slyum 5, a classifier or a relation of the project tree is added to the current
  diagram from its context menu, or dragged into a diagram; a classifier comes with its relations to the classifiers
  shown, and keeps its size and colour of another diagram; an element hidden from a diagram can so come back.
- **Search** (#113): as in Slyum 5, a field of the tool bar (Ctrl+F, ⌘F on macOS) searches the texts of the current
  diagram as you type, without case nor accent: names, stereotypes, attributes, operations, literals, roles,
  multiplicities, labels and notes; the element found is selected and the diagram centred on it; Enter or F3 (⌘G)
  shows the next result, Shift+Enter or Shift+F3 (⇧⌘G) the previous one; the status bar tells "Result 2 of 5".
- **Duplicate**: as in Slyum 5, the selected classifiers are duplicated by Edit › Duplicate (Ctrl+D, ⌘D on macOS;
  Ctrl+B in Slyum 5), the tool bar or the context menu: each copy has the name, the members, the size, the colour
  and the display of its original, one grid step lower and to the right, and is selected; its relations are not
  copied, and an association class is copied as a class. The button Duplicate of the tables of the properties inserts
  a copy of the selected attribute, operation or literal after it.
- **Properties on the right**: the properties panel is on the right of the diagram, under the full height of the
  window, instead of under the diagram.
- **Multi-line notes**: the text of a note is edited and shown on several lines (#108).
- **Stable files**: the elements of a project are always saved in the same order, convenient under version control
  (#96).
- **Types of diagram**: each diagram of a project has a notation and a type, shown as a tag next to its name in the
  tree of the project, e.g. "[UML 1.4 · classes]"; the class diagram of UML 1.4 is the only type yet.
- **Alignment**: as in Slyum 5, Diagram › Arrange and the context menu align the selected classes and notes on the
  top, the bottom, the left or the right, and spread them evenly.
- **Order of drawing**: as in Slyum 5, the selected classes are brought to the front, brought forward, sent backward
  or sent to the back; the order is saved with the diagram.
- **Reverse the direction**: as "Change orientation" in Slyum 5, a relation between two classes is turned around from
  the Diagram menu or its context menu; its roles, multiplicities, diamond and navigability stay at their end.
- **Overrides and implementations**: as in Slyum 5, the operations inherited by the child of a generalization or a
  realization are chosen in a list and added to it, implemented in a concrete class.
- **Note attached**: as in Slyum 5, "New note" in the context menu of an element creates a note already linked to it.
- **Members from the diagram**: as in Slyum 5, the context menu of an attribute or an operation makes it static or
  abstract and moves it up or down; the context menu of a class makes it abstract.
- **Zoom to the selection**: View › Zoom to the selection fits the selected elements in the window.
- **Show in the file manager**: File › Show in Finder (Explorer, file manager) opens the folder of the project.
- **File changed elsewhere**: as in Slyum 5, when another program changes the file of the open project, Slyum offers
  to open it again.
- **Help**: Help › Slyum help opens the user manual on GitHub, in the language of the interface; Help › What's new
  opens the notes of the version installed. The manual is in the folder `guides`.
- **Settings**: as in Slyum 5, the settings choose the colour of the new classes, the background of the diagrams, the
  colour and the opacity of the grid, the size of the text, the size of the jumps of the lines (or none), the number of
  recent colours, the automatic route of the new generalizations, the messages when a relation cannot be created, and
  how the members of a new project are shown. The settings are in three tabs.
- **Colour of a new class**: a new class is cream again, as in Slyum 5, instead of white; "Default colour" gives it
  back the colour chosen in the settings.
- **Gradient removed**: the option filling the classes with a gradient is removed; they are filled with their colour.
- **Rules of UML 1.4**: a classifier can no longer inherit from itself, directly or through other generalizations;
  the operations of an interface stay abstract; an association class may be an end of an association that has its
  own association class, but never an end of its own association; a relation only links elements of its project.

## [5.1.2] - 2023-04-12

### Fixes

- Various fixes in the build process.

## [5.1.1] - 2022-12-17

### Fixes

- macOS Ventura: Slyum runs normally.
- PDF exportation: abstract classes' names are now displayed correctly, in italic (#114 and #102).
- Better handling of right clicks on macOS (#45).
- Introduced whitespace in the class name will be replaced by an underscore (#118).

### Changes

- New key bindings, related to exportation: export as image Alt+Shift+I, as PDF Alt+Shift+P, as EPS Alt+Shift+E, as
  SVG Alt+Shift+S.
- The updater does not update Slyum directly anymore. It notifies the user and redirects the user to the GitHub latest
  release page (#78).

## [5.1.0] - 2021-12-03

- Runs on Java 17 and is compatible with Apple Silicon.

## [5.0.0]

- You can now create multiple views from the same structure (drag and drop entities from the tree to add them in the
  view).
- You can interact with elements in the tree view by opening the contextual menu (right-click on an element).
- New shortcuts for creating diagram components.
- Possibility to hide / show types in diagram.
- You can now directly edit an entity's name after its creation.
- The last used colors (up to 7, can be changed in settings) are now saved.
- Add diagram only mode (hide the left and the bottom panel).
- New exportation formats: EPS, SVG and PDF are now available.
- Diagram's properties: diagrams have now their own properties.
- Components in tree are now alphabetically sorted.
- Add diagrams information to appear on the exported schema.
- Display intersection lines (can be customized and turned off in settings).
- You can now open multiple windows of Slyum from the File › New Window menu.
- Various bugfixes and accessibility improvement.
