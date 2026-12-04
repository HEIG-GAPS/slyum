# 3. Classifiers

[Contents](README.md) · Previous: [The window](02-window.md) · Next: [Members](04-members.md)

A *classifier* is a class, an interface, an enumeration or an association class. Slyum draws them as UML 1.4 asks
(OMG UML 1.4, “Static Structure Diagrams”).

## Class

**Notation**: a rectangle with three compartments: the name, the attributes, the operations.
An **abstract** class has its name in *italics*.

**Create**: tool **Class** (C), then click in the diagram. The class appears with the name “Class”, ready to be
typed: type the name, then Enter (Escape keeps the old name). A name holds no space: a space typed becomes `_`.

**Make it abstract**: tick **Abstract** in the properties panel, or tick **Abstract** in the context menu of the
class.

## Interface

**Notation**: a class with the stereotype «interface» above its name. Its operations are always abstract.

**Create**: tool **Interface** (I), then click in the diagram.

## Enumeration

**Notation**: a class with the stereotype «enumeration» above its name, and a compartment listing its *literals*
(its values), e.g. `MONDAY`, `TUESDAY`.

**Create**: tool **Enumeration** (E), then click in the diagram. Add the literals from its context menu
(**Add a literal**) or from the table **Literals** of the properties panel.

## Association class

**Notation**: a class attached by a **dashed line** to an association: the association has the properties of a
class (attributes, operations). Example: `Enrolment` between `Student` and `Course`, holding the `grade`.

**Create**: tool **Association class** (X), then drag from a class to the other (or click each). Slyum draws the
association and the class under its middle, joined by the dashed line. The end of the dashed line slides along the
association: drag it to place it.

An association class can be an end of another association, even one that has its own association class, but never
an end of its own association, not even indirectly (through the association of an association class attached to
it).

## Edit a classifier

- **Rename**: double-click its name, or select it and press F2 or Enter; or edit **Name** in the properties panel.
- **Resize**: drag its bottom right corner. A classifier widens by itself when a name or a member no longer fits;
  **Adjust the width** (context menu, or Diagram menu for the selection) gives it the width of its texts.
- **Colour**: **Colour…** (Edit menu, context menu or tool bar) chooses its colour; **Recent colours** offers the
  last colours chosen again; **Default colour** gives it back the colour of the settings.
- **Duplicate**: Edit › **Duplicate** (⌘D on macOS, Ctrl+D elsewhere), the tool bar or the context menu. Each copy
  has the name, the members, the size, the colour and the display of its original, one grid step lower and to the
  right, and is selected. Its relations are not copied; an association class is copied as a class.
- **Hide or delete**: see [Diagrams and projects](08-diagrams-and-projects.md).

## Context menu of a classifier

Right-click a classifier (Ctrl+click with one button on macOS):

- **Add an attribute**, **Add an operation** (class, interface) or **Add a literal** (enumeration);
- **Abstract** (class, ticked when it is abstract);
- **Adjust the width**, **Duplicate**;
- **Arrange**: align and order (see [Layout](07-layout.md));
- **New note**: creates a note already linked to the classifier (see [Notes](06-notes.md));
- **Colour…**, **Recent colours**, **Default colour**;
- **Hide from this diagram**, **Delete**.

## What is shown

The properties of the project (nothing selected) choose how all the classifiers are drawn:

| Property | Choices |
|----------|---------|
| Compartments shown | Attributes and operations, Attributes only, Operations only, Name only |
| Parameters shown | Names and types, Types only, Names only, None |
| Show the literals of the enumerations | yes / no |
| Show the types | yes / no |

These choices change only the drawing, never the model. A new project starts with the display chosen in the
[settings](11-settings.md#new-projects).
