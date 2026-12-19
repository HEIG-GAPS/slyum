# DESIGN.md

Design guide of the desktop application Slyum (Java / JavaFX).
This document is the reference for every visual or interaction decision. When in doubt, the rule is: **behave like a
native application of the system the user runs, on macOS, Windows and Linux alike.**

The references are the guides of the systems themselves:

- macOS: Apple, *Human Interface Guidelines* (sections macOS, Menus, Keyboards, Dark Mode, Accessibility);
- Windows: Microsoft, *Windows app design* and *Fluent Design* guidelines (commanding, keyboard, dialogs, writing
  style);
- Linux: GNOME *Human Interface Guidelines* and KDE *Human Interface Guidelines*, with the freedesktop.org
  specifications (desktop entries, icon theme, XDG base directories).

When this guide and the guide of a system disagree for that system, the guide of the system wins; the difference is
recorded in §14.

---

## 1. Principles

1. **Native first.** Title bar, menu bar, shortcuts, order of the dialog buttons, file choosers, fonts, light/dark
   appearance, accent colour and scale factor come from the operating system. We never redraw them.
2. **The diagram is the document.** The diagram takes the space; the panels around it are discreet and can be hidden.
   The diagram keeps the colours of the project whatever the theme of the interface, so that what is seen is what is
   exported and printed.
3. **Calm.** The interface itself is neutral: colour is reserved for the selection, the focus and what requires an
   action. The colours of the diagram elements belong to the user.
4. **Quick to learn.** Slyum is used to learn UML: every command is visible in a menu, the tools show their name and
   their shortcut, nothing is hidden behind a gesture only.
5. **Everything from the keyboard.** Every action reachable with the mouse is reachable with the keyboard too, and the
   focus is always visible.
6. **Accessible.** WCAG 2.1 level AA at least: contrast, keyboard, screen readers (VoiceOver, Narrator, Orca), system
   zoom up to 200 %.

---

## 2. Integration with the operating system

### 2.1 Window and menus

| Topic | macOS | Windows | Linux | JavaFX implementation |
|---|---|---|---|---|
| Window decoration | Native, traffic lights at the left | Native, caption buttons at the right | Native, from the window manager | `StageStyle.DECORATED` (default), never a custom title bar |
| Menu bar | Global, at the top of the screen | In the window, under the title bar | In the window | `menuBar.setUseSystemMenuBar(true)` |
| Application menu | Automatic (Slyum › Hide, Quit); About and Settings cannot be added by JavaFX, see §14 | — | — | — |
| Title of the window | Name of the project; modified state shown by "— Edited" | `*Name – Slyum 6` when modified | `*Name – Slyum 6` when modified | Computed by the main window from the state of the project |
| Settings | "Settings…" (⌘,) | "Options…" in the Tools menu | "Preferences" (GNOME) / "Configure Slyum…" (KDE): "Preferences…" in the Edit menu | Menu built according to `Platform`-specific rules, see §14 |
| Quit | Slyum › Quit Slyum (⌘Q) | File › Exit (no shortcut but Alt+F4) | File › Quit (Ctrl+Q) | Item built per system |
| About | Slyum › About Slyum | Help › About Slyum | Help › About Slyum | See §14 |
| Full screen | ⌃⌘F, green button | F11 | F11 | `stage.setFullScreen`, hint text from the bundle |
| Recent projects | File › Open Recent, with "Clear Menu" | File › Recent projects | File › Recent projects | Kept by `persistence`, at most 10 |
| Several projects | One window per project (File › New Window) | One window per project | One window per project | Each window owns its project, its history and its views |

Minimum size of the main window: **960 × 600**. Default size at the first start: **1280 × 800**, centred. Size,
position, maximized state and positions of the dividers are restored at start-up; a position outside every screen is
ignored (screen removed).

### 2.2 Keyboard

| Topic | Rule | JavaFX implementation |
|---|---|---|
| Modifier | ⌘ on macOS, Ctrl elsewhere | Always `KeyCombination.valueOf("Shortcut+N")`, never a hard-coded `Ctrl+` |
| Mnemonics | Underlined letters on Windows and Linux (`_File`), none on macOS | `mnemonicParsing` enabled on menus and buttons; the bundles hold the `_` |
| Redo | ⇧⌘Z on macOS, Ctrl+Y and Ctrl+Shift+Z on Windows, Ctrl+Shift+Z on Linux | Second accelerator on Windows through a key handler of the scene |
| Delete | ⌫ and ⌦ on macOS, Del elsewhere | Both keys handled by the diagram and the tree |
| Context menu | Right click or ⌃-click on macOS; Shift+F10 and the Menu key on Windows and Linux | `ContextMenuEvent` (covers every gesture of the system) |
| Shortcuts shown | Symbols on macOS (⌘⇧S), text elsewhere (Ctrl+Shift+S) | Rendered by JavaFX from the `KeyCombination` |

### 2.3 Dialogs and files

| Topic | Rule | JavaFX implementation |
|---|---|---|
| Order of the buttons | The order of each system: affirmative action at the right on macOS and GNOME, OK then Cancel at the right on Windows and KDE | `Dialog` / `Alert` with `ButtonBar.ButtonData`, never ordered by hand (`ButtonBar` applies the order of the system) |
| Unsaved changes | macOS: "Do you want to save the changes made to “Name”?" — Don't Save · Cancel · Save; Windows: "Do you want to save changes to Name?" — Save · Don't save · Cancel; Linux: "Save changes to “Name” before closing?" — Close without saving · Cancel · Save | Texts in the bundles, `ButtonData.YES`, `NO`, `CANCEL_CLOSE` |
| File choosers | The native choosers of the system, with the filter `.sly` and the last folder used | `FileChooser`, through `Dialogs` (replaced in the tests) |
| Extension of a project | `.slyum`, added when the user omits it | Saving through `persistence`, atomically |
| Old project (`.sly` of Slyum 5.x) | Before the conversion, a message says it **clearly**: the converted project cannot be opened by Slyum 5.x any more, and a copy of the original is kept (its place is named); the corrections made (names, types) are listed after the import | `Alert` of type warning with `ButtonBar`: "Convert" (default) · "Cancel"; a check box "Do not ask again" is **not** offered |
| Opening from the system | Double-click on a `.slyum` or `.sly` file opens it, in the running instance on macOS | File associations of `jpackage`; open events on macOS not received, see §14 |
| Drag and drop | A `.sly` file dropped on a window opens it | `DragEvent` on the scene |
| Web pages | Opened by the browser of the system, on an explicit action | `HostServices.showDocument` |

### 2.4 Appearance

| Topic | Rule | JavaFX implementation |
|---|---|---|
| Light / dark | Follow the system, with a manual choice (system, light, dark) in the settings | `Platform.getPreferences().colorSchemeProperty()` (JavaFX 22+) |
| Accent | The accent colour of the system for the selection, the focus and the default button | `Platform.getPreferences().getAccentColor()`, injected in the style sheet of the interface |
| High contrast | Windows high contrast themes respected: no colour of our own then | `Platform.getPreferences().isHighContrast()`, Modena's high contrast style sheets |
| Font of the interface | The system font: SF Pro on macOS, Segoe UI Variable on Windows 11, the interface font of the desktop on Linux | `-fx-font-family: "System"` |
| Text size | The scale factor and the text size of the system are respected | Sizes in `em` in the CSS, never fixed pixels on `.root` |
| HiDPI | Sharp at 100 %, 125 %, 150 %, 200 % | Bitmap icons with `@2x` variants, the diagram drawn on a `Canvas` at the scale of the output |
| Reduced motion | The setting of the system ("Reduce motion", "Show animations") is followed | `Platform.getPreferences().isReducedMotion()` |

### 2.5 Installation and data

| Topic | macOS | Windows | Linux |
|---|---|---|---|
| Installer | `.dmg` with the application to drag into Applications | `.msi`, Start menu shortcut, per-user installation possible | `.deb` and `.rpm`, desktop entry (categories `Development;Education;`), icon in the `hicolor` theme |
| Settings and recent projects | `~/Library/Application Support/Slyum` | `%APPDATA%\Slyum` | `$XDG_CONFIG_HOME/slyum` (default `~/.config/slyum`) |
| Downloaded updates | `~/Library/Caches/Slyum` | `%LOCALAPPDATA%\Slyum\updates` | `$XDG_CACHE_HOME/slyum` (default `~/.cache/slyum`) |
| Projects | Wherever the user chooses; first proposal: the Documents folder | Same | Same (`XDG_DOCUMENTS_DIR`) |
| Update | The installer of the new version is downloaded, checked, then opened | Same | Same: the package is opened by the package manager of the desktop |

---

## 3. Colours

- The **interface** uses Modena (the default theme of JavaFX), adjusted only by a small set of looked-up colours
  defined on `.root` in two style sheets, one per appearance (`light.css`, `dark.css`). No hexadecimal colour in the
  Java code nor in the other style sheets; the accent of the system replaces the accent of the style sheet.
- The **diagram** keeps its own colours, saved in the project: background of the diagram, default colour of the
  elements, colour of each element. They are the same in light and dark appearance, on the screen and in the exports.
  The frame around the diagram (scroll area, rulers if any) follows the appearance.
- The colours proposed for the elements (colour chooser of the diagram) keep a contrast of 4.5:1 with the text of the
  element; the text of an element switches to a light colour on a dark background colour chosen by the user.
- Red is used only for what requires an action (error, invalid name, destructive action). Never as a decoration.
- Minimum contrast: 4.5:1 for the text, 3:1 for the borders of the controls and the focus ring.
- Colour never carries an information alone: an invalid name has a red border **and** a message; an element of the
  tree that the current diagram does not show has the secondary text colour **and** a faded icon, a tooltip and an
  accessible text that say so; one that no diagram shows is red, as it has to be shown in a diagram or deleted (asked
  by the maintainer, 2026-12-16), with the same faded icon and its own tooltip and accessible text.

---

## 4. Typography

- Interface: the **system font** only (§2.4), a single family.
- Diagram: a font chosen in the settings, with a default that exists on every system and is bundled with the
  application under a free licence, so that a diagram looks the same on every system and in the exports.
- Sizes of the interface, relative to the body (1em, 13 px at 100 % on Windows and Linux, the system size on macOS):

  | Role | Size | Weight |
  |---|---|---|
  | Title of a panel | 1.15em | Semi-bold |
  | Body, fields, buttons, tree | 1em | Normal |
  | Header of a group of properties | 0.92em | Semi-bold, secondary text colour |
  | Caption, status bar | 0.85em | Normal, secondary text colour |

- Two weights only: normal and semi-bold.
- UML notation in the diagram: the name of an abstract class or method in *italics*, a static feature
  <u>underlined</u>, the stereotypes between guillemets « » (§2 of [`AGENTS.md`](AGENTS.md)).

---

## 5. Spacing and dimensions

Base grid of **4 px**. Allowed values: 4, 8, 12, 16, 20, 24, 32.

| Element | Value |
|---|---|
| Height of a button / field of a toolbar | 28 px |
| Height of a row of the tree and of the tables | 24 px |
| Toolbar | 40 px |
| Status bar | 24 px |
| Inner margin of the panels | 12 px |
| Width of the project tree | 240 px (resizable, 180–400, collapsible) |
| Width of the properties panel, on the right of the diagram | 28 % of the window (resizable, collapsible) |
| Minimum clickable area | 24 × 24 px, even when the icon is 16 px |

No decorative shadow nor gradient in the interface. The shadow of the diagram elements, if enabled in the settings,
is a property of the diagram, drawn by the `Painter`.

---

## 6. Structure of the window

```
┌──────────────────────────────────────────────────────────────────────┐
│ Native title bar                                                     │
├──────────────────────────────────────────────────────────────────────┤
│ Menus (Windows / Linux only; global menu bar on macOS)               │
├──────────────────────────────────────────────────────────────────────┤
│ [◧] │ [Undo Redo] │ [Tools of the diagram ▸ class, …]  [Search] │ [◨] │
├───────────────┬────────────────────────────────────┬─────────────────┤
│ Project       │ [View 1] [View 2] [+]              │ Properties of   │
│  ▾ Diagram    │                                    │ the selection   │
│    ▸ Class A  │          Diagram (canvas)          │                 │
│    ▸ Class B  │                                    │                 │
│  ▾ Views      │                                    │                 │
│               │                                    │                 │
├───────────────┴────────────────────────────────────┴─────────────────┤
│ Saved · 2 elements selected                               Zoom 100 % │
└──────────────────────────────────────────────────────────────────────┘
```

- Panels through `SplitPane`, their widths in pixels remembered and kept when the window is resized (only the diagram
  grows). The tree and the properties panel can be hidden, alone or together ("Diagram only"), from the View menu,
  their shortcuts (§10) or their toggle button at their end of the tool bar (the tree at the left, the properties at
  the right, selected while the panel is shown), the diagram never; their visibility is remembered.
- The views of a project (several presentations of the same model) are tabs above the diagram.
- The tools of the diagram (cursor, class, interface, enumeration, association class, the relations, note, link of a
  note, grips) form a group of toggle buttons with an icon, a tooltip that gives their name and their shortcut, and an
  accessible text. The active tool is shown by the selected state of its button **and** by the cursor.
- The status bar shows the save state, the selection and the zoom (clickable: menu of the zoom levels).
- Empty project: a sentence in the diagram says what to do ("Choose a tool, then click in the diagram to add a
  class.").

---

## 7. Components

### Diagram

- Selection: a frame in the accent colour of the system, grips of 8 × 8 px (larger at a scale above 100 %), the
  selected element also listed as selected in the tree.
- Hover: a light outline, no animation.
- Multiple selection: Shift+click or Shortcut+click, rubber band with the mouse.
- Edition of a name or a feature: double-click, Enter or F2 (macOS: Enter) opens an inline field over the text;
  Enter validates, Escape cancels, Tab goes to the next feature. An invalid name keeps the field open with a red border
  **and** a tooltip explaining the rule.
- Keyboard: Tab / Shift+Tab move the selection from element to element, the arrows move the selection by 1 grid step
  (Shift: 10), Delete removes it after the same confirmation as the menu, the context menu key opens its menu.
- Zoom: Shortcut+plus / Shortcut+minus, Shortcut+0 for 100 %, pinch on a touchpad (`ZoomEvent`), Shortcut+wheel.
  Scroll: wheel, two fingers on a touchpad (`ScrollEvent`), Space+drag to pan.

### Buttons and fields

- Modena's controls, styled only by the looked-up colours of §3. A single default button per dialog.
- The label of a button says exactly what happens: "Delete the view", not "OK".
- Error of a field: red border and a message under the field or in a tooltip, never only a colour.

### Properties panel

- Laid out as a form: labels aligned, controls of the same height, groups with a header. Every field has a label
  (`Label.setLabelFor`).
- A change is applied when the field is validated (Enter or loss of focus) and recorded in the history (undo).

### Dialogs

- Always a JavaFX `Dialog` / `Alert` with a `ButtonBar`, for the native order of the buttons.
- Modal only if a decision is required. Otherwise, prefer an action that can be undone (the history covers every
  change of the diagram).
- Title = the question or the action ("Delete the view “Overview”?"), text = the consequence ("The elements stay in
  the project and in the other views.").
- Destructive action: named, never the default button.
- Width bounded, whatever the length of the text, which wraps (480 px for the notes of a version); centred on the
  window of the application.

### Status feedback

- Information that needs no decision: a notice in the status bar, for 6 s.
- Errors: say what happened and how to correct it ("Cannot save “Shop.sly”: the disk is full. Free some space then
  try again."). No apologies, no vague message, no stack trace.

---

## 8. Icons

- The icons of the tools stay those of Slyum (UML notation of the element they create). They are provided at 16 px
  and 32 px (`@2x`), and checked on a light and on a dark background (a light outline is added when needed).
- Commands without a UML meaning (open, save, undo…) use a single line-icon family.
- Icons are never alone without a label or a tooltip, and every icon button has an accessible text
  (`setAccessibleText`).
- Application icon: `.icns` (macOS), `.ico` (Windows), PNG 16 to 512 px (Linux), in `src/packaging/icons/`.

---

## 9. Motion

Animations answer an action of the user, they do not decorate: no transition on hover, on selection or when a panel
opens, a smooth scroll only when the diagram is centred on an element found by the search (200 ms,
`Interpolator.SPLINE(0.2, 0, 0, 1)`). The reduced motion setting of the system (§2.4) or of the application replaces
it by an immediate change.

---

## 10. Keyboard and accessibility

Shortcuts (written here for Windows/Linux, Ctrl becomes ⌘ on macOS):

| Action | Shortcut |
|---|---|
| New project / Open / Save / Save as | Ctrl+N / Ctrl+O / Ctrl+S / Ctrl+Shift+S |
| New window | Ctrl+Shift+N |
| Close the window | Ctrl+W |
| Print | Ctrl+P |
| Undo / Redo | Ctrl+Z / Ctrl+Shift+Z (and Ctrl+Y on Windows) |
| Copy the selection as an image | Ctrl+Shift+C |
| Copy / Paste (the text of a field when it has the focus) | Ctrl+C / Ctrl+V |
| Duplicate | Ctrl+D |
| Select all / none | Ctrl+A / Ctrl+Shift+A |
| Delete | Del (⌫ on macOS) |
| Rename | F2 (Enter on macOS) |
| Zoom in / out / 100 % / fit | Ctrl++ / Ctrl+- / Ctrl+0 / Ctrl+Shift+0 |
| Search / next / previous | Ctrl+F / F3 or Ctrl+G / Shift+F3 or Ctrl+Shift+G |
| Tools of the diagram | A single letter, when the diagram has the focus (V select, C class, I interface, E enumeration, X association class, G generalization, T inner class, A association, R aggregation, P composition, M n-ary association, D dependency, N note, L note link) |
| Move from a panel to another | F6 / Shift+F6 |
| Show or hide the project tree / the properties / both (diagram only) | Alt+1 / Alt+2 / Alt+0 (⌃⌘S / ⌥⌘I / ⌥⌘0 on macOS, the sidebar and inspector shortcuts of the system) |
| Full screen | F11 (⌃⌘F on macOS) |
| Settings | Ctrl+, on macOS; none elsewhere |

Accessibility:

- Logical tab order: toolbar → tree → diagram → properties.
- Focus always visible, in the diagram too (focus ring around the focused element, distinct from the selection).
- The diagram exposes its elements to the screen readers: the canvas has the role of a list of the elements of the
  view, each with its kind and name ("Class Customer, 3 attributes, 2 methods"), kept in sync with the selection.
- Test with VoiceOver (macOS), Narrator (Windows) and Orca (GNOME), and with a system zoom of 200 %.

---

## 11. Writing

- Vocabulary of the user and of UML: "Class", "Association", "Cardinality", not the names of the code. The
  multiplicity of an end of an association is called its "cardinality" in the interface (decided by the maintainer,
  2026-12-10).
- An action keeps the same name everywhere (menu, tooltip, history: "Undo Add class").
- Commands that need more input before acting end with an ellipsis "…" (all three systems).
- Capitalization: sentence case in French, German, Italian; in English, see §14.
- The UML keywords and the stereotypes are not translated.
- Numbers, dates and sizes formatted according to the `Locale` of the application.

---

## 12. JavaFX implementation

```
src/main/resources/ch/heig/sipa/slyum/app/
  light.css      # looked-up colours of the light appearance
  dark.css       # looked-up colours of the dark appearance
  base.css       # connection to Modena, typography, spacing
  diagram.css    # frame of the diagram, tool bar of the tools, tree, properties
```

```java
// Global menu on macOS
menuBar.setUseSystemMenuBar(true);

// Cross-platform shortcuts
saveItem.setAccelerator(KeyCombination.valueOf("Shortcut+S"));

// Native order of the dialog buttons
final Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
alert.getButtonTypes().setAll(
    new ButtonType(bundle.getString("view.delete.action"), ButtonBar.ButtonData.OK_DONE),
    ButtonType.CANCEL);

// Appearance of the system
Platform.getPreferences().colorSchemeProperty().addListener((obs, old, scheme) -> theme.apply());

// Minimum size of the main window
stage.setMinWidth(960);
stage.setMinHeight(600);
```

---

## 13. Review checklist

Before merging a screen:

- [ ] No hard-coded colour of the interface outside `light.css` and `dark.css`.
- [ ] Tested in light, in dark, with the accent of the system, and with the high contrast of Windows.
- [ ] Tested on macOS, Windows and Linux, at 100 % and 150 % (200 % for the diagram).
- [ ] Menus at the place of each system (§2.1), shortcuts with `Shortcut`, dialogs with `ButtonBar`.
- [ ] Everything reachable from the keyboard, focus visible everywhere, accessible texts on every icon.
- [ ] Empty, loading and error states written and shown.
- [ ] Texts from the bundles in the four languages, with their mnemonics.

---

## 14. Application to this project

| Topic | In this project |
|---|---|
| Application menu of macOS | JavaFX cannot add an item to the application menu of macOS. "About Slyum" is in the Help menu on every system; "Settings…" (⌘,) is in the File menu on macOS, "Options…" in the Tools menu on Windows, "Preferences…" in the Edit menu on Linux. The application menu of macOS quits (⌘Q). |
| Opening a file from the Finder | JavaFX does not receive the open events of macOS: a double-click on a `.slyum` or `.sly` file starts Slyum, or brings it to the front, without opening the file. The only API, `java.awt.Desktop.setOpenFileHandler` (module `java.desktop`, already in the runtime for PDFBox), was tested by the maintainer on 2026-12-07 with an application built by `jpackage` (JDK 25.0.5.1): registered after the start of JavaFX (25.0.5.1 and 27.0.1.1), it receives no event; registered before `Application.launch`, it receives them, but AWT then owns the application and the menu bar of the system loses the menus of Slyum; neither the option `apple.laf.useScreenMenuBar` (Swing menus only) nor the library NSMenuFX (its menus end up in the tool bar, unreadable) restores them. Decided (2026-12-07): **limitation accepted**, no AWT; the files are opened by the menus, drag and drop onto a window and the command line, and the test is made again with each update of the JDK or of JavaFX. |
| Capitalization in English | macOS and GNOME ask for title case on menus and buttons, Windows and KDE for sentence case; the bundles are per language, not per system: the English bundle uses **sentence case**. |
| Modified state on macOS | JavaFX has no access to the "document edited" dot of the close button: the title gets "— Edited". |
| Legacy shortcuts | Decided by the maintainer (2026-11-30): the shortcuts are those of each system (§2.2, §10), never those of Slyum 5 when they differ. Changed (legacy in parentheses): Duplicate Ctrl+D (Ctrl+B), Select none Ctrl+Shift+A (Ctrl+U), Zoom fit Ctrl+Shift+0 (Ctrl+Shift+Z, Redo on macOS and Linux), New window Ctrl+Shift+N (`ctrl shit W`, broken), tools V select (Q), G generalization (H), R aggregation (G), T inner class (N), N note (O); the exports have no shortcut (Alt+Shift+letter, no convention). |
| Fonts of the diagram | `segoeui.ttf` (proprietary, licence of Microsoft) is not redistributable and is removed; the default font of the diagram is Ubuntu (Ubuntu Font Licence), already bundled. |
| Icons | The menus and the tool bar use the colour bitmaps of Slyum 5 (`app/icons`), at 16 px only, for the tools **and** the commands, as asked by the maintainer (conformity with Slyum 5): no `@2x` variant (blurred on HiDPI screens) and no line-icon family for the commands (§8). **To do**: 32 px variants, and a decision of the maintainer on the icons of the commands. |
| Keyboard and the routes of the links | The bends and the labels of a link, and its ends moved to another classifier, are dragged with the mouse only. From the keyboard, a relation is deleted and created again. **To do**: a way to do it from the keyboard (§10). |
| Not applied yet | Accessibility of the elements of the diagram for the screen readers (§10); Space+drag. Tracked by the migration plan. |
