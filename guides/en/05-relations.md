# 5. Relations

[Contents](README.md) · Previous: [Members](04-members.md) · Next: [Notes](06-notes.md)

## Draw a relation

Choose the tool of the relation, then **drag** from the first classifier to the second, or **click** the first, then
the second. The order matters for the oriented relations: it is given in the table below. Slyum then comes back to
the tool **Select**; Escape cancels a relation started.

If the relation breaks a rule of UML (an interface inheriting from a class, for example), it is not created and
Slyum explains why in a message, or only in the status bar when **Explain why a relation cannot be created** is
turned off in the [settings](11-settings.md).

## Notation and tools

| Relation | UML 1.4 notation | Tool | Drag |
|----------|------------------|------|------|
| Association | solid line; name in the middle; role name and multiplicity at each end; an arrow shows the navigability | Association (A) | from one class to the other |
| Aggregation | association with a **hollow diamond** at the end of the aggregate (the whole) | Aggregation (R) | from the whole to the part |
| Composition | association with a **filled diamond** at the end of the aggregate (the whole); the part lives and dies with it | Composition (P) | from the whole to the part |
| N-ary association | a **diamond** joined by a line to each class (three or more) | N-ary association (M) | click each class, then Enter |
| Generalization | solid line with a **hollow triangle** towards the parent | Generalization (G) | from the child to the parent |
| Realization | **dashed** line with a hollow triangle towards the interface | Generalization (G) | from the class to the interface |
| Dependency | **dashed** line with an **open arrow** towards the supplier | Dependency (D) | from the client to the supplier |
| Inner class | line with a **circled cross** (⊕) at the end of the enclosing class | Inner class (T) | from the inner class to the enclosing class |

A realization is a generalization from a class to an interface: Slyum draws it dashed by itself. A generalization
between two interfaces stays solid, as UML 1.4 asks. An interface cannot inherit from a class, an enumeration takes no part in a generalization, and a
classifier cannot inherit from itself, directly or through other generalizations.

The dashes differ: long for the dependencies and the realizations, medium for the line of an association class,
short for the lines of the notes.

## Associations: roles, multiplicities, navigability

**Multiplicity**: how many objects take part at this end: `lower..upper`, `*` for no upper limit.

| Multiplicity | Meaning |
|--------------|---------|
| `1` | exactly one |
| `0..1` | none or one |
| `0..*` or `*` | any number |
| `1..*` | at least one |
| `2..5` | from two to five |

The lower bound cannot exceed the upper bound.

**Edit**: double-click the name of the association, a role or a multiplicity in the diagram to type it; or select
the association and edit, in the properties panel:

- **Name**;
- **Kind**: Association, Aggregation or Composition: an association becomes an aggregation or a composition without
  being drawn again;
- **Navigability**: Both directions, From end 1 to end 2, From end 2 to end 1;
- for each end (“End 1: *class*”): **Role** and **Multiplicity**.

## N-ary association

With the tool **N-ary association** (M), click each class to join, at least three: a second click on a class leaves
it out. Press **Enter** to create the association, Escape to cancel. The status bar explains each step.

## Dependency

A dependency has a **Label**, edited by a double-click or in the properties panel, e.g. a stereotype such as
`«use»`.

## Context menu of a relation

Right-click a relation:

- **Add a bend**, **Remove the bend**: see [Layout](07-layout.md#bends);
- **Automatic route** (generalization): draws it again with right angles;
- **Reverse the direction** (relation between two classifiers, not an n-ary association): see below;
- **Overrides and implementations…** (generalization, realization): see below;
- **New note**: creates a note already linked to the relation;
- **Colour…**, **Recent colours**, **Default colour**;
- **Hide from this diagram**, **Delete**.

## Reverse the direction

**Reverse the direction** (context menu of the relation, or Diagram menu) swaps the classifiers of its two ends, e.g.
to turn a generalization drawn the wrong way round. The role names, the multiplicities, the diamond of an aggregation
or a composition and the navigability stay at their end. A generalization whose reversal would make an interface
inherit from a class is refused.

## Overrides and implementations

On a generalization or a realization, **Overrides and implementations…** (context menu, or Diagram menu) opens a
window listing, with a check box each, the operations that the child inherits from its parent and from all the
ancestors of the parent; constructors and static operations are not listed. Each line reads `operation — Owner`; an
abstract operation adds *abstract: to implement*. The operations the child already has are ticked.

**Apply** adds to the child the operations ticked (concrete in a concrete class, abstract in an abstract class or an
interface) and removes from it the operations unticked. The change can be undone. When the parent and its ancestors
have no such operation, Slyum says *Nothing to redefine*.

## Line jumps

Where two lines of the same style cross, the line drawn later jumps over the other with a small half circle, on the
screen and in the exports. A generalization does not jump over another generalization. The jumps and their size are
chosen in the [settings](11-settings.md).
