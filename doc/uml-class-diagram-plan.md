# Development plan — the UML 2.5.1 class diagram (6.0.0 betas)

The betas of 6.0.0 (`6.0.0-beta.N`, from `beta.1`) bring the class diagram to a 100 % conformance with UML 2.5.1
([`AGENTS.md`](../AGENTS.md) §1); 6.0.0 is released once it is conformant (step R2 of the
[migration plan](javafx-migration-plan.md), §7). The source of truth is the specification of UML 2.5.1
(formal/17-12-05); its rules for the class diagram, and the conversion of the UML 1.4 class diagrams, are the table of
[`AGENTS.md`](../AGENTS.md) §2.2.

The maintainer decided on 2026-12-10 a **complete support** of the class diagram of UML 2.5.1: every element of its
notation, every modifier of a property, of an operation and of a parameter (decisions D2, D4 of §4), and no notation
of UML 1.4 kept (D5).

---

## 1. Principles

- **One model, the latest UML**: `model.uml` becomes the model of UML 2.5.1; there is no UML 1.4 model beside it. A
  UML 1.4 class diagram, from a `.sly` file (Slyum 1.x to 5.x) or from a `.slyum` file of the alphas, is converted when
  it is opened, without loss, never blocked, and the corrections made are listed to the user
  ([`AGENTS.md`](../AGENTS.md) §2).
- **beta.1 keeps the format** (decided by the maintainer, 2026-12-10): it changes the drawing and the checks only; the
  concepts of UML 2.5.1 that it introduces are mapped onto the format version 2 (e.g. the attribute `constant` read as
  `readOnly`).
- **One new format, designed for the whole roadmap** (decided by the maintainer, 2026-12-10): the format version 3,
  released by beta.2, is designed once so that the other diagrams of UML 2.5.1 (6.2.0), Merise (6.3.0), the
  entity-relationship diagrams (6.4.0) and MADS (6.5.0) are added to it without redesigning it (§2). Its schema holds
  the whole class diagram of UML 2.5.1 from beta.2, even the parts implemented by the later betas, so that they do not
  change it; a later change of the schema remains possible, with a new format version and the conversion of the older
  ones ([`AGENTS.md`](../AGENTS.md) §5).
- **One place for the conversion**: the conversion UML 1.4 → UML 2.5.1 is a single class of `persistence`, used both
  by the importer of `.sly` files and by the reader of the project format for the versions 1 and 2, producing the list
  of the corrections (`Notice`, extended to the project format).
- **Each beta is releasable**: the quality gate passes, the `.sly` files of `src/test/resources` and the `.slyum`
  files of every older format version open, the round trip is lossless, the four bundles hold every new text,
  `changelog.md`, `README.md` and the wiki are updated.
- **Each rule is written, then tested**: the table of [`AGENTS.md`](../AGENTS.md) §2.2 gets the row of each element
  before its lot starts, citing the clause of the specification; every rule implemented has a test whose
  `@DisplayName` names it; every conversion is tested with diagrams of UML 1.4.

---

## 2. The format version 3

Decided by the maintainer on 2026-12-10 (D7, §4).

- **Several models per project**: `<model id="…" notation="uml" name="…">`, the notation naming the vocabulary of its
  elements (`uml`, later `merise`, `er`, `mads`); in 6.0.0 a project holds one UML model, the reader accepts several.
- **One schema per notation**: `project.xsd` describes the project, the models, the diagrams and the notes, and imports
  one schema per notation (`uml.xsd`, later `merise.xsd`…), each in its own XML namespace; adding a notation adds a
  schema without changing the others.
- **The UML model as UML names it**: the elements carry the names of the metaclasses of UML 2.5.1 (`class`,
  `interface`, `dataType`, `primitiveType`, `enumeration`, `signal`, `associationClass`, `association`,
  `generalization`, `generalizationSet`, `interfaceRealization`, `dependency`, `usage`, `abstraction`, `realization`,
  `substitution`, `templateBinding`, `constraint`…), nested in **packages** (the namespaces of UML), so that the
  package diagram of 6.2.0 needs no change; the applied stereotypes are named by their profile (the standard profile
  in 6.0.0, the profiles of the users with the profile diagram of 6.2.0).
- **Identifiers unique in the project**, so that a diagram, a note or a later model may refer to any element.
- **Notes of the project** (decided by the maintainer, 2026-12-11): the notes are elements of the project, outside the
  diagrams, each diagram only placing them; a note hidden from every diagram stays in the project and in its tree, to
  be shown again in a diagram. In the format version 2 a note exists only in the diagrams that show it, so hiding its
  last copy removes it from the project; beta.1 keeps that behaviour.
- **Selected diagram** (decided by the maintainer, 2026-12-11): the project remembers the diagram selected when it is
  closed, written silently into the file on closing when the file is writable, so that it opens again on that
  diagram; the viewport (scroll and zoom) is not stored, the file being opened on other screens. Not in beta.1.
- **Generic layout**: a diagram (`type` such as `uml.class`, the `model` it shows) holds nodes (an element, a box) and
  edges (an element, a route, the boxes of its labels), whatever the notation; a node or an edge whose element is
  of an unknown kind is rejected, as an unknown type of diagram today.


### 2.1 Its form (approved by the maintainer on 2026-12-12)

`project.xml` stays the single entry of the archive. Its root is in the namespace of the project; each model is
written in the namespace of its notation, `urn:ch.heig.sipa.slyum:uml` for UML, described by `uml.xsd`, which
`project.xsd` imports; the elements of a notation that the project does not know (an unknown namespace) are rejected,
as an unknown type of diagram.

```xml
<project xmlns="urn:ch.heig.sipa.slyum:project" xmlns:uml="urn:ch.heig.sipa.slyum:uml"
         formatVersion="3" name="Library" authors="" titleBlock="true" selectedDiagram="0">
  <description>…</description>
  <model id="1" notation="uml" name="">
    <uml:display entities="ALL" parameters="TYPE_AND_NAME" enumValues="true" types="true"/>
    <uml:package id="2" name="lending">
      <uml:class id="3" name="Loan" visibility="public" abstract="false" active="false">
        <uml:templateParameter name="T" type="" default=""/>
        <uml:property name="due" type="Date" visibility="private" multiplicity="1" default="" static="false"
                      readOnly="false" derived="false" union="false" ordered="false" unique="true" id="false">
          <uml:redefines name="…"/><uml:subsets name="…"/><uml:constraint>…</uml:constraint>
        </uml:property>
        <uml:operation name="extend" visibility="public" static="false" abstract="false" query="false"
                       stereotype="StandardProfile::Create" parametersView="DEFAULT">
          <uml:parameter name="days" type="int" direction="in" multiplicity="1" default=""/>
          <uml:result type="Date" multiplicity="1" ordered="false" unique="true"/>
          <uml:raisedException type="…"/>
        </uml:operation>
        <uml:reception name="Overdue" visibility="public"/>
        <uml:port name="out" type="Notifier" …/>
      </uml:class>
    </uml:package>
    <uml:associationClass id="4" name="Borrows" …>   <!-- one element: a class and its association (D17) -->
      …the members of a class…
      <uml:memberEnd type="5" name="" visibility="private" multiplicity="0..*" aggregation="none" navigable="true"/>
      <uml:memberEnd type="6" …/>
    </uml:associationClass>
    <uml:association id="7" name=""><uml:memberEnd …/><uml:memberEnd …/></uml:association>
    <uml:generalization id="8" specific="5" general="6"/>
    <uml:interfaceRealization id="9" client="5" supplier="10" name=""/>
    <uml:usage id="11" name="" stereotype="StandardProfile::Call"><uml:client ref="5"/><uml:supplier ref="6"/></uml:usage>
    <uml:nesting id="12" nested="13" nesting="5"/>
    <uml:constraint id="14" name="" specification="xor"><uml:constrained ref="7"/></uml:constraint>
    <uml:generalizationSet id="15" … covering="true" disjoint="true" powertype=""><uml:generalization ref="8"/>…
    <uml:templateBinding id="16" bound="17" template="3"><uml:substitution formal="T" actual="Book"/>…
  </model>
  <note id="20" color="#ffffcc"><text>…</text><link element="3"/></note>
  <diagram name="Overview" type="uml.class" model="1" version="" open="true" grid="10">
    <node element="3" x="…" y="…" width="…" height="…" color="#…"><uml:compartments …/></node>
    <edge element="7" color="#…"><point x="…" y="…"/><label …/><role …/><multiplicity …/></edge>
    <edge element="4" part="associationClass" color="#…"/>   <!-- the dashed line of an association class -->
    <node element="18" …/><edge element="18" end="5" …/>       <!-- an n-ary association: its diamond, its lines -->
    <note ref="20" x="…" y="…" width="…" height="…" color="#…"><link element="3" color="#…">…</link></note>
  </diagram>
</project>
```

- **Elements** carry the names of the metaclasses; the classifiers, the associations, the dependencies, the constraints,
  the generalization sets, the template bindings and the nestings are written in the package that owns them, in an
  order where each element follows those it refers to; the features keep their place in their classifier. The
  enumeration values (`none`, `public`, `in`…) are those of UML 2.5.1, in lower case.
- **Stereotypes** are named by their profile, `StandardProfile::Create`, `StandardProfile::Call`…; the constructor of
  Slyum is an operation with `StandardProfile::Create`, whose result is its class.
- **Notes** are written once, in the project, with the elements they are attached to; each diagram places the notes
  it shows (`<note ref>`), with their colour, their size and the routes of their lines. A note shown by no diagram
  stays in the project.
- **Layout**: a node and an edge name the element they show; an edge also names, when the element has several lines,
  the classifier at the end of the line (`end`, a line of an n-ary association) or the part of the element
  (`part="associationClass"`, the dashed line of an association class). The compartments shown, which depend on the
  notation, are an element of the namespace of the notation in the node.
- **Selected diagram**: `selectedDiagram`, the position of the diagram in the project, written on closing when the
  file is writable.
- **Conversion**: the reader keeps a reader of the versions 1 and 2 (their schema kept as `project-2.xsd`) that builds
  the same project, the corrections listed to the user (`Notice`, beta.2 step 4); the history keeps the project in the
  version 3.

The steps of the format, each committed on the branch once the quality gate passes:

| # | Step | Content |
|---|------|---------|
| F1 | Design | This section, `project.xsd` and `uml.xsd` (now in the resources of `persistence`), approved by the maintainer (2026-12-12) |
| F2 | Model | The notes of the project, placed by the diagrams; the selected diagram; the association class one element (M4e, D17) in the model, the diagrams, the application and the readers of the older formats |
| F3 | Writer and reader | The version 3 written and read, the versions 1 and 2 read and converted; the history in the version 3 |
| F2b done | Selected diagram | Remembered by the project, written on closing (2026-12-12) |
| F2a done | Notes | The notes of the project kept when no diagram shows them, written once in the version 3 (2026-12-12) |
| F3 done | Order | Done first (2026-12-12): the history keeps the project in the version 3, so that the model changes of F2 are kept by an undo |
| M4e done | Association class | One element (2026-12-12): `AssociationClass` holds its binary association, of its identifier, written with its two `uml:memberEnd`; the diagrams draw the line of its association under its identifier and its dashed line under the opposite one (`Diagram.classLineKey`), written as the edge of the part `associationClass`; the versions 1 and 2 and the `.sly` files merge the class and its association (`UmlModel.attach`), the name of the association lost |
| F4 | Corrections | One class of conversion of UML 1.4, its corrections listed after the opening of a `.sly` file or of a `.slyum` file of the alphas, the warning before the conversion also for the latter |
| F4 done | Corrections | `Uml14Conversion` (2026-12-12), used by `SlyImporter` and `LegacyProjectReader`: the changes of the model listed (D18), the arrays converted (D1, D6); a `.slyum` file of the versions 1 and 2 opens after a warning, without copy (D19), its file never rewritten on closing |

---

## 3. Lots

Each lot lists its work by layer: model (`model.uml`), persistence and conversion, rendering (`render.uml`),
application (`app`: tools, properties panel, `MemberTables`, bundles), tests, documentation.

### beta.1 — The elements of Slyum drawn and checked in UML 2.5.1 (format unchanged)

Status: implemented on 2026-12-11 (G1 to G10), with the decisions D9 to D12.

| # | Element | Today (UML 1.4, Slyum 5.x) | UML 2.5.1 |
|---|---------|----------------------------|-----------|
| G1 | Keywords | `<< interface >>` (`EntityFigure`) | In guillemets: «interface» (§9.2.4) |
| G2 | Enumeration | Keyword `enum` (`EnumEntity.STEREOTYPE`) | «enumeration» (§10.2.4), the literals under the name (decided 2026-12-10) |
| G3 | Read-only attribute | `{const}` | `{readOnly}` (§9.4.4); the format keeps `constant` |
| G4 | Abstract operation | *Italics* | `{abstract}` after the operation (decided 2026-12-10), not in an interface (D10) |
| G5 | Operation without result | `: void` | Nothing after the parentheses; the format keeps `void` |
| G6 | Constructor | `: void`, without keyword | `«Create» + Person (name : String) : Person` (§11.4.4, D12); the format keeps `constructor` |
| G7 | Composition | No check of the whole | Upper bound of the whole ≤ 1 (`multiplicity_of_composite`, `COMPOSITE_MULTIPLICITY`); an older file corrected (D9) |
| G8 | Association class | `ASSOCIATION_CLASS_CYCLE` | Also no end that specializes it (`cannot_be_defined`, `ASSOCIATION_CLASS_SPECIALIZED_END`); an older file corrected (D9) |
| G9 | Aggregation diamond | 26 × 14, larger than the n-ary diamond (20 × 20) | 16 × 10; a new n-ary diamond 30 × 30 (D11, §11.5.4) |
| G10 | Notations of UML 1.4 | Any left in the drawing | Removed (D5) |

Also: the review of every figure of `render.uml` against §2.2 (G10), the Javadoc that cites §2.1 citing §2.2, the
notes of the release saying that the drawing follows UML 2.5.1.

### beta.2 — Format version 3 and model of UML 2.5.1

Status: implemented on 2026-12-12 (items 1 to 6: the steps M1 to M5 and M4e of the model, F1 to F4 of the format, §2.1),
with the decisions D13 to D19.

1. **Model**: `model.uml` reorganized on the metaclasses of UML 2.5.1 (packages, classifiers, properties as attributes
   and association ends, operations, parameters, relationships), with the place of every element of the later lots,
   so that they add behaviour and drawing, not structure; `model.project` with several models.
2. **Format** version 3 (§2): `project.xsd` and `uml.xsd`, reader and writer, the versions 1 and 2 read and converted.
3. **Conversion** UML 1.4 → UML 2.5.1: G3, G5, G6 in the model; the dependencies by the table of
   [`AGENTS.md`](../AGENTS.md) §2.2 (keyword → kind, «realize» → realization, any other text → name); the arrays of
   a type by D1; `Navigation` by end (bidirectional → both ends navigable, one way → one navigable end).
4. **Application**: the warning before the conversion also for the `.slyum` files of the alphas; the list of the
   corrections after the opening.
5. **Tests**: a file of each older format version and every `.sly` file converted, saved, opened again, with the same
   diagram; the list of the corrections checked.
6. **Documentation**: wiki (`format-projet.md`, `modele.md`, `import-sly.md`, with Mermaid diagrams of the format and of
   the model), [`AGENTS.md`](../AGENTS.md) §1 and §5 (format).

#### The model of UML 2.5.1

The classes of `model.uml` carry the names of the metaclasses of UML 2.5.1, with the prefix `Uml` where the name
clashes with `java.lang` (D13); an attribute and an association end are one class, `Property` (D14):

```
Element
├── NamedElement
│   ├── UmlPackage ── UmlModel                 packages, the model of a project
│   ├── Classifier
│   │   ├── UmlClass ── AssociationClass
│   │   ├── Interface
│   │   ├── DataType ── Enumeration, PrimitiveType
│   │   └── Signal
│   ├── Property, Operation, Reception        features of a classifier
│   ├── Parameter, EnumerationLiteral
│   └── Constraint
└── Relationship
    ├── Generalization, GeneralizationSet
    ├── Association                            ends: Property
    └── Dependency ── Usage, Abstraction ── Realization ── InterfaceRealization, Substitution
```

The work is made in steps on the branch, each passing the quality gate before its commit (D15); M1, M2, M3, M4a to M4d and
M5 are done (2026-12-12), M4e with the format version 3 (decided by the maintainer, 2026-12-12, done the same day); M4b also reads the label of a dependency as its kind and its name (the conversion of
AGENTS.md §2.2), the list of these corrections coming with the conversion step. In M2 the models of a project have identifiers of their own, among the models, while the identifiers of
the elements and of the notes are unique in the whole project; the format version 2 and the history (which keeps the
project written in that format) hold one model, no package and none of the modifiers added by M3, until the
format version 3:

| # | Step | Content |
|---|------|---------|
| M1 | Names | The classes renamed to the metaclasses: `UmlElement` → `Element`, `ClassModel` → `UmlModel`, `Entity` → `Classifier`, `ClassEntity` → `UmlClass`, `InterfaceEntity` → `Interface`, `EnumEntity` → `Enumeration`, `EnumValue` → `EnumerationLiteral`, `Attribute` → `Property`, `Method` → `Operation`, `Relation` → `Relationship`, `Inheritance` → `Generalization`, with their methods |
| M2 | Packages and models | `UmlPackage`, `UmlModel` as the root package, the project holding several models, the identifiers unique in the project |
| M3 | Features | `Property` also the association end (`Role` merged); every modifier of a property, an operation and a parameter (§9.4.4, §9.5.4, §9.6.4) held by the model |
| M4 | Relationships | M4a `InterfaceRealization` apart from `Generalization`; M4b the kinds of dependency; M4c the navigability and the aggregation held by the ends of an association; M4d the nested classifiers owned by their class (D16); M4e the association class one element (D17) |
| M5 | Later elements | `DataType`, `PrimitiveType`, `Signal`, `Reception`, `Constraint`, `GeneralizationSet`, the active class, ports, qualifiers, templates: held by the model, drawn by their lot |

### beta.3 — Features

1. **Properties**: `[visibility] ['/'] name [':' type] ['[' multiplicity ']'] ['=' default] ['{' modifiers '}']`,
   every modifier of §9.5.4 (`readOnly`, `union`, `subsets`, `redefines`, `ordered`, `unordered`, `unique`,
   `nonunique`, `seq`, `id`, constraint); derived (`/`); static.
2. **Operations**: every property of §9.6.4 (`query`, `redefines`, `ordered`, `unordered`, `unique`, `nonunique`, `seq`,
   constraint), the multiplicity of the result, the exceptions and streams (§9.6.4), static, abstract, «Create».
3. **Parameters**: direction (`in`, `out`, `inout`), multiplicity, default, properties (§9.4.4).
4. **Receptions** of a class, in the compartment “receptions” below the operations (§10.3.4).
5. **Application**: the tables of the members and the properties panel edit every part; the inline edition parses the
   full notation.

The steps, on the branch `beta3-features`, each committed once the quality gate passes (decisions D21 to D24):

| # | Step | Content |
|---|------|---------|
| P1 | Attribute, text | The whole notation of §9.5.4 shown: `/`, `[multiplicity]`, `= default`, `{readOnly, union, subsets x, redefines y, ordered, nonunique, seq, id, constraint}` |
| P2 | Attribute, edition | The notation read when it is typed in the diagram (`FeatureNotation`, shared with the parameters and the result) |
| O1 | Operation, text | The properties of §9.6.4 (`query`, `redefines`, order and uniqueness of the result, constraint), the multiplicity of the result, the raised exceptions |
| O2 | Parameter | `[direction] name : type [multiplicity] = default {properties}`, with `stream` and `exception` |
| O3 | Operation, edition | The whole signature read when it is typed, reusing P2 and O2 |
| R1 | Receptions | The compartment “receptions” below the operations, `«signal» name (parameters)`, hidden as the other compartments |
| A1 | Application | A form of the member selected in the properties panel for every part, the tables keeping the main ones; the texts in the four bundles |
| P1, P2 done | Attribute | 2026-12-18 |
| O1 to O3 done | Operation, parameter | 2026-12-18: `{abstract}` first among the properties; the raised exceptions not shown (no notation in §9.6.4); the direction `in` not shown, a property of a parameter outside §9.4.4 refused (`UNKNOWN_PROPERTY`) |
| R1 done | Receptions | 2026-12-18: a `Reception` is a `Member` of its class, after its operations, edited, moved and searched as the other members |
| A1 done | Application | 2026-12-18: under the tables of the members, the details of the member selected last (`MemberDetails`): the parts that its table does not edit, the raised exceptions of an operation included; a table of the receptions of a class (name, visibility), their parameters in their details |

### beta.4 — Relationships

1. **Dependencies**: dependency, usage («use» and «Call», «Create», «Instantiate», «Send», «Responsibility»),
   abstraction («abstraction», «Derive», «Refine», «Trace»), realization, substitution («substitute», §9.2.4), with their name; a dependency
   between several clients and suppliers (§7.7.4).
2. **Associations**: navigability per end (navigable, not navigable, unspecified), the arrows and crosses shown by an
   option of the diagram (D3, §11.5.4); the ownership of an end (the dot); qualifiers; derived associations and ends;
   the name with its reading direction; the property strings of the association and of its ends; generalization
   between associations.
3. **Generalizations**: generalization sets with `{complete, incomplete, disjoint, overlapping}` and powertypes (§9.7.4),
   the shared target style (§9.2.4).
4. **Interfaces**: the provided interface as a ball (lollipop) and the required interface as a socket (§10.4.4).
5. **Constraints** between elements (`{xor}`), as text in braces, in a note or on a dashed line (§7.6.4).

### beta.5 — Classifiers

1. **Data types and primitive types** (§10.2), **signals** (§10.3).
2. **Active class**: a vertical bar on each side (§11.4.4).
3. **Templates**: template classifiers with their parameters, bound classifiers and template bindings «bind»
   (§7.3, §9.3).
4. **Ports** of a class (§11.3.4).
5. **Nested classifiers** in a compartment, beside the ⊕ notation (§7.4.4, §12.2.4).

### rc.1 — Conformance review

A review of every row of §2.2 against the application, the exports and the files of every older version; the gaps
found are fixed before 6.0.0, no new feature.

---

## 4. Decisions of the maintainer

| # | Question | Decision |
|---|----------|----------|
| D1 | The dimensions of an array in a type (`int[]`, `double[3][]`) | Decided (2026-12-10): an array of a primitive type, or of a type that is not shown in the diagram, keeps its dimensions in the type; otherwise they become a multiplicity |
| D2 | The modifiers of a property, of an operation and of a parameter | Decided (2026-12-10): all of UML 2.5.1 |
| D3 | The crosses of the non-navigable ends | Decided (2026-12-10): an option of the diagram |
| D4 | The elements of UML 2.5.1 that Slyum did not draw | Decided (2026-12-10): all of them |
| D5 | The notations of UML 1.4 taught at the HEIG-VD | Decided (2026-12-10): none kept, Slyum follows UML 2.5.1 |
| D6 | D1 for a type shown in the diagram | Decided (2026-12-10): `Student[]` → `Student [*]`, `Student[3]` → `Student [3]`; an array of arrays (`Student[][]`), which has no multiplicity, keeps its dimensions in the type |
| D7 | The format version 3 as proposed in §2 | Decided (2026-12-10): as proposed |
| D8 | The order of the betas 3 to 5 | Decided (2026-12-10): features, relationships, classifiers |
| D9 | An older file breaking `multiplicity_of_composite` or `cannot_be_defined` | Decided (2026-12-11): corrected when it is opened, never blocked: the composition becomes a shared aggregation, the generalization is left out; listed for a `.sly` file and, since F4, for a `.slyum` file of the alphas |
| D10 | An interface: italics and `{abstract}` | Decided (2026-12-11): its name upright, its operations without `{abstract}`, as the figures of §10.4.4 |
| D11 | The sizes of the diamonds | Decided (2026-12-11): 16 × 10 for an aggregation or a composition, 30 × 30 for a new n-ary association |
| D12 | The text of a constructor | Decided (2026-12-11): `«Create» + Person (name : String) : Person`, the result hidden with the types |
| D13 | The names of the classes of the model | Decided (2026-12-11): the names of the metaclasses of UML 2.5.1, prefixed by `Uml` when they clash with `java.lang` (`UmlClass`, `UmlPackage`, `UmlModel`) |
| D14 | An attribute and an association end | Decided (2026-12-11): one class, `Property`, as in UML 2.5.1 (§9.5, §11.5) |
| D15 | The way of the reorganization of the model | Decided (2026-12-11): steps M1 to M5, each committed on the branch once the quality gate passes |
| D16 | A nested classifier (the ⊕ line, `InnerClass`) | Decided (2026-12-11): owned by its class, as UML 2.5.1 (§9.2, `nestedClassifier`), at most one owner; the ⊕ line stays an element of its own, so that the diagram keeps its route; a `.sly` file nesting a classifier in two classes keeps the first, the other listed as a correction |
| D17 | The association class, two elements in Slyum 5.x | Decided (2026-12-11): one element, both a class and an association with one name (§11.5.4); one identifier for its box and its line |
| D18 | The corrections listed after a conversion | Decided (2026-12-12): the changes of the model only (composition, generalization or nesting left out, name of an association merged into its association class, dependency keyword, array type); the notation changes said once, in the warning before the conversion |
| D19 | A `.slyum` file of the alphas and of beta.1 | Decided (2026-12-12): the warning before the conversion, no copy of the original; the file is overwritten in version 3 when the user saves it |
| D20 | The rule S110 of SonarQube (more than five parents) on `InterfaceRealization` and `Substitution` | Decided (2026-12-13): suppressed on these two classes (`@SuppressWarnings("java:S110")`, the reason in their Javadoc), their depth being the one of the metaclasses of UML 2.5.1 (D13: Element, Relationship, Dependency, Abstraction, Realization); the hierarchy is sealed and its intermediate classes hold no state; the rule stays active elsewhere |
| D21 | The order and the uniqueness shown | Decided (2026-12-18): only when they are not the default of UML 2.5.1 (unordered, unique): `{ordered}`, `{nonunique}`, `{seq}`; `{unordered}` and `{unique}` read when they are typed |
| D22 | The edition of every part of a member | Decided (2026-12-18): a form of the member selected in the properties panel; the tables of the members keep the main parts |
| D23 | A reception before the signals are drawn (beta.5) | Decided (2026-12-18): it names its signal by its name |
| D24 | The clause of the compartment “receptions” | Decided (2026-12-18): §10.3.4, not §9.2.4 |
