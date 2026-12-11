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
  released by beta.2, is designed once so that the other diagrams of UML 2.5.1 (6.1.0), Merise (6.2.0), the
  entity-relationship diagrams (6.3.0) and MADS (6.4.0) are added to it without redesigning it (§2). Its schema holds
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
  package diagram of 6.1.0 needs no change; the applied stereotypes are named by their profile (the standard profile
  in 6.0.0, the profiles of the users with the profile diagram of 6.1.0).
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

### beta.3 — Features

1. **Properties**: `[visibility] ['/'] name [':' type] ['[' multiplicity ']'] ['=' default] ['{' modifiers '}']`,
   every modifier of §9.5.4 (`readOnly`, `union`, `subsets`, `redefines`, `ordered`, `unordered`, `unique`,
   `nonunique`, `seq`, `id`, constraint); derived (`/`); static.
2. **Operations**: every property of §9.6.4 (`query`, `redefines`, `ordered`, `unordered`, `unique`, `nonunique`, `seq`,
   constraint), the multiplicity of the result, the exceptions and streams (§9.6.4), static, abstract, «Create».
3. **Parameters**: direction (`in`, `out`, `inout`), multiplicity, default, properties (§9.4.4).
4. **Receptions** of a class, in the compartment “receptions” below the operations (§9.2.4, §10.3.4).
5. **Application**: the tables of the members and the properties panel edit every part; the inline edition parses the
   full notation.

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
| D9 | An older file breaking `multiplicity_of_composite` or `cannot_be_defined` | Decided (2026-12-11): corrected when it is opened, never blocked: the composition becomes a shared aggregation, the generalization is left out; listed for a `.sly` file, silent for a `.slyum` file of the alphas until the format version 3 lists the corrections |
| D10 | An interface: italics and `{abstract}` | Decided (2026-12-11): its name upright, its operations without `{abstract}`, as the figures of §10.4.4 |
| D11 | The sizes of the diamonds | Decided (2026-12-11): 16 × 10 for an aggregation or a composition, 30 × 30 for a new n-ary association |
| D12 | The text of a constructor | Decided (2026-12-11): `«Create» + Person (name : String) : Person`, the result hidden with the types |
