# AGENTS.md — Slyum

This file directs AI agents (e.g., Codex, Claude Code, GitHub Copilot, Hermes, Opencode) working on the `slyum`
codebase. All rules below are **mandatory** unless explicitly overridden by a human maintainer.

---

## 1. Project overview

- **What it is**: a desktop editor of **modelling diagrams**, designed for teaching: only the useful elements, an
  interface that is quick to learn, a diagram that is pleasant to read. Today it edits the **class diagrams of
  UML 1.4** (see §2).
- **Where it is going** (decided by the maintainer, 2026-11-29):
  1. migration from Swing to **JavaFX 25**, following [`doc/javafx-migration-plan.md`](doc/javafx-migration-plan.md);
  2. the notion of **project**: a project holds several models and diagrams, of one or several notations; the
     diagrams form a **flat typed list** (decided by the maintainer, 2026-12-01): each diagram has a notation and a
     type (`model.project.Notation`, `DiagramType`, e.g. UML · class diagram), shown as a tag next to its name in
     the tree of the project, without grouping;
  3. **UML 2.5.1**, the latest version of UML: every diagram of the specification (structure and behaviour). Slyum
     **follows the latest version of UML** (decided by the maintainer, 2026-12-07): the UML 1.4 class diagrams are
     converted to it when they are opened, and the other diagrams are implemented in the latest version only, never
     in UML 1.4;
  4. an **MCP server** (`slyum --mcp`, standard input and output only) so that an AI agent can drive Slyum to produce
     diagrams (plan, §10), made right after the class diagram, before the other diagrams and notations;
  5. **Merise**: conceptual, logical and physical data models (MCD, MLD, MPD) and the treatment models, with the
     **import of PowerDesigner** projects;
  6. **Entity-relationship** diagrams;
  7. **MADS** (after Merise and the entity-relationship diagrams), its reference work to be fixed by the maintainer.

  The **versions** (decided by the maintainer, 2026-12-10; the MCP server brought forward to 6.1.0,
  2026-12-15): 6.0.0-alpha.4 is the last alpha; the betas (6.0.0-beta.N, from beta.1) bring the class diagram to a **100 % conformance with UML 2.5.1**; **6.0.0** is released
  once it is conformant; **6.1.0** brings the MCP server; **6.2.0** every diagram of UML 2.5.1; **6.3.0** is about
  Merise (with the import of PowerDesigner); **6.4.0** about the entity-relationship diagrams; **6.5.0** about MADS,
  once its definition is fixed. The roadmap and its order are in the plan (§7 of the plan). The features are specified by the maintainer — **do not
  invent features** that have not been requested, and do not implement a notation before its source of truth (§2) is
  fixed.
- **Compatibility of the projects** (decided by the maintainer, 2026-11-29): the old files must be **easy to take
  over and convert into the new format**. Every `.sly` file saved by any released version of Slyum (1.x to 5.x)
  **must** open in every later version, without loss, as a project holding one UML class diagram (UML 1.4 today,
  converted to the latest version of UML once it is implemented, §2); saving it writes
  the **new project format** (§5), never the old one. A conversion of a whole folder of `.sly` files is offered too.
  Adding a notation, a version of UML or a type of diagram never breaks this rule.
- **Conversion of an old file** (decided by the maintainer, 2026-11-29): the user is told **clearly**, before the
  conversion, that the converted project can no longer be opened by Slyum 5.x; an **automatic copy** of the original
  file is made before anything is written (`<name>.sly` copied as `<name> (Slyum 5).sly` next to it, or into the
  backups of the data folder when its folder is not writable), and the original itself is never modified nor deleted.
- **Language / runtime**: **Java 25** only (current LTS). No Kotlin, Groovy, Scala, JavaScript or other JVM language,
  no preview features (`--enable-preview`) without the maintainer's approval. The `<java.version>` property of
  `pom.xml` governs the compiler `release` flag and the enforcer's `requireJavaVersion` rule.
- **Build system**: **Apache Maven only** (≥ 3.9.0, enforced). No Gradle, no Ant (the legacy `build-slyum.xml` and
  `tools/` are removed by the migration), no ad-hoc shell build scripts: every build, test, quality and packaging step
  is driven by `pom.xml`.
- **Coordinates**: group ID `ch.heig.sipa` · artifact ID `slyum`.
- **Root package**: `ch.heig.sipa.slyum`.
- **Source repository**: GitLab of the HEIG-VD, `lab.gaps.heig-vd.ch/gitlab/slyum/slyum.git`, the reference. Public
  copy on GitHub, `github.com/HEIG-GAPS/slyum`, licence MIT (`LICENSE`): once the quality gate passes on `master`, the
  job `github_sync` of `.gitlab-ci.yml` publishes the tree **without the private paths** as a new commit on top of the
  GitHub history (no commit, message or author of GitLab published; its message is made of the entries of
  `changelog.md` added or changed since the last snapshot, titled by their names, or the section of the version for a
  tag), then deletes the other branches of GitHub, except the branch of an open pull request. The releases
  (installers) are built and published on GitHub; a release closes the open issues of GitHub cited in its notes. CI: `.gitlab-ci.yml` on GitLab (quality gate,
  SAST, Secret Detection, publication), `.github/workflows/` on GitHub only (quality gate, CodeQL, dependency review,
  release).
- **Private paths**: `wiki/` (submodule, the wiki of the GitLab project), `.gitmodules` (its declaration),
  `.gitlab-ci.yml` and `maven.xml` (Maven settings of the GitLab pipeline) are never published on GitHub. The
  published documentation (`README.md`, `DESIGN.md`, `changelog.md`, `doc/`) has no link to them, and no published
  file holds a private address or a secret. A new private path is added to `PRIVATE_PATHS` of the job `github_sync`.
- **Technical documentation**: the wiki of the GitLab project, submodule `wiki/`
  (`lab.gaps.heig-vd.ch/gitlab/slyum/slyum.wiki.git`), see §12.
- **Main dependencies** (target of the migration, see `pom.xml` for the versions):
  - `org.openjfx:javafx-controls`, `org.openjfx:javafx-fxml` — user interface, views in FXML.
  - `org.apache.pdfbox:pdfbox` (Apache-2.0) — export of a diagram as PDF.
  - `org.commonmark:commonmark` (BSD-2-Clause) — parsing of the notes of a release, in Markdown, shown by the offer
    of an update.
- **Test dependencies**: JUnit Jupiter (`junit-jupiter-api`, `junit-jupiter-params`, `junit-jupiter-engine`), TestFX
  (`testfx-junit5`), Monocle (`org.testfx:openjfx-monocle`).
- **Module**: `ch.heig.sipa.slyum` (`src/main/java/module-info.java`).
- **Run**: `mvn compile javafx:run` (entry point `ch.heig.sipa.slyum.app.Launcher`).
- **Packages** (target of the migration; the table of §13 lists what is not done yet):
  - `ch.heig.sipa.slyum.model` — the models, no JavaFX: `model.project` (project, models, diagrams and their
    classification — `Notation`, `DiagramType` —, layout of the elements in a diagram: positions, sizes, colours,
    routes of the links), and one package per notation (§2):
    `model.uml` (today the class diagram, its classes named after the metaclasses of UML 2.5.1, prefixed by `Uml`
    when the name clashes with `java.lang`: `UmlModel`, `UmlPackage`, `Element`; classifiers `Classifier`,
    `UmlClass` (with its `Reception`s and `Port`s), `Interface`, `Enumeration`, `AssociationClass` (one element holding
    its `Binary`), `DataType`, `PrimitiveType`, `Signal`, with their `TemplateParameter`s; features `Property`,
    `Operation` (constructors included), `Parameter`, `EnumerationLiteral`; `Type`, `Visibility`; relationships
    `Relationship`, `Binary` (with its `AggregationKind`: association, aggregation, composition), `Multi`,
    `Generalization`, `Nesting`, `Dependency` (with `Usage`, `Abstraction`, `Realization`, `InterfaceRealization`,
    `Substitution`, `StandardStereotype`), their ends being `Property` too; `Constraint`, `GeneralizationSet`,
    `TemplateBinding`; `Multiplicity`; name validation, `ModelException` and `ValidationError`; reorganized on the
    metaclasses by the steps M1 to M5 of [`doc/uml-class-diagram-plan.md`](doc/uml-class-diagram-plan.md), done in
    beta.2), later
    `model.merise`, `model.mads`, `model.er`. The notes are `model.project.Note`.
  - `ch.heig.sipa.slyum.history` — undo / redo of the changes (`History`, snapshots of the project). No JavaFX.
  - `ch.heig.sipa.slyum.geometry` — points, dimensions, rectangles, lines and colours (`Rgb`) of the diagrams. No
    JavaFX.
  - `ch.heig.sipa.slyum.render` — the drawing surface of a diagram (`Painter`, text measures); `render.uml`, the
    figures of the class diagram (`ClassDiagramFigures`, `ClassifierFigure`, `LinkFigure`, `NoteFigure`);
    its exports (SVG, EPS, PDF, PNG). No JavaFX.
  - `ch.heig.sipa.slyum.persistence` — the project format (reader, writer, schema), the importer of the legacy `.sly`
    files and the conversion of UML 1.4 into UML 2.5.1 (`persistence.legacy`, `Uml14Conversion`, used by the
    importer and by the reader of the format versions 1 and 2), the settings, the recent projects.
  - `ch.heig.sipa.slyum.update` — automatic update from the releases on GitHub: `Updater`, `GitHubUpdater`, `Version`,
    `Target`, `Release`, `UpdateException` + `UpdateError`. No JavaFX.
  - `ch.heig.sipa.slyum.app` — the JavaFX application: `Launcher` (entry point, does not extend `Application`),
    `SlyumApplication`, the main window, the diagram views (`app.diagram`: the graphic components of the diagram drawn
    on a `Canvas` through a `Painter`), the tree of the project, the properties panel (with the tables of the
    members, `MemberTables`, and the details of the member selected, `MemberDetails`), the dialogs, the theme, the
    icons (`app.icons`), the texts (`Languages`, `Messages`), the offer of an update (`UpdateController`, `Markdown`).

---

## 2. Domain rules

Each notation has its source of truth. When the code and the source disagree, report it to the maintainer instead of
silently choosing one.

| Notation | Source of truth | Status |
|----------|-----------------|--------|
| UML 1.4 | OMG *Unified Modeling Language Specification*, version 1.4 (formal/01-09-67), chapter 3 "UML Notation Guide" | Class diagram implemented, to be converted to UML 2.5.1 when it is opened once UML 2.5.1 is implemented; no other diagram in UML 1.4 |
| UML 2.5.1 | OMG *Unified Modeling Language*, version 2.5.1 (formal/17-12-05) | To do: the latest version of UML, followed by Slyum (notation `uml`); rules of the class diagram in §2.2, supported completely; no notation of UML 1.4 kept (decided 2026-12-10) |
| Merise | Reference work to be fixed by the maintainer | To do; decision pending |
| PowerDesigner import | Formats of the files of PowerDesigner (`.mcd`, `.mld`, `.mpd`, `.pdm`, XML form) | To do; versions supported to be fixed by the maintainer |
| MADS | Reference work to be fixed by the maintainer | To do; decision pending |
| Entity-relationship | P. P. Chen, *The Entity-Relationship Model — Toward a Unified View of Data*, ACM TODS 1(1), 1976, unless the maintainer fixes another reference | To do; decision pending |

Each notation lives in its own model package (`model.uml`, for the latest version of UML, `model.merise`, `model.mads`,
`model.er`) on a common core (`model.project`: project, models, diagrams, identifiers); the diagram framework of the
`app` and the `Painter` are shared by every notation. Each diagram is classified by its `DiagramType`, which names its
`Notation` and its kind; a type is declared only when it is implemented, and a diagram never changes its type.

### 2.1 UML 1.4 — class diagram

Section "Static Structure Diagrams" of the specification. The rules relevant to the code are:

| Element | Notation (UML 1.4) | Impact on the code |
|---------|--------------------|--------------------|
| Class | Rectangle with three compartments: name, attributes, operations; an abstract class has its name in *italics*. | `UmlClass`, `ClassifierFigure`; the compartments can be hidden (`ViewEntity`). |
| Interface | Class with the stereotype «interface»; its operations are abstract. | `Interface`, `ClassifierFigure`; `CONCRETE_METHOD_IN_INTERFACE`. |
| Enumeration | Class with the stereotype «enumeration» and its literals. | `Enumeration`, `EnumerationLiteral`, `ClassifierFigure`. |
| Association class | Class attached to its association by a dashed line; it is never an end of its own association, directly nor through the association of another association class (§2.5.3, AssociationClass: "cannot be defined between itself and something else"), but may be an end of another association that has its own association class (decided by the maintainer, 2026-12-04). | `AssociationClass`, `ClassifierFigure`, `LinkFigure`; `ASSOCIATION_CLASS_CYCLE`. |
| Feature | `visibility name : type`; operation `visibility name(parameters) : return type`; a feature of class scope (static) is <u>underlined</u>, an abstract operation in *italics*. | `Property`, `Operation`, `Parameter`, `Type`, `Visibility`. |
| Visibility | `+` public, `#` protected, `-` private, `~` package. | `Visibility`. |
| Multiplicity | `lower..upper`, `*` for an unlimited upper bound, `lower ≤ upper`. | `Multiplicity`. |
| Association | Solid line between two classes (binary) or a diamond joining several classes (n-ary), with the role names and the multiplicities at the ends; an arrow shows the navigability. | `Binary`, `Multi`, `Property` (the ends), `Navigation`, `LinkFigure`. |
| Aggregation / composition | Hollow diamond (aggregation) or filled diamond (composition) at the end of the aggregate. | `Binary` with `AggregationKind.AGGREGATION` or `COMPOSITION`. |
| Generalization | Solid line with a hollow triangle towards the parent, between two classes or two interfaces; no classifier inherits from itself, directly or through other generalizations (§2.5.3, GeneralizableElement: "circular inheritance is not allowed"). | `Generalization`, `UmlModel.inherits`; `INHERITANCE_CYCLE`. |
| Realization | A class realizing an interface: dashed generalization arrow (dashed line, hollow triangle towards the interface), as Slyum 5.x; between two interfaces it is a generalization, solid: UML prevails over Slyum 5.x (decided by the maintainer, 2026-12-03). | `InterfaceRealization` (a `Generalization` from a class to an interface in Slyum 5.x and in the format version 2), `ClassDiagramFigures.styleOf`. |
| Dependency | Dashed line with an open arrow towards the supplier. | `Dependency`. |
| Inner class | Line with a circled cross (anchor) at the end of the enclosing class. | `Nesting`. |
| Note | Rectangle with a folded corner, attached by a dashed line. | `Note` (`model.project`), `NoteFigure`. |

### 2.2 UML 2.5.1 — class diagram

Clauses 7 "Common Structure", 9 "Classification", 10 "Simple Classifiers", 11 "Structured Classifiers" and 22 "Standard
Profile" of the specification; the names in `code` are its constraints (OCL). The betas of 6.0.0 bring the class diagram
to these rules (§1). The rules relevant to the code are:

| Element | Notation (UML 2.5.1) | Impact on the code |
|---------|----------------------|--------------------|
| Class | Rectangle with the compartments name, attributes, operations, each of them may be suppressed (§11.4.4); an abstract class has its name in *italics* or the property `{abstract}` under its name (§9.2.4). | `UmlClass`, `ClassifierFigure`, `ViewEntity`: unchanged. |
| Interface | Rectangle with the keyword «interface» (§10.4.4); every feature of an interface is public (§10.5.5.5, `visibility`). | `Interface`, `ClassifierFigure`; `CONCRETE_METHOD_IN_INTERFACE` kept; the constraint `visibility` is not checked: the visibility of the members of an interface depends on the programming language (Java allows private methods; decided by the maintainer, 2026-12-10); its name is upright and its operations, always abstract, are not marked `{abstract}`, as in the figures of §10.4.4 (decided by the maintainer, 2026-12-11). |
| Enumeration | Rectangle with the keyword «enumeration»; its literals, one per line, in a compartment named “literals” below the operations compartment; the attributes and operations compartments may be suppressed, and typically are (§10.2.4). | `Enumeration`, `EnumerationLiteral`, `ClassifierFigure`: the literals stay under the name, as in Slyum 5.x (decided by the maintainer, 2026-12-10). |
| Attribute | `[visibility] ['/'] name [':' type] ['[' multiplicity ']'] ['=' default] ['{' modifier, … '}']`, the modifiers `readOnly`, `ordered`, `unordered`, `unique`, `nonunique`, `seq`, `id`, `redefines`, `subsets`, `union` (§9.5.4); without multiplicity, the multiplicity is 1; a static attribute is <u>underlined</u>, a read-only one has `{readOnly}` (§9.4.4). | `Property`, `Type`, `Multiplicity`: the multiplicity of an attribute is written after its type, in brackets (§7.5.4); the property `{const}` of Slyum is `{readOnly}` (decided by the maintainer, 2026-12-10); the order and the uniqueness are shown only when they are not the default, `{ordered}`, `{nonunique}`, `{seq}` (decided 2026-12-18); the notation is read and written by `FeatureNotation`. |
| Operation | `[visibility] name '(' [parameter, …] ')' [':' [return type] ['[' multiplicity ']'] ['{' property, … '}']]`, the properties `query`, `ordered`, `unordered`, `unique`, `nonunique`, `seq`, `redefines` and a constraint (§9.6.4); without return type, nothing follows the colon, which may be omitted; a static operation is <u>underlined</u> (§9.4.4); a constructor is an operation with the stereotype «Create» whose single return parameter has the type of its class (§11.4.4, §22.3). UML 2.5.1 defines no notation of an abstract operation (only `isAbstract`, §9.9) and no constraint forbidding an abstract operation in a concrete class. | `Operation`; the return type `void`, the constructors and the *italics* of an abstract operation are converted (below); an abstract operation is shown with `{abstract}` after it (decided by the maintainer, 2026-12-10); `ABSTRACT_METHOD_IN_CONCRETE_CLASS` is a rule of Slyum; `{abstract}` comes first among the properties; §9.6.4 defines no notation of the raised exceptions, which are not shown. |
| Parameter | `[direction] name ':' type ['[' multiplicity ']'] ['=' default] ['{' property, … '}']`, the direction `in` (by default when omitted), `out`, `inout` (§9.4.4). | `Parameter`: the direction `in` and the default order and uniqueness are not shown (decided 2026-12-18); `{exception}` and `{stream}` for `isException`, `isStream` (§9.4.3); another property is refused (`UNKNOWN_PROPERTY`). |
| Visibility | `+` public, `-` private, `#` protected, `~` package (§9.5.4, §9.6.4; `VisibilityKind`, §7.4). | `Visibility`: unchanged. |
| Multiplicity | `lower..upper`, `*` for an unlimited upper bound, `n` for `n..n`, `*` for `0..*`; in brackets in a text (attribute, parameter), without brackets at the end of an association; `lower ≥ 0`, `upper ≥ lower` (§7.5.4; `lower_ge_0`, `upper_ge_lower`, §7.8). | `Multiplicity`: unchanged. |
| Association | Solid line between two classifiers (binary) or a hollow diamond joining several classifiers (n-ary), with its name, the role names, multiplicities and properties at the ends (§11.5.4); an open arrowhead shows a navigable end, a small cross a non-navigable one; a tool may choose, for a whole diagram, to show every arrow and cross, none of them, or no cross and the arrows of the one-way associations only, the two-way navigability then drawn without arrow (§11.5.4). | `Binary`, `Multi`, `Property` (the ends), `Navigation`, `LinkFigure`: the drawing of Slyum 5.x is the third option; the crosses, if wanted, fixed by the maintainer. |
| Aggregation / composition | Hollow diamond (shared aggregation) or filled diamond (composition) at the end of the whole, smaller than the diamond of an n-ary association (§11.5.4); only a binary association is an aggregation, one of its ends only (`binary_associations`, §11.8.1); the end of the whole of a composition has an upper bound of at most 1 (`multiplicity_of_composite`, §9.9). | `Binary` with `AggregationKind`, held by its second end, the part (`Property.getAggregation`), `Ends`: the diamond of an aggregation is 16 × 10, the diamond of an n-ary association 30 × 30 when it is created (decided by the maintainer, 2026-12-11); `COMPOSITE_MULTIPLICITY`, `AGGREGATION_ENDS`. |
| Association class | Class attached by a dashed line to the line or the diamond of its association, one element with one name, shown on the path, in the class or both (§11.5.4); no end of its association is the association class itself or one of its specializations (`cannot_be_defined`, §11.8.2.4). | `AssociationClass`, one element holding its `Binary` of the same identifier (D17), its dashed line keyed by `Diagram.classLineKey`; `ASSOCIATION_CLASS_CYCLE` kept; `ASSOCIATION_CLASS_SPECIALIZED_END`. |
| Generalization | Solid line with a hollow triangle towards the general classifier (§9.2.4); the generalizations are acyclic (`no_cycles_in_generalization`) and a classifier specializes only a classifier of a compatible kind (`specialize_type`, §9.9.4.8): a class a class, an interface an interface. | `Generalization`, `UmlModel.inherits`; `INHERITANCE_CYCLE`, `INTERFACE_INHERITS_CLASS` kept, `CLASS_INHERITS_INTERFACE` (a class realizes an interface). |
| Interface realization | Dashed line with a hollow triangle from the class towards the interface (realization, §7.7.4), or the interface as a ball (lollipop) attached to the class by a solid line (§10.4.4). | `InterfaceRealization`, a `Realization` (the drawing unchanged, decided 2026-12-03), with `Generalization` a `Specialization` (overrides and implementations); `INTERFACE_REALIZATION_ENDS`; the lollipop is not drawn. |
| Dependency | Dashed line with an open arrow from the client towards the supplier, with an optional keyword and name (§7.7.4); the usage is «use», the abstraction «abstraction» or one of its stereotypes («Derive», «Refine», «Trace»), a usage may have a stereotype «Call», «Create», «Instantiate», «Send», «Responsibility» (standard profile, §22.3); a realization is a dashed line with a hollow triangle (§7.7.4). | `Dependency` and its kinds `Usage`, `Abstraction`, `Realization`, `Substitution`, with a `StandardStereotype`: its free label becomes a kind and a name (`Dependency.of`, `UmlModel.relabel`); a keyword of UML 1.4 that UML 2.5.1 no longer defines (e.g. «friend») is converted (below). |
| Nested classifier | A line with a circled plus (⊕) at the end of the enclosing class: the notation of the members of a package (§12.2.4), that a tool may also use for the nested classifiers of a class (§7.4.4). | `Nesting`, the line, an element of its own, that gives the nested classifier its owner, a class or an interface, only one (`NESTING_OWNER`), never itself (`NESTING_CYCLE`; decided by the maintainer, 2026-12-11). |
| Data type, primitive type | Rectangle with the keyword «dataType», or «primitive», its attributes and operations (§10.2.4). | `DataType`, `PrimitiveType`, held by the model, drawn by beta.5; a generalization joins classifiers of the same kind (`specialize_type`, `GENERALIZATION_KINDS`). |
| Signal and reception | Signal: rectangle with the keyword «signal» and its attributes, no operation (§10.3.4); reception of a class: `«signal» name (parameters)` in a compartment “receptions” below the operations (§10.3.4). | `Signal` (`SIGNAL_OPERATION`), `Reception`, a member of its `UmlClass`, drawn by beta.3, `«signal» + name (parameters)` as a constructor (D12), shown and hidden with the operations, naming its signal by its name until the signals are drawn (decided 2026-12-18); signals drawn by beta.5. |
| Active class | A vertical bar on each side of the rectangle (§11.4.4). | `UmlClass.isActive`, drawn by beta.5. |
| Port | A small square on the border of the class, `name : Type [multiplicity]`, `~Type` for a conjugated port (§11.3.4). | `Port` held by `UmlClass`, drawn by beta.5. |
| Qualifier | A small rectangle at the end of the association, holding the qualifier attributes (§11.5.4). | `Property.getQualifiers`, drawn by beta.4. |
| Generalization set | A label `{complete | incomplete, disjoint | overlapping}` near the generalizations of the set, with `:Powertype` (§9.7.4). | `GeneralizationSet` (`GENERALIZATION_SET`), drawn by beta.4. |
| Template and binding | Template: a dashed rectangle at the upper right corner with the parameters, `T`, `n : Integer = 10` (§7.3.4, §9.3.4); binding: a dashed arrow with the keyword «bind» and the substitutions `<T -> Book>` towards the template (§7.3.4). | `TemplateParameter` of a `Classifier`, `TemplateBinding` (`TEMPLATE_BINDING`), drawn by beta.5. |
| Comment and constraint | Comment: rectangle with the upper right corner bent, attached to its elements by dashed lines (§7.2.4); constraint: text in braces `{…}`, near its element, in a note symbol or on a dashed line between two elements (§7.6.4). | `Note` (`model.project`), `NoteFigure`: unchanged; a constraint between elements is a `Constraint` of the model (specification, constrained elements), drawn by beta.4. |

The class diagram of UML 2.5.1 is supported completely (decided by the maintainer, 2026-12-10): every modifier of a
property, of an operation and of a parameter, and the elements that Slyum does not draw yet (templates, §7.3 and §9.3;
active class, a vertical bar on each side, §11.4.4; qualifiers, §11.5.4; derived attributes and associations;
generalization sets and powertypes, §9.7; data types and primitive types, §10.2; signals and receptions, §10.3; ports,
§11.3; ownership of an end, the dot, §11.5.4; the crosses of the non-navigable ends, as an option of the diagram). No
notation of UML 1.4 is kept: Slyum follows UML 2.5.1. Each element gets its row in the table above before it is
implemented, following [`doc/uml-class-diagram-plan.md`](doc/uml-class-diagram-plan.md).

**Conversion of a UML 1.4 class diagram** (§2, rules for the domain), each correction listed to the user:

| UML 1.4 (Slyum 5.x) | UML 2.5.1 | Status |
|---------------------|-----------|--------|
| Multiplicity of an attribute | After its type, in brackets | Decided (plan, R2) |
| Dimensions of an array in a type (`int[]`, `Student[3]`) | Kept in the type for a primitive type, a type not shown in the diagram or an array of arrays; otherwise a multiplicity (`Student[]` → `Student [*]`, `Student[3]` → `Student [3]`) | Decided (2026-12-10) |
| Keyword of a dependency | Kind of dependency, or its name (table below) | Decided (plan, R2; table, 2026-12-10) |
| `{const}` | `{readOnly}` | Decided (2026-12-10) |
| Return type `void` | No return type, nothing after the parentheses (`+ print()`) | Decided (2026-12-10) |
| Constructor | Operation with the stereotype «Create», returning its class: `«Create» + Person (name : String) : Person` | Decided (2026-12-10; its text, 2026-12-11) |
| Abstract operation in *italics* | `{abstract}` | Decided (2026-12-10) |
| Interface name in *italics* | Upright, its operations without `{abstract}` | Decided (2026-12-11) |
| Composition whose whole has an upper bound above 1 | Shared aggregation, the multiplicities kept | Decided (2026-12-11) |
| Generalization making an end of the association of an association class specialize it | Left out | Decided (2026-12-11) |
| Classifier nested in several classifiers, or in itself | Its first nesting kept, the others left out | Decided (2026-12-11; plan, D16) |
| Association class and its association, two elements | One element; the name of the association dropped; a note attached to both keeps its first line | Decided (2026-12-11; plan, D17) |

The label of a dependency of Slyum 5.x is free: compared without its guillemets and without case, a keyword of UML 1.4
(Appendix A and §3.51.2 of its specification) gives the kind of the dependency in UML 2.5.1; any other text becomes the
name of the dependency, an empty label a dependency without keyword (decided by the maintainer, 2026-12-10):

| UML 1.4 | Metaclass in UML 1.4 | UML 2.5.1 |
|---------|----------------------|-----------|
| «use» | Usage | «use» (Usage, §7.7.4) |
| «call», «create», «instantiate», «send» | Usage | «Call», «Create», «Instantiate», «Send» (Usage, §22.3) |
| «derive», «refine», «trace» | Abstraction | «Derive», «Refine», «Trace» (Abstraction, §22.3) |
| «realize» | Abstraction | Realization: dashed line with a hollow triangle, without keyword (§7.7.4) |
| «access», «friend», «import» | Permission | Dependency named `access`, `friend`, `import` (no Permission in UML 2.5.1; «access» and «import» are imports of namespaces) |
| «bind» | Binding | Dependency named `bind` (a template binding in UML 2.5.1; Slyum has no template) |
| «instanceOf» | Dependency | Dependency named `instanceOf` (the classifier of an instance specification in UML 2.5.1) |
| «become», «copy» | Flow | Dependency named `become`, `copy` (no Flow in UML 2.5.1) |
| «document», «executable», «file», «library», «source», «table» | Abstraction | Dependency named by the keyword (stereotypes of artifacts in UML 2.5.1, none of a dependency) |

**Agent rules for the domain**:

- Never change the notation of an element without the maintainer: the diagrams are used to teach UML.
- Every rule of notation or of validation implemented in the code is covered by a test whose `@DisplayName` names it
  (e.g. `"Multiplicity: the lower bound cannot exceed the upper bound"`).
- The diagrams of a project share the elements of its model and its notes: copying and pasting between diagrams and
  duplicating a diagram show the **same elements**, never copies of them, so that the tree of the project does not
  change (decided by the maintainer, 2026-12-15).
- The notation (and the version of UML) is a property of each model of the project. Slyum follows the latest version
  of UML (decided by the maintainer, 2026-12-07): a diagram of an older version of UML is converted to the latest one
  when it is opened, without loss, the corrections made listed to the user, and it always opens, never blocked; each
  conversion is covered by tests with diagrams of the older version. A conversion from one notation to another (e.g.
  UML to Merise), if requested, is an explicit command that creates a new model, never an implicit change.
- Every other diagram or notation gets its table of rules in this section, citing its source, before it is
  implemented.

---

## 3. Architecture

The project is layered. The dependency direction is strictly **UI → persistence / application services → model**,
never the opposite.

- **Model, history, geometry, render, persistence and update** (`ch.heig.sipa.slyum.model`, `…history`,
  `…geometry`, `…render`, `…persistence`, `…update` and the other packages without `app` in them): pure Java,
  **no dependency on JavaFX, Swing or AWT**. They must stay usable and testable without any graphical toolkit.
- **User interface** (`ch.heig.sipa.slyum.app`): JavaFX only. **No Swing, no AWT** (`java.desktop` is not required by
  the module). Views are kept thin (FXML + controller); the presentation logic lives in testable classes that do not
  require a running toolkit whenever possible. **Every screen follows [`DESIGN.md`](DESIGN.md)** (native integration
  of each system, keyboard, accessibility, writing) and passes its review checklist; a rule of the guide that cannot
  be applied is reported to the maintainer and recorded in its last section.
- **Diagram**: the graphic components are drawn through the `Painter` interface, implemented on a JavaFX `Canvas` for
  the screen and by the exporters (SVG, EPS, PDF), so that an export looks exactly like the screen.
- **JPMS**: the application is a named module (`module-info.java`), required for `jlink` / `jpackage`. Export only
  the packages that need to be; `opens` only the packages that FXML must reflect on, and only to `javafx.fxml`.

**Agent rules for the JavaFX application**:

- Never block the JavaFX Application Thread: long operations (opening and saving a project, exports, update) run in a
  `javafx.concurrent.Task` / `Service` (or an `ExecutorService`), with progress reporting and cancellation when it can
  last.
- The windows that wait for the user (file choosers, `Alert.showAndWait`) go through `Dialogs` and its natives: the
  native file choosers are not available headless (Monocle), so the tests replace them.
- UI updates happen only on the JavaFX Application Thread (`Platform.runLater` or the `Task` properties).
- Use FXML + CSS for layouts and styling when a screen is not trivial; no inline styles scattered in Java code. The
  colours of the interface come from the style sheets; the colours of the diagram elements are data of the project.
- Every user-visible text comes from a `ResourceBundle` (see §12). No hard-coded labels.
- Prefer immutable objects (records, `final` fields, unmodifiable collections) for new code; prefer modern Java 25
  constructs: records, sealed interfaces, pattern matching for `switch`/`instanceof`, `var` only when the type is
  obvious.
- No reflection to access internals, no `sun.*` / `com.sun.*` internal APIs. `java.util.Observable` (deprecated) is
  replaced by listeners when a class is migrated.

---

## 4. Code quality gates

### 4.1 Checkstyle (mandatory, every change)

Checkstyle runs via `maven-checkstyle-plugin` against `slyum_java_checks.xml` at the root of the project (derived
from the GAPS configuration, Sun/Oracle based). The `check` goal is **bound to the `validate` phase** with
`failOnViolation=true` and `violationSeverity=warning`, so that every Maven build checks the code — main **and** test
sources.

**Agent action**: after any code change, run:
```bash
mvn checkstyle:check
```
The output must contain `You have 0 Checkstyle violations.` Fix every violation — do not suppress rules in the XML
configuration, do not add `@SuppressWarnings("checkstyle:...")` nor suppression comments, do not exclude files. If a
rule seems wrong, ask the human maintainer instead of disabling it.

### 4.2 Static analysis and SAST

The GitLab pipeline runs SAST (Semgrep), Secret Detection and SonarQube; GitHub runs CodeQL.

**Agent action**:
- Write code free of code smells, bugs, vulnerabilities and security hotspots as defined by the SonarQube Java rules
  and FindSecBugs.
- Prefer guard clauses (early returns) over deep nesting.
- Keep cyclomatic complexity low — extract helper methods when a method exceeds ~8 decision points.
- No raw types, no empty blocks, no unused code, no commented-out code.
- The model follows the metaclasses of UML 2.5.1 (§1): the rule S110 of SonarQube (inheritance tree too deep) is
  suppressed on `InterfaceRealization` and `Substitution` only, whose depth is the one of the specification
  (`@SuppressWarnings("java:S110")`, the reason in their Javadoc; decided by the maintainer, 2026-12-13, decision D20
  of [`doc/uml-class-diagram-plan.md`](doc/uml-class-diagram-plan.md)).

### 4.3 Jacoco test coverage — single source of truth

**Jacoco is the only reference for test coverage.** Figures reported by an IDE, by SonarQube, or estimated by the
agent itself are informative only. When they disagree, Jacoco wins.

`jacoco-maven-plugin` (a version supporting Java 25 class files, ≥ 0.8.14) generates the report on every test run and
its `check` goal **fails the build** if a counter (`INSTRUCTION`, `BRANCH`, `LINE`, `METHOD`, `CLASS`), measured on
the whole bundle, is below the property `jacoco.minimum.coverage` of `pom.xml`.

- The target is **100 %**; the minimum required by the maintainer is **80 %**.
- The legacy code inherited from the Swing version has almost no test: during the migration, the threshold is a
  **ratchet**. It is set to the coverage actually measured, rounded down to the percent, and it is **only ever
  raised** — at least to the measured level after any change that raises the coverage — until 80 %, then towards
  100 %.
- Never lower the threshold, never add `<excludes>`, never skip the check (`-Djacoco.skip=true`, `-DskipTests`,
  `-Dmaven.test.skip=true`) to make the build pass. **This applies to the JavaFX code as well**: the UI is tested too
  (see §6). Unreachable code must be removed, not excluded.
- A record pattern (`case Hit(int index)`) compiles into a test that is always true, a branch that no input reaches:
  prefer a type pattern (`case Hit hit`, then `hit.index()`), and suppress the rule of SonarQube that asks for the
  record pattern on the method (`@SuppressWarnings("java:S6878")`, decided by the maintainer, 2026-12-09).

**Agent action**:
- Every new or changed method needs tests.
- After writing tests, run `mvn clean verify`. The output must contain `All coverage checks have been met.` Inspect
  `target/site/jacoco/index.html` (or `jacoco.xml`) to locate the gaps.
- Run the build with a **JDK 25** (`JAVA_HOME`), the version used by the CI. A newer JDK may not be supported by
  Jacoco.

### 4.4 Quality gate before any commit (blocking)

**No commit is allowed while Checkstyle reports a violation, while a test fails, or while the Jacoco coverage is
below the threshold.** Right before creating any commit, even when explicitly asked to commit, and after the last
change of the code, the agent **must** run, with a JDK 25:

```bash
mvn clean verify
```

Then verify that:

1. Checkstyle reports `You have 0 Checkstyle violations.`;
2. all tests pass (`Tests run: …, Failures: 0, Errors: 0`);
3. the output contains `All coverage checks have been met.`;
4. the Javadoc is generated without warning (`verify` phase);
5. the build ends with `BUILD SUCCESS`.

If any condition is not met, or if a check did not run, **do not commit**. Report the problem, fix it, and run the
whole gate again. A result obtained before the last change does not count. Never bypass the gate: no
`git commit --no-verify`, no commit of source code without its tests, no commit "to fix the style or the coverage
later".

---

## 5. Security and privacy — non-negotiable

- Follow **OWASP** recommendations (Top 10, ASVS) for every piece of code handling input: opened projects, imported
  files, user input in forms, exported documents.
- **Content of the users**: a diagram may describe a confidential design. Never log the content of a project (names
  of classes, attributes, notes…), never send it over the network. Test fixtures and examples use fictitious
  diagrams only.
- **Offline application**: the application works without network access. The **only** network calls allowed are the
  check of the releases of the project on GitHub (at start-up, and on request from the Help menu: the latest release,
  or the feed of the releases for a pre-release) and the download of an installer (automatic update): HTTPS only, no
  data of the user sent, checksum of the installer verified, nothing shown at start-up when the network is
  unavailable. The MCP server talks through the standard input
  and output of its process only, never through a port. Opening a web page (project page, issues,
  help) is done by the browser of the system, on an explicit action of the user. Do not add telemetry, remote
  fonts/CSS or any other network call without the maintainer's approval.
- **File formats**:
  - **Legacy format** `.sly` (XML, described by [`doc/DescriptionFileXML.xsd`](doc/DescriptionFileXML.xsd)): read
    only, by a dedicated importer (`persistence.legacy`), for the files of every released version (§1); never written.
  - **Project format** (new, extension `.slyum`, decided by the maintainer, 2026-11-30): a ZIP archive holding a
    `project.xml` and, later, the resources of the project. Its format version 3 (beta.2, approved by the maintainer
    on 2026-12-12, plan of the class diagram §2.1) holds the project, its models — each in the namespace of its
    notation, `uml.xsd` for UML, its elements named after the metaclasses of UML 2.5.1 in their packages —, its notes
    and its diagrams — each with its type (`uml.class`, an unknown type rejected) and its model, nodes and edges naming
    their element —, described by `project.xsd`, which imports `uml.xsd`. The versions 1 and 2 (the alphas and
    beta.1) are read by `LegacyProjectReader` against `project-2.xsd` and converted, never written: they open after
    a warning, without copy, the changes of their model listed (decided by the maintainer, 2026-12-12). Once a
    version of the application is released — a pre-release included — every change of its schemas increments the
    format version and adds an explicit conversion of the older versions in the reader, covered by tests with files
    of every older version; a file of a newer version is rejected (`UNSUPPORTED_VERSION`) with a clear, localized
    message, never silently truncated. Accept only the expected entry names (no path traversal), cap the number and
    the uncompressed size of the entries; the schemas are given to the validator together, no schema read from an
    external location.
  - **Imported formats** (PowerDesigner, later): read only, by an importer per format, which creates a new project.
- **Files**: validate every opened file (size, encoding, format) and reject invalid content with a clear, localized
  error. Never execute or evaluate opened content. When XML is parsed, disable the external entities and the DTDs
  (XXE). Write the projects and the exports atomically (temporary file then move) to avoid corrupting user data.
- **No console output**: no `System.out` / `System.err` / `printStackTrace()`. Use `System.Logger` (or
  `java.util.logging`), never at a level that leaks the content of a project.
- Use `final` on every parameter, local variable, field and class that does not need to change or be extended.
- **Dependencies**: do not add a dependency without checking for known CVEs and its licence compatibility with the MIT
  licence. A new runtime dependency is listed in the window about the application. Review with
  `mvn dependency:tree` and `mvn versions:display-dependency-updates`. `versions_rules.xml` excludes pre-releases
  (alpha, beta, milestone, RC, early access, snapshot) and keeps JavaFX on its line 25 (decided by the maintainer,
  2026-12-01); respect it. The `maven-enforcer-plugin` bans `LATEST`, `RELEASE` and snapshot plugin
  versions.
- **Issues of GitHub**: the open issues of `github.com/HEIG-GAPS/slyum` are tracked by the plan (§9 of the plan); a
  change that fixes one cites its number in `changelog.md`.
- **Up-to-date dependencies**: before a merge request is marked ready, run
  `mvn versions:display-dependency-updates versions:display-plugin-updates versions:display-property-updates` and
  update every outdated dependency or plugin (pre-releases excluded).

---

## 6. Testing conventions

- **Framework**: JUnit Jupiter. Use `@Test`, `@ParameterizedTest`, `@BeforeEach`, `@DisplayName`, `@Tag`… — no JUnit
  4, no `org.junit.Assert`, no vintage engine.
- **Naming**: test classes mirror the source class with a `Test` suffix, in the same package.
- **Structure**: one logical behaviour per test method, with a descriptive `@DisplayName` in English.
- **Assertions**: JUnit Jupiter `assertEquals` / `assertThrows` / `assertTrue` / `assertFalse` / `assertAll`. No star
  imports.
- **No test is removed** unless the class or the method under test has been deleted. If a test fails, fix the
  production code; if a test must be dropped, explain why in the merge request.
- **Compatibility of the projects**: `src/test/resources` holds `.sly` files written by the released versions; every
  one of them is imported by a test, which checks its content and that saving it in the project format then opening
  it again gives the same diagram.
- **JavaFX tests**: UI code is tested with **TestFX** (`testfx-junit5`) in **headless** mode with **Monocle**
  (`org.testfx:openjfx-monocle`), so that it runs on CI runners without a display. Monocle must share the class loader
  of JavaFX: the tests run on the class path (`useModulePath=false`). Presentation logic is tested without the toolkit
  whenever possible. The tests never touch the settings or the files of the user: Surefire sets
  `ch.heig.sipa.slyum.dataFolder` to `target/test-data`.
- **Parallel execution**: tests must not share mutable state and must be safe to run in parallel (the legacy
  singletons are removed by the migration; until then, the tests that use them are isolated).
- **Localization**: assert localized messages in a locale-independent way, or set the locale explicitly in the test.
- **Coverage**: every `if`/`else`, `switch` case, `try`/`catch`, loop and code path must be exercised by at least one
  test.

---

## 7. Packaging and distribution

- Packaging is driven by Maven (`jlink` then `jpackage`, through Maven plugins or an `exec` of the JDK tools declared
  in `pom.xml`). No manual packaging steps.
- Targets (all of them are required):

  | Operating system | Architecture | Installer |
  |------------------|--------------|-----------|
  | macOS | aarch64, x64 | `.dmg` |
  | Windows | x64, aarch64 | `.msi` |
  | Linux | x64, aarch64 | `.deb` **and** `.rpm` |

- **Implementation**: `mvn -P installer clean verify` (profile `installer`, the OS profiles `installer-<os>-<arch>`
  set the JavaFX classifiers and the type of installer; options of `jpackage` in `src/packaging/*.args`, icons in
  `src/packaging/icons/`); the installer goes to `target/installer/dist/`. `jlink` of the JDK and JavaFX modules only;
  the JavaFX native libraries are unpacked into the `native` directory of the application and loaded through
  `java.library.path`, so that JavaFX never extracts them at run time. The entry point (`Launcher`) does not extend
  `javafx.application.Application`. The smoke test is `Launcher --smoke-test` (`SmokeTest`: import of a `.sly`
  file, save and opening in the project format, JavaFX toolkit, bundled font, drawing of the diagram on a canvas).
- **Installers on GitHub** (decided by the maintainer, 2026-12-04): `release.yml` builds them without the tests nor the
  coverage check (`-DskipTests -Djacoco.skip=true`), the only exception to §4.3: a tag reaches GitHub only after the
  tests of the GitLab pipeline (`github_sync` needs the job `test`). Checkstyle and the smoke test of the packaged
  application still run; the CI workflow of GitHub runs the whole quality gate on `master`.
- `jpackage` cannot cross-compile: each installer is built on a runner of the target OS, by
  `.github/workflows/release.yml` on a version tag. Use Maven profiles activated by OS and architecture for the
  platform-specific configuration. The application is built **once** (job `build`, the only one to download from
  Maven Central, so that the parallel jobs are not refused, HTTP 429); each runner gets its modules and the local
  repository of Maven, with the JavaFX of every platform, and runs the goals of the profile `installer` offline.
- **Name of the application** (decided by the maintainer, 2026-12-19, issue 129): the name of the application always
  contains its **major version**, `Slyum 6`, so that installing a major version never replaces the previous one: the
  `--name` of `jpackage` (`Slyum 6.app`, the folder of the installation, the menu Start), the Linux packages
  (`slyum6`), and the texts of the interface that name the application (`application.title`, the window title, the
  About box). The files of the installers keep the names given by `Target`; the data folder stays `Slyum`.
- The name of each installer is given by `Target` (update package): the automatic update downloads exactly that file
  and checks it against the `SHA256SUMS` of the release.
- The tags of the releases are named `slyum-<version>` (default of the `maven-release-plugin`), as for the releases
  of the Swing version, whose update check reads the version after `slyum-`.
- **Pre-releases** (decided by the maintainer, 2026-11-29): until 6.0.0, pre-releases are published on
  GitHub with the tags `slyum-X.Y.Z-alpha.N`, `slyum-X.Y.Z-beta.N` and `slyum-X.Y.Z-rc.N` (version of `pom.xml`
  `X.Y.Z-alpha.N`…, section `## [X.Y.Z-alpha.N] - date` of `changelog.md`): the release workflow publishes them as
  pre-releases of GitHub, with the installers named after the full version. The "latest release" of GitHub ignores
  them, so that neither the automatic update nor the update check of Slyum 5.x offers them to the users of a release.
  A pre-release looks for updates (decided by the maintainer, 2026-12-01): it reads the feed of the releases of
  GitHub (`releases.atom`) and is offered the newest pre-release or release newer than itself (`Version.prerelease`);
  only a development version (any other qualifier, `Version.development`) never looks for an update. Its notes say
  that it is a pre-release and that the `.sly` files it converts no longer open in Slyum 5.x.
- Code signing and notarization (macOS, Windows) use secrets stored in the CI variables only — never in the
  repository. Do not set them up without the maintainer.

---

## 8. Development workflow

### 8.1 Before writing code

1. Read `pom.xml` (dependencies, plugin configuration, version properties).
2. Read the Checkstyle configuration file.
3. Read the existing sources and tests related to the change.
4. Read the UML specification (§2) if the change touches the notation or the model.
5. Read `changelog.md` for recent changes, and the migration plan while the migration is not done.

### 8.2 Making changes

1. Implement the change.
2. Run `mvn compile` — it **must compile** (Checkstyle runs in `validate`).
3. Write / update the tests.
4. Run `mvn clean verify` — Checkstyle, tests and the Jacoco check **must pass** (see §4.4).
5. The Javadoc (private members included) is generated in the `verify` phase with `failOnWarnings=true`: a missing or
   malformed comment breaks the build.
6. Update `README.md` and `changelog.md` for any user-visible change (see §11), and the technical documentation of
   the wiki for any change of the architecture or of a format (see §12).

### 8.3 Commits and branches

- Do **not** commit or push unless explicitly asked.
- **Branches**: an agent commits directly on the main branch (`master`) only when it is in charge of running the
  release process, and then without forgetting to set the date of the release in `changelog.md`. In every other case,
  the work is done on a dedicated branch, merged into the main branch through a merge request on GitLab.
- Never commit while the quality gate of §4.4 fails.
- Never revert, overwrite or commit the maintainer's uncommitted work without being asked; commit only the files
  related to the requested change.
- Commit messages are in **English**, short, and describe what changed and why (e.g. "Add the multiplicity check",
  "Dependencies updated").
- Never commit build outputs (`target/`), IDE files (`.idea/`, `*.iml`) nor the projects of real users.

---

## 9. Code style

The style is enforced by Checkstyle (see §4.1). Key points:

- **Indentation**: 2 spaces, no tabs.
- **Braces**: K&R style, always present (even for one-line `if`/`for`).
- **Line length**: 120 characters maximum.
- **Section banners**: classes are organised with `// ****` banner comments (`Constants`, `Attributes`,
  `Construction & Initialization`, `Getters & Setters`, …). Keep new members in the matching section.
- **Imports**: no star imports, no unused imports.
- **Naming**: classes `PascalCase`; methods and fields `camelCase`; constants `UPPER_SNAKE_CASE`; packages lowercase.
  New interfaces are named without the legacy `I` prefix.
- **Javadoc**: see §11.

---

## 10. What NOT to do

| Action | Reason |
|--------|--------|
| Use another language than Java 25, or another build tool than Maven | Project constraint |
| Use Swing or AWT, or make the model, the persistence or the update depend on JavaFX | Breaks the layering, the core must be testable headless |
| Break the import of a `.sly` file of a released version, or write the `.sly` format | Compatibility of the projects (§1) |
| Change the UML notation without the maintainer | The diagrams are used to teach UML (§2) |
| Run a long operation on the JavaFX Application Thread | Frozen UI |
| Invent features not requested by the maintainer | The features are specified by the maintainer |
| Suppress, relax or skip Checkstyle | Quality gates are non-negotiable |
| Lower the Jacoco threshold, add exclusions or skip tests | The threshold is a ratchet, Jacoco is the single source of truth |
| Rely on IDE or Sonar coverage figures | Only Jacoco is authoritative |
| Commit while the quality gate fails | The gate is blocking (§4.4) |
| Use `System.out`, `System.err`, `printStackTrace()` | Use a logger |
| Log the content of a project or send it over the network | Confidentiality of the users |
| Add network access, telemetry or remote resources | The application is offline (§5) |
| Hard-code user-visible texts | Every text comes from a `ResourceBundle` |
| Design a screen against [`DESIGN.md`](DESIGN.md) | Native integration on every system |
| Add a key in only one resource bundle | `MissingResourceException` or untranslated text |
| Add a dependency without CVE and licence review | Supply-chain security |
| Store signing certificates or passwords in the repository | Secrets belong to the CI variables |
| Use reflection or internal JDK APIs | Breaks encapsulation and JPMS |

---

## 11. Documentation — always current

Stale documentation is a defect.

### 11.1 Class-level Javadoc

Every class, interface, record and enum — public or not — has a Javadoc block that describes:
- **what it does** and its role in the application;
- **the algorithm** it implements (e.g. the routing of a relation, the reading of a format);
- **preconditions and postconditions**;
- **thread safety** (immutable, confined to the JavaFX thread, not thread-safe…).

### 11.2 Method-level Javadoc

**Every** method — public, protected, package-private and **private** — has a complete Javadoc: a one-sentence
summary, `@param` for every parameter (role and constraints), `@return`, and `@throws` for every exception with its
triggering condition. For private methods, describe the algorithmic step, not just "helper for X". The Javadoc must
build without warnings.

### 11.3 README.md

`README.md` is the user and developer documentation, written in **English**. It must describe: the purpose of the
project, the requirements (JDK 25, Maven), how to build, test, run and package the application on each platform, the
features of the application, and the dependencies with their role and scope — **without** their versions, which
`pom.xml` alone holds. It is updated **in the same commit** as any change affecting the behaviour, the features or the
dependencies.

### 11.4 changelog.md

Every user-visible change gets an entry in `changelog.md`, under `## [Unreleased]` until the release: one bullet
`- **Name**: text`, its continuation lines indented by two spaces. The entries added or changed become the message of
the next commit published on GitHub (`github_sync`), its title made of their names: give each entry a short name, and
never a private path, a private host or an e-mail address. The section of a released version is the notes of its
release on GitHub (`release-notes.md`), shown by the offer of an update.

---

## 12. Language

- All code, identifiers, comments, Javadoc, commit messages, documentation (`README.md`, `changelog.md`, `DESIGN.md`, this
  file, the migration plan) and test names are written in **English**.
- The **technical documentation of the wiki** (submodule `wiki/`, the wiki of the project on GitLab) is written in
  **French**, precise and concise, with **Mermaid** diagrams wherever they help understanding; it is updated with the
  code it documents.
- The **user interface** is localized through `ResourceBundle` files (`ch/heig/sipa/slyum/app/messages*.properties`)
  in four languages, chosen from the language of the operating system (`Languages.resolve`):

  | Locale | Language | Notes |
  |--------|----------|-------|
  | `fr-CH` | Swiss French | |
  | `de-CH` | Swiss German | Swiss spelling, `ss` instead of `ß` |
  | `it-CH` | Swiss Italian | |
  | `en-GB` | British English | default bundle, for English and any other language |

  Every key exists in **every** bundle (Checkstyle `Translation` check). Load a bundle with `Languages.bundle` (the JDK
  otherwise falls back to the default locale of the system before the default bundle). The texts read through
  `MessageFormat` use the typographic apostrophe `’`, never `'`.
- The UML keywords and stereotypes («interface», «enumeration») are not translated.

---

## 13. Current state and migration plan

The repository does not yet comply with all the rules above: the application is migrated from Swing to JavaFX
following [`doc/javafx-migration-plan.md`](doc/javafx-migration-plan.md). Until the migration is done, an agent working
on the project must bring the code it touches into compliance and must **not** worsen the situation. The known gaps
are:

| Gap | Target |
|-----|--------|
| The sources of the Swing version remain in `legacy/` (not built), as a reference of the features of Slyum 5 | Removed once the migration is done |
| Coverage below 100 %: only `SystemPrinter` and `SystemPrinterJob`, the adapters of the printing of JavaFX, are not run by the tests (decided by the maintainer, 2026-12-09): `PrinterJob` exists only for a real printer, which would print, and its classes are final; their logic is in `Printing`, tested; the threshold is the coverage measured with them | A test printer, if JavaFX offers one |
| No installer for Windows on ARM: JavaFX publishes no `win-aarch64` artifact, the job is commented out in `.github/workflows/release.yml` (the other targets of §7 are built and smoke-tested since 6.0.0-alpha.3) | A decision of the maintainer: another JavaFX distribution, or the target dropped |
| Signing and notarization not set up | Decision of the maintainer |
| The main window, the tree and the properties panel are built in Java, not in FXML (their menus depend on the system) | FXML views for the forms and the dialogs that are not trivial |

The progress of the migration itself is tracked by the plan. Update this table when a gap is closed or discovered.

---

## 14. Available tooling

| Tool | Command / Plugin | Purpose |
|------|------------------|---------|
| Maven | `mvn` | Build, test, package |
| Checkstyle | `mvn checkstyle:check` (bound to `validate`) | Code style enforcement |
| JUnit Jupiter | `mvn test` | Unit and UI tests |
| Jacoco | bound to the test / verify phases (`report` + `check`) | Coverage report and gate |
| JavaFX | `org.openjfx:javafx-*` 25 | Desktop user interface |
| JavaFX Maven plugin | `mvn compile javafx:run` | Runs the application |
| TestFX + Monocle | test dependencies | Headless UI tests |
| jlink / jpackage | Maven plugins, per-OS profiles | Runtime image and native installers |
| Maven Enforcer | built into the lifecycle | Java / Maven / plugin versions |
| Versions Plugin | `mvn versions:display-dependency-updates` | Outdated dependencies (rules in `versions_rules.xml`) |
| Dependency Plugin | `mvn dependency:tree`, `mvn dependency:analyze` | Dependency review |
| GitLab SAST / Secret Detection | CI | Security scanning |

---

## 15. File layout

```
slyum/
├── AGENTS.md                       # This file
├── DESIGN.md                       # Design guide of the user interface (mandatory for every screen)
├── README.md                       # User and developer documentation
├── changelog.md                    # Release history
├── LICENSE                         # MIT licence
├── pom.xml                         # Maven project descriptor
├── slyum_java_checks.xml           # Checkstyle configuration
├── versions_rules.xml              # Ignored dependency versions (pre-releases)
├── .gitmodules                     # Declaration of the submodule wiki/ (private, never published)
├── .gitlab-ci.yml                  # GitLab CI/CD pipeline and publication on GitHub (private, never published)
├── maven.xml                       # Maven settings of the GitLab pipeline (private, never published)
├── .github/workflows/              # GitHub Actions (run on GitHub only): CI, CodeQL, dependency review, release
├── wiki/                           # Submodule: technical wiki of GitLab, in French (private, never published)
├── doc/
│   ├── javafx-migration-plan.md    # Plan of the migration from Swing to JavaFX
│   ├── DescriptionFileXML.xsd      # Schema of the .sly format
│   └── …                           # Historical documents of the project (specification, report, manuals)
└── src/
    ├── main/java/
    │   ├── module-info.java        # JPMS module ch.heig.sipa.slyum
    │   └── ch/heig/sipa/slyum/
    │       ├── model/              # Project and models per notation: project, uml, merise, mads, er (no JavaFX)
    │       ├── history/            # Undo / redo (no JavaFX)
    │       ├── geometry/           # Points, rectangles, colours (no JavaFX)
    │       ├── render/             # Drawing surface and exports SVG, EPS, PDF (no JavaFX)
    │       ├── persistence/        # Project format, importers (legacy .sly, PowerDesigner), settings (no JavaFX)
    │       ├── update/             # Automatic update from the releases on GitHub (no JavaFX)
    │       └── app/                # JavaFX application (Launcher, main window, diagram, panels, dialogs)
    ├── main/resources/             # FXML, CSS, ResourceBundles, icons, fonts of the diagrams
    ├── main/resources-filtered/    # Resources holding values of pom.xml (version of the application)
    ├── packaging/                  # Options of jpackage per OS (*.args) and icons of the installers
    ├── test/java/ch/heig/sipa/slyum/  # Tests, mirroring the main packages
    └── test/resources/             # Test fixtures (fictitious diagrams, .sly files of every released version)
```
