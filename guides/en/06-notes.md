# 6. Notes

[Contents](README.md) · Previous: [Relations](05-relations.md) · Next: [Layout](07-layout.md)

**Notation**: a note is a rectangle with a **folded corner** (top right), holding a free text: a comment, a
constraint, an explanation. It is attached to the elements it comments by **dashed lines**.

## Create a note

- Tool **Note** (N), then click in the diagram: the note appears and its text is ready to be typed.
- Or right-click an element (a classifier or a relation) and choose **New note**: the note is created next to it,
  already linked to it.

## Edit its text

Double-click the note, or select it and press F2 or Enter. The text is edited in a large field, whatever the size of
the note. Enter starts a new line; **⌘Enter** on macOS (**Ctrl+Enter** elsewhere), or a click outside, applies the
text; Escape cancels.

The text is wrapped at the width of the note, which grows in height to show all of it. Drag its bottom right corner
to resize it: the text is wrapped again.

## Link a note to an element

Tool **Link a note** (L), then drag from the note to a classifier or a relation (or click the note, then the
element). A note can be linked to several elements.

The line of a note is selected by a click: its bends are added, moved and removed as those of a relation (see
[Layout](07-layout.md#bends)), and its colour is chosen alone. Its context menu deletes it; the note stays.

## Colour, hide, delete

The context menu of a note offers **Colour…**, **Recent colours**, **Default colour**, **Hide from this diagram**
and **Delete**. Notes are aligned with **Diagram › Arrange** (see [Layout](07-layout.md#align)); they are always drawn
above the classifiers.
