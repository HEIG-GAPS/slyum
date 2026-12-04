# 4. Members

[Contents](README.md) · Previous: [Classifiers](03-classifiers.md) · Next: [Relations](05-relations.md)

The members of a classifier are its **attributes**, its **operations** (constructors included) with their
**parameters**, and, for an enumeration, its **literals**.

## Notation

| Member | UML 1.4 notation | Example |
|--------|------------------|---------|
| Attribute | `visibility name : type` | `- name : String` |
| Constant attribute | followed by `{const}` | `+ MAX : int {const}` |
| Operation | `visibility name(parameters) : return type` | `+ area(scale : double) : double` |
| Static member (class scope) | <u>underlined</u> | <u>`+ count : int`</u> |
| Abstract operation | *italics* | *`+ draw() : void`* |
| Literal | its name | `RED` |

**Visibility**:

| Symbol | Visibility | Meaning |
|--------|------------|---------|
| `+` | Public | visible everywhere |
| `#` | Protected | visible in the class and its descendants |
| `-` | Private | visible in the class only |
| `~` | Package | visible in the package |

Only an abstract class can have an abstract operation; the operations of an interface are always abstract. A
constructor is neither static nor abstract and has no return type.

## Add a member

- **Context menu** of the classifier: **Add an attribute**, **Add an operation**, or **Add a literal**. The new
  member is ready to be typed.
- **Properties panel**: the tables **Attributes**, **Operations** and **Literals** have the buttons **Add**,
  **Add constructor** (operations), **Duplicate**, **Up**, **Down** and **Remove**.

## Edit a member in the diagram

Double-click the member and type its whole text, as in the diagram, then Enter (Escape cancels):

- attribute: `[visibility] name [: type]`, e.g. `# balance : double`;
- operation: `[visibility] name[(name : type, …)] [: type]`, e.g. `+ deposit(amount : double) : void`.

The parts you do not type keep their value; typing the parentheses replaces the parameters. A name or a type holds
no space; the dimensions of an array are written `[]` or `[n]`, e.g. `int[]`. A rejected text stays in the field,
outlined, with the reason in its tooltip.

## Edit a member in the properties panel

Select the classifier: its members are listed in tables, edited in place.

- **Attributes**: name, type, visibility, **Constant**, **Static**.
- **Operations**: name, return type, visibility, **Abstract**, **Static**. Select an operation to list its
  parameters in the table **Parameters of the selected operation** (name and type), with the button to add a
  parameter.
- **Literals**: their names.

Tab goes to the next name or type. A rejected name or type is explained under its table.

## Context menu of a member

Right-click a member in the diagram:

| Member | Items |
|--------|-------|
| Attribute | **Static**, **Move up**, **Move down** |
| Operation | **Static**, **Abstract** (not in an interface, whose operations are always abstract), **Move up**, **Move down** |
| Constructor, literal | **Move up**, **Move down** |

**Static** makes the member of class scope (underlined), or not; **Abstract** makes the operation abstract (in
italics), or not; **Move up** and **Move down** change its place in its compartment.

## Operations inherited

To add to a class the operations of its parents, use **Overrides and implementations…** on its generalization or
realization (see [Relations](05-relations.md#overrides-and-implementations)).
