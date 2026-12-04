# 7. Layout

[Contents](README.md) · Previous: [Notes](06-notes.md) · Next: [Diagrams and projects](08-diagrams-and-projects.md)

The layout (positions, sizes, colours, routes of the lines) belongs to each diagram: the same class can be placed
differently in two diagrams.

## Select

With the tool **Select** (V):

- **click** an element to select it; **Shift+click** or **⌘+click** (Ctrl+click elsewhere) adds it to the selection
  or removes it;
- **drag** on an empty area to select every element inside the rectangle;
- Edit › **Select all** (⌘A / Ctrl+A) and Edit › **Select none** (⇧⌘A / Ctrl+Shift+A);
- Escape empties the selection.

The status bar tells how many elements are selected.

## Move and resize

- **Drag** the selection to move it; the elements snap to the grid.
- The **arrow keys** move the selection by one step of the grid; **Shift+arrow** by a large step.
- **Drag the bottom right corner** of a classifier or a note to resize it.

Moving a classifier keeps the bends of its links.

## Align

**Diagram › Arrange** (or **Arrange** in the context menu of a classifier) aligns the selected classifiers and notes,
two at least, as in Slyum 5:

- **Align top**: on the top edge of the highest one;
- **Align bottom**: on the bottom edge of the lowest one;
- **Align left**: on the left edge of the leftmost one;
- **Align right**: on the right edge of the rightmost one.

The elements are also spread evenly along the other axis.

## Order

When classifiers overlap, **Arrange** also changes which one is drawn above the others:

- **Bring to front**: above every classifier;
- **Bring forward**: one level up;
- **Send backward**: one level down;
- **Send to back**: under every classifier.

The order applies to the classifiers only: the notes are always drawn above them.

## Grid

The elements snap to a grid of dots.

- View › **Grid** shows or hides the dots, in every diagram.
- Diagram › **Grid spacing** chooses the spacing of the grid of the open diagram, from 10 to 50 px, or **No grid**.

The colour and the opacity of the dots, and the background of the diagram, are chosen in the
[settings](11-settings.md).

## Zoom

| Command | macOS | Windows, Linux |
|---------|-------|----------------|
| View › Zoom in | ⌘+ | Ctrl++ |
| View › Zoom out | ⌘− | Ctrl+− |
| View › Actual size (100 %) | ⌘0 | Ctrl+0 |
| View › Fit the diagram | ⇧⌘0 | Ctrl+Shift+0 |
| View › Zoom to the selection | | |
| Zoom with the wheel | ⌘ + wheel | Ctrl + wheel |
| Zoom with a touchpad | pinch | pinch |

**Fit the diagram** shows the whole drawing, at most at 100 %; **Zoom to the selection** shows the selected elements. The
status bar shows the zoom.

## Bends

The lines of the relations, the dashed line of an association class and the lines of the notes can be bent:

- select the line, then **drag** a point of it: a bend is added there;
- **drag the handle** of a bend to move it;
- right-click the line: **Add a bend**, **Remove the bend** (the bend nearest to the click).

A bend nearly aligned with its neighbours is straightened, and a useless bend is removed.

The end of the dashed line of an association class slides along its association: drag it to move it.

## Automatic route

A new generalization is drawn with right angles (this can be turned off in the [settings](11-settings.md)). Its
context menu **Automatic route** routes it again, e.g. after its classes have been moved.
