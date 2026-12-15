package ch.heig.sipa.slyum.persistence;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.DiagramType;
import ch.heig.sipa.slyum.model.project.EdgeLayout;
import ch.heig.sipa.slyum.model.project.MultiLayout;
import ch.heig.sipa.slyum.model.project.NodeLayout;
import ch.heig.sipa.slyum.model.project.Note;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.uml.AggregationKind;
import ch.heig.sipa.slyum.model.uml.Association;
import ch.heig.sipa.slyum.model.uml.AssociationClass;
import ch.heig.sipa.slyum.model.uml.Property;
import ch.heig.sipa.slyum.model.uml.Binary;
import ch.heig.sipa.slyum.model.uml.ClassDisplay;
import ch.heig.sipa.slyum.model.uml.UmlClass;
import ch.heig.sipa.slyum.model.uml.UmlModel;
import ch.heig.sipa.slyum.model.uml.Dependency;
import ch.heig.sipa.slyum.model.uml.Classifier;
import ch.heig.sipa.slyum.model.uml.ClassifierDisplay;
import ch.heig.sipa.slyum.model.uml.Enumeration;
import ch.heig.sipa.slyum.model.uml.EnumerationLiteral;
import ch.heig.sipa.slyum.model.uml.Nesting;
import ch.heig.sipa.slyum.model.uml.Interface;
import ch.heig.sipa.slyum.model.uml.Operation;
import ch.heig.sipa.slyum.model.uml.Multi;
import ch.heig.sipa.slyum.model.uml.Multiplicity;
import ch.heig.sipa.slyum.model.uml.Navigation;
import ch.heig.sipa.slyum.model.uml.Parameter;
import ch.heig.sipa.slyum.model.uml.ParametersView;
import ch.heig.sipa.slyum.model.uml.SimpleClassifier;
import ch.heig.sipa.slyum.model.uml.Specialization;
import ch.heig.sipa.slyum.model.uml.Type;
import ch.heig.sipa.slyum.model.uml.Element;
import ch.heig.sipa.slyum.model.uml.ViewEntity;
import ch.heig.sipa.slyum.persistence.legacy.Uml14Conversion;
import ch.heig.sipa.slyum.model.uml.Visibility;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Builds a {@link Project} from {@code project.xml} of the format versions 1 and 2, written by the alphas, already
 * checked against {@code project-2.xsd} by
 * {@link ProjectFormat}: the values have the expected form, only the references between the elements and the rules of
 * the model remain to be checked, by the model itself.
 *
 * <p>Each element of the model is added as it is read: the writer puts it after the elements it refers to.</p>
 *
 * <p><b>Identifiers of the notes</b>: the identifiers are unique in the project ({@link Project#nextId()}), while the
 * format version 2 numbered the notes apart from the elements; a note whose identifier is the one of an element gets
 * the next identifier above every identifier of the document, the same in every diagram ({@link #noteId}).</p>
 *
 * <p><b>Rules of UML 2.5.1</b> that the alphas did not check (§2.2 of AGENTS.md, decided by the maintainer on
 * 2026-12-11): the conversion of UML 1.4 into UML 2.5.1 ({@link Uml14Conversion}) makes
 * and lists them, an element left out leaving out its links in the diagrams.</p>
 *
 * <p>Stateless, safe for concurrent use.</p>
 */
@SuppressWarnings("java:S1162")
final class LegacyProjectReader {

  /** The identifier of the UML class diagram written by Slyum 6.0.0-alpha.1, read as {@code uml.class}. */
  private static final String ALPHA_CLASS_TYPE = "uml14.class";
  /** The number of ends of a binary association. */
  private static final int BINARY_ENDS = 2;
  /** The attribute holding the identifier of a classifier. */
  private static final String ENTITY = "entity";
  /** The attribute holding a visibility. */
  private static final String VISIBILITY = "visibility";
  /** The attribute holding the identifier of an element of the model shown or linked. */
  private static final String ELEMENT = "element";

  /** The format version of the document read. */
  private final int formatVersion;
  /** The last identifier given to a note whose identifier is missing (version 1) or used by an element. */
  private int freeNoteId;
  /** The identifiers of the notes read, by identifier in the document. */
  private final Map<Integer, Integer> noteIds = new HashMap<>();
  /** The project being built. */
  private final Project project;
  /** The model of the project. */
  private final UmlModel model;
  /** The identifiers of the elements left out, whose links in the diagrams are left out too. */
  private final Set<Integer> removed = new HashSet<>();
  /** The conversion of UML 1.4 into UML 2.5.1, which lists its changes. */
  private final Uml14Conversion conversion;
  /**
   * The association classes, by identifier of the association they were made of: an association class is one
   * element from the format version 3, the line of its association drawn under its identifier.
   */
  private final Map<Integer, Integer> merged = new HashMap<>();

  /**
   * Prepares the reading of a project.
   *
   * @param name the name of the project.
   * @param formatVersion the format version of the document.
   */
  private LegacyProjectReader(final String name, final int formatVersion) {
    this.formatVersion = formatVersion;
    project = new Project(name);
    model = project.getModel();
    conversion = new Uml14Conversion(model);
  }

  /**
   * Builds a project.
   *
   * @param root the root element {@code project}, valid, of the format version 1 or 2 ({@link ProjectFormat} chooses
   *             the reader by the version).
   *
   * @return the project, converted to UML 2.5.1, its format version and the changes of the conversion.
   *
   * @throws FileFormatException with {@link FormatError#NOT_A_PROJECT} if an element refers to a missing element or
   *                             breaks a rule of the model.
   */
  static ProjectFormat.Loaded read(final XmlNode root) throws FileFormatException {
    final LegacyProjectReader reader = new LegacyProjectReader(root.attributes().get("name"),
                                                               ProjectFormat.version(root));
    try {
      reader.project(root);
    } catch (final IllegalArgumentException | ClassCastException e) {
      throw new FileFormatException(FormatError.NOT_A_PROJECT, e);
    }
    return new ProjectFormat.Loaded(reader.project, reader.formatVersion, reader.conversion.notices());
  }

  /**
   * Reads the content of the project.
   *
   * @param root the root element.
   */
  private void project(final XmlNode root) {
    root.child("description").ifPresent(description -> project.setDescription(description.text()));
    root.attribute("authors").ifPresent(project::setAuthors);
    project.setTitleBlock(root.attribute("titleBlock").map(LegacyProjectReader::bool).orElse(true));
    final XmlNode display = root.child("display").orElseThrow();
    project.setDisplay(new ClassDisplay(ViewEntity.valueOf(attribute(display, "entities")),
                                        ParametersView.valueOf(attribute(display, "parameters")),
                                        bool(display, "enumValues"), bool(display, "types")));
    for (final XmlNode element : root.child("model").orElseThrow().children()) {
      add(element(element));
      if ("associationClass".equals(element.name())) {
        merge(element);
      }
    }
    conversion.arrays();
    freeNoteId = model.maxId();
    if (formatVersion >= ProjectFormat.NOTE_IDS) {
      for (final XmlNode diagram : root.children("diagram")) {
        diagram.children("note").forEach(note -> freeNoteId = Math.max(freeNoteId, integer(note, "id")));
      }
    }
    for (final XmlNode diagram : root.children("diagram")) {
      project.addDiagram(diagram(diagram));
    }
  }

  /**
   * Adds an element to the model, or leaves it out, with its links in the diagrams, if it breaks a rule that the
   * alphas did not check ({@link Uml14Conversion#add}).
   *
   * @param element the element read.
   *
   * @throws ch.heig.sipa.slyum.model.uml.ModelException if the element breaks another rule of the model.
   */
  private void add(final Element element) {
    if (!conversion.add(element)) {
      removed.add(element.getId());
    }
  }

  /**
   * Makes a class read from an association class of the format version 1 or 2 the association class of its
   * association, which leaves the model, merged into it ({@link UmlModel#attach}); the name of the association is
   * lost, the association class having one name.
   *
   * @param node the element {@code associationClass}, its class added to the model.
   */
  private void merge(final XmlNode node) {
    final int association = integer(node, "association");
    conversion.attach((UmlClass) find(integer(node, "id")), (Binary) find(association));
    merged.put(association, integer(node, "id"));
  }

  /**
   * Returns the key in a diagram of the line of an element of the format version 1 or 2: the line of an association
   * made an association class is drawn under the identifier of the association class, the dashed line of an
   * association class under its key ({@link Diagram#classLineKey}).
   *
   * @param id the identifier of the element in the document, of the model.
   *
   * @return the key of its line.
   */
  private int lineKey(final int id) {
    if (merged.containsKey(id)) {
      return merged.get(id);
    }
    return find(id) instanceof AssociationClass ? Diagram.classLineKey(id) : id;
  }

  /**
   * Reads an element of the model.
   *
   * @param node the element.
   *
   * @return the element of the model, not added yet.
   */
  private Element element(final XmlNode node) {
    final int id = integer(node, "id");
    return switch (node.name()) {
      case "class" -> members(new UmlClass(id, attribute(node, "name")), node);
      case "interface" -> members(new Interface(id, attribute(node, "name")), node);
      case "associationClass" -> members(new UmlClass(id, attribute(node, "name")), node);
      case "enumeration" -> enumeration(new Enumeration(id, attribute(node, "name")), node);
      case "binary" -> roles(binary(id, node), node);
      case "multi" -> roles(new Multi(id, node.children("role").stream()
                                              .map(role -> entity(integer(role, ENTITY))).toList()), node);
      case "inheritance" -> Specialization.between(id, (SimpleClassifier) entity(integer(node, "child")),
                                                   (SimpleClassifier) entity(integer(node, "parent")));
      case "innerClass" -> new Nesting(id, entity(integer(node, "child")), entity(integer(node, "parent")));
      default -> dependency(id, node);
    };
  }

  /**
   * Fills a classifier with its visibility, its abstract state and its members.
   *
   * @param entity the classifier.
   * @param node its element.
   * @param <T> the type of the classifier.
   *
   * @return the classifier.
   */
  private static <T extends SimpleClassifier> T members(final T entity, final XmlNode node) {
    entity.setVisibility(Visibility.valueOf(attribute(node, VISIBILITY)));
    entity.setAbstract(bool(node, "abstract"));
    for (final XmlNode child : node.children("attribute")) {
      final Property property = new Property(attribute(child, "name"), new Type(attribute(child, "type")));
      property.setVisibility(Visibility.valueOf(attribute(child, VISIBILITY)));
      property.setStatic(bool(child, "static"));
      property.setReadOnly(bool(child, "constant"));
      property.setDefaultValue(attribute(child, "default"));
      entity.addAttribute(property);
    }
    for (final XmlNode child : node.children("method")) {
      final Visibility visibility = Visibility.valueOf(attribute(child, VISIBILITY));
      final Operation operation = bool(child, "constructor")
                            ? Operation.constructor(attribute(child, "name"), visibility)
                            : new Operation(attribute(child, "name"), new Type(attribute(child, "returnType")),
                                         visibility);
      operation.setStatic(bool(child, "static"));
      operation.setAbstract(bool(child, "abstract"));
      operation.setParametersView(ParametersView.valueOf(attribute(child, "parameters")));
      operation.setParameters(child.children("parameter").stream()
                                .map(parameter -> new Parameter(attribute(parameter, "name"),
                                                                new Type(attribute(parameter, "type"))))
                                .toList());
      entity.addOperation(operation);
    }
    return entity;
  }

  /**
   * Fills an enumeration with its literals.
   *
   * @param enumeration the enumeration.
   * @param node its element.
   *
   * @return the enumeration.
   */
  private static Enumeration enumeration(final Enumeration enumeration, final XmlNode node) {
    node.children("literal").forEach(literal -> enumeration.addLiteral(new EnumerationLiteral(literal.text())));
    return enumeration;
  }

  /**
   * Creates a binary association.
   *
   * @param id the identifier.
   * @param node its element.
   *
   * @return the association, its roles not filled yet.
   */
  private Binary binary(final int id, final XmlNode node) {
    final List<XmlNode> roles = node.children("role");
    if (roles.size() != BINARY_ENDS) {
      throw new IllegalArgumentException("A binary association has two ends.");
    }
    final Binary binary = new Binary(id, AggregationKind.valueOf(attribute(node, "kind")),
                                     entity(integer(roles.get(0), ENTITY)), entity(integer(roles.get(1), ENTITY)));
    binary.setNavigation(Navigation.valueOf(attribute(node, "navigation")));
    return binary;
  }

  /**
   * Fills the name and the roles of an association; a composition whose whole (its first end) has an upper bound above
   * one becomes a shared aggregation (UML 2.5.1, {@code multiplicity_of_composite}).
   *
   * @param association the association.
   * @param node its element.
   *
   * @return the association.
   */
  private Association roles(final Association association, final XmlNode node) {
    association.setName(attribute(node, "name"));
    final List<XmlNode> roles = node.children("role");
    if (association instanceof Binary binary) {
      conversion.composition(binary, bound(roles.getFirst(), "upper"));
    }
    for (int index = 0; index < roles.size(); index++) {
      final XmlNode element = roles.get(index);
      final Property role = association.getMemberEnds().get(index);
      role.setName(attribute(element, "name"));
      role.setVisibility(Visibility.valueOf(attribute(element, VISIBILITY)));
      role.setMultiplicity(new Multiplicity(bound(element, "lower"), bound(element, "upper")));
    }
    return association;
  }

  /**
   * Creates a dependency: its label, free in the alphas, gives its kind and its name as the conversion of AGENTS.md
   * §2.2 says ({@link Dependency#of}); the writer writes it so, the keyword of the kind in guillemets.
   *
   * @param id the identifier.
   * @param node its element.
   *
   * @return the dependency of the kind of its label.
   */
  private Dependency dependency(final int id, final XmlNode node) {
    return conversion.dependency(id, entity(integer(node, "source")), entity(integer(node, "target")),
                                 attribute(node, "label"));
  }

  /**
   * Reads a diagram.
   *
   * @param node the element {@code diagram}.
   *
   * @return the diagram.
   */
  private Diagram diagram(final XmlNode node) {
    final Diagram diagram = new Diagram(attribute(node, "name"), type(node));
    node.attribute("version").ifPresent(diagram::setVersion);
    diagram.setOpen(bool(node, "open"));
    diagram.setGridSize(integer(node, "grid"));
    for (final XmlNode child : node.children("node")) {
      final int id = integer(child, ELEMENT);
      entity(id);
      diagram.putNode(id, new NodeLayout(bounds(child), color(child),
                                         new ClassifierDisplay(bool(child, "useDefault"), bool(child, "attributes"),
                                                           bool(child, "methods"),
                                                           ClassifierDisplay.EnumValues.valueOf(
                                                               attribute(child, "enumValues")))));
    }
    for (final XmlNode child : node.children("edge")) {
      final int id = integer(child, ELEMENT);
      if (removed.contains(id)) {
        continue;
      }
      diagram.putEdge(lineKey(id), route(child));
    }
    for (final XmlNode child : node.children("multi")) {
      final int id = integer(child, ELEMENT);
      final Multi multi = (Multi) find(id);
      final Map<Integer, EdgeLayout> lines = new LinkedHashMap<>();
      for (final XmlNode line : child.children("line")) {
        final Classifier classifier = entity(integer(line, ENTITY));
        if (!multi.involves(classifier)) {
          throw new IllegalArgumentException("A line of an n-ary association goes to one of its classifiers.");
        }
        lines.put(classifier.getId(), route(line));
      }
      diagram.putMulti(id, new MultiLayout(bounds(child), color(child), lines));
    }
    for (final XmlNode child : node.children("note")) {
      diagram.addNote(new Note(noteId(child), child.child("text").orElseThrow().text(), bounds(child), color(child),
                               child.children("link").stream()
                                    .filter(link -> !removed.contains(integer(link, ELEMENT)))
                                    .map(link -> new Note.Link(find(merged.getOrDefault(
                                        integer(link, ELEMENT), integer(link, ELEMENT))).getId(), route(link)))
                                    .toList()));
    }
    return diagram;
  }

  /**
   * Reads the identifier of a note: its attribute {@code id} from the format version {@value ProjectFormat#NOTE_IDS},
   * the copies of a note in several diagrams sharing it; in a document of version 1, where the notes belong to their
   * diagram, a new identifier, so that each note is a note of its own. The identifiers of the elements and of the
   * notes are unique in the project ({@link Project#nextId()}): a note whose identifier is the one of an element (the
   * format version 2 numbered them apart) gets the next identifier above every identifier of the document.
   *
   * @param node the element {@code note}.
   *
   * @return the identifier of the note in the project.
   *
   * @throws IllegalArgumentException if the identifier is missing from a document of version 2 or later.
   */
  private int noteId(final XmlNode node) {
    if (formatVersion < ProjectFormat.NOTE_IDS) {
      freeNoteId++;
      return freeNoteId;
    }
    return noteIds.computeIfAbsent(integer(node, "id"), this::projectNoteId);
  }

  /**
   * Gives a note of the document its identifier in the project.
   *
   * @param read the identifier of the note in the document.
   *
   * @return the identifier read, or a new identifier if an element has it.
   */
  private int projectNoteId(final int read) {
    if (model.find(read).isEmpty()) {
      return read;
    }
    freeNoteId++;
    return freeNoteId;
  }

  /**
   * Reads the type of a diagram: its attribute {@code type}, the identifier of a {@link DiagramType}; a diagram without
   * this attribute is of the type {@link DiagramType#DEFAULT}. The identifier {@code uml14.class}, written by Slyum
   * 6.0.0-alpha.1 before UML became a single notation, is read as {@link DiagramType#UML_CLASS}.
   *
   * @param node the element {@code diagram}.
   *
   * @return the type.
   *
   * @throws IllegalArgumentException if the identifier is not the one of a type known by this version.
   */
  private static DiagramType type(final XmlNode node) {
    return node.attribute("type")
               .map(id -> DiagramType.fromId(ALPHA_CLASS_TYPE.equals(id.strip()) ? DiagramType.UML_CLASS.id()
                                                                                  : id.strip())
                                     .orElseThrow(() -> new IllegalArgumentException("Unknown type of diagram.")))
               .orElse(DiagramType.DEFAULT);
  }

  /**
   * Reads the route and the labels of a link.
   *
   * @param node the element.
   *
   * @return the layout of the link.
   */
  private static EdgeLayout route(final XmlNode node) {
    return new EdgeLayout(color(node), node.children("point").stream()
                                           .map(point -> new Point(decimal(point, "x"), decimal(point, "y"))).toList(),
                          node.child("label").map(LegacyProjectReader::bounds).orElse(null),
                          node.children("role").stream().map(LegacyProjectReader::bounds).toList(),
                          node.children("multiplicity").stream().map(LegacyProjectReader::bounds).toList());
  }

  /**
   * Returns an element of the model.
   *
   * @param id its identifier.
   *
   * @return the element.
   *
   * @throws IllegalArgumentException if no element has this identifier.
   */
  private Element find(final int id) {
    return model.find(id).orElseThrow(() -> new IllegalArgumentException("Unknown element."));
  }

  /**
   * Returns a classifier of the model.
   *
   * @param id its identifier.
   *
   * @return the classifier.
   *
   * @throws IllegalArgumentException if no element has this identifier.
   * @throws ClassCastException if the element is not a classifier.
   */
  private Classifier entity(final int id) {
    return (Classifier) find(id);
  }

  /**
   * Returns an attribute required by the schema.
   *
   * @param node the element.
   * @param name the name of the attribute.
   *
   * @return its value.
   *
   * @throws IllegalArgumentException if the element has no such attribute (the schema requires it).
   */
  private static String attribute(final XmlNode node, final String name) {
    final String value = node.attributes().get(name);
    if (value == null) {
      throw new IllegalArgumentException("Missing attribute.");
    }
    return value;
  }

  /**
   * Returns a boolean attribute.
   *
   * @param node the element.
   * @param name the name of the attribute.
   *
   * @return its value ({@code true} or {@code 1} as true, as XML Schema).
   */
  private static boolean bool(final XmlNode node, final String name) {
    return bool(attribute(node, name));
  }

  /**
   * Returns the value of a boolean of XML Schema.
   *
   * @param text the text of the boolean.
   *
   * @return {@code true} for {@code true} or {@code 1}, whitespace around ignored, {@code false} otherwise.
   */
  private static boolean bool(final String text) {
    final String value = text.strip();
    return "true".equals(value) || "1".equals(value);
  }

  /**
   * Returns an integer attribute.
   *
   * @param node the element.
   * @param name the name of the attribute.
   *
   * @return its value.
   */
  private static int integer(final XmlNode node, final String name) {
    return Integer.parseInt(attribute(node, name).strip());
  }

  /**
   * Returns a decimal attribute.
   *
   * @param node the element.
   * @param name the name of the attribute.
   *
   * @return its value.
   */
  private static double decimal(final XmlNode node, final String name) {
    return Double.parseDouble(attribute(node, name).strip());
  }

  /**
   * Returns a bound of a multiplicity.
   *
   * @param node the element {@code role}.
   * @param name the name of the attribute.
   *
   * @return the bound, {@link Multiplicity#MANY} for {@code *}.
   */
  private static int bound(final XmlNode node, final String name) {
    final String value = attribute(node, name);
    return "*".equals(value) ? Multiplicity.MANY : Integer.parseInt(value);
  }

  /**
   * Returns the bounds held by the attributes of an element.
   *
   * @param node the element.
   *
   * @return the bounds.
   */
  private static Rectangle bounds(final XmlNode node) {
    return new Rectangle(decimal(node, "x"), decimal(node, "y"), decimal(node, "width"), decimal(node, "height"));
  }

  /**
   * Returns the colour held by an element.
   *
   * @param node the element.
   *
   * @return the colour.
   */
  private static Rgb color(final XmlNode node) {
    return Rgb.parse(attribute(node, "color"));
  }

}
