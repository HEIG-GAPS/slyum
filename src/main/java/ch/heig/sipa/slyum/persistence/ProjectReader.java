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
import ch.heig.sipa.slyum.model.uml.Attribute;
import ch.heig.sipa.slyum.model.uml.Binary;
import ch.heig.sipa.slyum.model.uml.ClassDisplay;
import ch.heig.sipa.slyum.model.uml.ClassEntity;
import ch.heig.sipa.slyum.model.uml.ClassModel;
import ch.heig.sipa.slyum.model.uml.Dependency;
import ch.heig.sipa.slyum.model.uml.Entity;
import ch.heig.sipa.slyum.model.uml.EntityDisplay;
import ch.heig.sipa.slyum.model.uml.EnumEntity;
import ch.heig.sipa.slyum.model.uml.EnumValue;
import ch.heig.sipa.slyum.model.uml.Inheritance;
import ch.heig.sipa.slyum.model.uml.InnerClass;
import ch.heig.sipa.slyum.model.uml.InterfaceEntity;
import ch.heig.sipa.slyum.model.uml.Method;
import ch.heig.sipa.slyum.model.uml.ModelException;
import ch.heig.sipa.slyum.model.uml.Multi;
import ch.heig.sipa.slyum.model.uml.Multiplicity;
import ch.heig.sipa.slyum.model.uml.Navigation;
import ch.heig.sipa.slyum.model.uml.Parameter;
import ch.heig.sipa.slyum.model.uml.ParametersView;
import ch.heig.sipa.slyum.model.uml.Role;
import ch.heig.sipa.slyum.model.uml.SimpleEntity;
import ch.heig.sipa.slyum.model.uml.Type;
import ch.heig.sipa.slyum.model.uml.UmlElement;
import ch.heig.sipa.slyum.model.uml.ValidationError;
import ch.heig.sipa.slyum.model.uml.ViewEntity;
import ch.heig.sipa.slyum.model.uml.Visibility;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Builds a {@link Project} from {@code project.xml}, already checked against {@code project.xsd} by
 * {@link ProjectFormat}: the values have the expected form, only the references between the elements and the rules of
 * the model remain to be checked, by the model itself.
 *
 * <p>Each element of the model is added as it is read: the writer puts it after the elements it refers to.</p>
 *
 * <p><b>Rules of UML 2.5.1</b> that the alphas did not check (§2.2 of AGENTS.md, decided by the maintainer on
 * 2026-12-11): a composition whose whole has an upper bound above one ({@code multiplicity_of_composite}) is read as a
 * shared aggregation; a generalization that makes an end of the association of an association class specialize it
 * ({@code cannot_be_defined}) is left out, with its links in the diagrams. The format version 3 will list these
 * corrections to the user.</p>
 *
 * <p>Stateless, safe for concurrent use.</p>
 */
@SuppressWarnings("java:S1162")
final class ProjectReader {

  /** The identifier of the UML class diagram written by Slyum 6.0.0-alpha.1, read as {@code uml.class}. */
  private static final String ALPHA_CLASS_TYPE = "uml14.class";
  /** The largest number of significant digits of a format version read as an {@code int}: a longer one is newer. */
  private static final int MAX_VERSION_DIGITS = 9;
  /** The sign and the leading zeros of a format version, which are not significant. */
  private static final Pattern VERSION_PREFIX = Pattern.compile("^\\+?0*");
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
  /** The number of notes without identifier read, in a document of version 1, whose identifiers are given in order. */
  private int unnamedNotes;
  /** The project being built. */
  private final Project project;
  /** The model of the project. */
  private final ClassModel model;
  /** The identifiers of the elements left out, whose links in the diagrams are left out too. */
  private final Set<Integer> removed = new HashSet<>();

  /**
   * Prepares the reading of a project.
   *
   * @param name the name of the project.
   * @param formatVersion the format version of the document.
   */
  private ProjectReader(final String name, final int formatVersion) {
    this.formatVersion = formatVersion;
    project = new Project(name);
    model = project.getModel();
  }

  /**
   * Builds a project.
   *
   * @param root the root element {@code project}, valid.
   *
   * @return the project.
   *
   * @throws FileFormatException with {@link FormatError#UNSUPPORTED_VERSION} if the format version is newer than the
   *                             one of this application, or {@link FormatError#NOT_A_PROJECT} if an element refers to
   *                             a missing element or breaks a rule of the model.
   */
  static Project read(final XmlNode root) throws FileFormatException {
    final String version = VERSION_PREFIX.matcher(root.attributes().get("formatVersion").strip()).replaceFirst("");
    if (version.length() > MAX_VERSION_DIGITS || Integer.parseInt(version) > ProjectFormat.FORMAT_VERSION) {
      throw new FileFormatException(FormatError.UNSUPPORTED_VERSION);
    }
    final ProjectReader reader = new ProjectReader(root.attributes().get("name"), Integer.parseInt(version));
    try {
      reader.project(root);
    } catch (final IllegalArgumentException | ClassCastException e) {
      throw new FileFormatException(FormatError.NOT_A_PROJECT, e);
    }
    return reader.project;
  }

  /**
   * Reads the content of the project.
   *
   * @param root the root element.
   */
  private void project(final XmlNode root) {
    root.child("description").ifPresent(description -> project.setDescription(description.text()));
    root.attribute("authors").ifPresent(project::setAuthors);
    project.setTitleBlock(root.attribute("titleBlock").map(ProjectReader::bool).orElse(true));
    final XmlNode display = root.child("display").orElseThrow();
    project.setDisplay(new ClassDisplay(ViewEntity.valueOf(attribute(display, "entities")),
                                        ParametersView.valueOf(attribute(display, "parameters")),
                                        bool(display, "enumValues"), bool(display, "types")));
    for (final XmlNode element : root.child("model").orElseThrow().children()) {
      add(element(element));
    }
    for (final XmlNode diagram : root.children("diagram")) {
      project.addDiagram(diagram(diagram));
    }
  }

  /**
   * Adds an element to the model, or leaves it out if it is a generalization that makes an end of the association of
   * an association class specialize it (UML 2.5.1, {@code cannot_be_defined}).
   *
   * @param element the element read.
   *
   * @throws ModelException if the element breaks another rule of the model.
   */
  private void add(final UmlElement element) {
    try {
      model.add(element);
    } catch (final ModelException e) {
      if (e.getError() != ValidationError.ASSOCIATION_CLASS_SPECIALIZED_END) {
        throw e;
      }
      removed.add(element.getId());
    }
  }

  /**
   * Reads an element of the model.
   *
   * @param node the element.
   *
   * @return the element of the model, not added yet.
   */
  private UmlElement element(final XmlNode node) {
    final int id = integer(node, "id");
    return switch (node.name()) {
      case "class" -> members(new ClassEntity(id, attribute(node, "name")), node);
      case "interface" -> members(new InterfaceEntity(id, attribute(node, "name")), node);
      case "associationClass" -> members(new AssociationClass(id, attribute(node, "name"),
                                                              (Binary) find(integer(node, "association"))), node);
      case "enumeration" -> enumeration(new EnumEntity(id, attribute(node, "name")), node);
      case "binary" -> roles(binary(id, node), node);
      case "multi" -> roles(new Multi(id, node.children("role").stream()
                                              .map(role -> entity(integer(role, ENTITY))).toList()), node);
      case "inheritance" -> new Inheritance(id, (SimpleEntity) entity(integer(node, "child")),
                                            (SimpleEntity) entity(integer(node, "parent")));
      case "innerClass" -> new InnerClass(id, entity(integer(node, "child")), entity(integer(node, "parent")));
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
  private static <T extends SimpleEntity> T members(final T entity, final XmlNode node) {
    entity.setVisibility(Visibility.valueOf(attribute(node, VISIBILITY)));
    entity.setAbstract(bool(node, "abstract"));
    for (final XmlNode child : node.children("attribute")) {
      final Attribute attribute = new Attribute(attribute(child, "name"), new Type(attribute(child, "type")));
      attribute.setVisibility(Visibility.valueOf(attribute(child, VISIBILITY)));
      attribute.setStatic(bool(child, "static"));
      attribute.setConstant(bool(child, "constant"));
      attribute.setDefaultValue(attribute(child, "default"));
      entity.addAttribute(attribute);
    }
    for (final XmlNode child : node.children("method")) {
      final Visibility visibility = Visibility.valueOf(attribute(child, VISIBILITY));
      final Method method = bool(child, "constructor")
                            ? Method.constructor(attribute(child, "name"), visibility)
                            : new Method(attribute(child, "name"), new Type(attribute(child, "returnType")),
                                         visibility);
      method.setStatic(bool(child, "static"));
      method.setAbstract(bool(child, "abstract"));
      method.setParametersView(ParametersView.valueOf(attribute(child, "parameters")));
      method.setParameters(child.children("parameter").stream()
                                .map(parameter -> new Parameter(attribute(parameter, "name"),
                                                                new Type(attribute(parameter, "type"))))
                                .toList());
      entity.addMethod(method);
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
  private static EnumEntity enumeration(final EnumEntity enumeration, final XmlNode node) {
    node.children("literal").forEach(literal -> enumeration.addValue(new EnumValue(literal.text())));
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
  private static Association roles(final Association association, final XmlNode node) {
    association.setName(attribute(node, "name"));
    final List<XmlNode> roles = node.children("role");
    if (association instanceof Binary binary && binary.getKind() == AggregationKind.COMPOSITION
        && bound(roles.getFirst(), "upper") > 1) {
      binary.setKind(AggregationKind.AGGREGATION);
    }
    for (int index = 0; index < roles.size(); index++) {
      final XmlNode element = roles.get(index);
      final Role role = association.getRoles().get(index);
      role.setName(attribute(element, "name"));
      role.setVisibility(Visibility.valueOf(attribute(element, VISIBILITY)));
      role.setMultiplicity(new Multiplicity(bound(element, "lower"), bound(element, "upper")));
    }
    return association;
  }

  /**
   * Creates a dependency.
   *
   * @param id the identifier.
   * @param node its element.
   *
   * @return the dependency.
   */
  private Dependency dependency(final int id, final XmlNode node) {
    final Dependency dependency = new Dependency(id, entity(integer(node, "source")), entity(integer(node, "target")));
    dependency.setLabel(attribute(node, "label"));
    return dependency;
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
                                         new EntityDisplay(bool(child, "useDefault"), bool(child, "attributes"),
                                                           bool(child, "methods"),
                                                           EntityDisplay.EnumValues.valueOf(
                                                               attribute(child, "enumValues")))));
    }
    for (final XmlNode child : node.children("edge")) {
      final int id = integer(child, ELEMENT);
      if (removed.contains(id)) {
        continue;
      }
      find(id);
      diagram.putEdge(id, route(child));
    }
    for (final XmlNode child : node.children("multi")) {
      final int id = integer(child, ELEMENT);
      final Multi multi = (Multi) find(id);
      final Map<Integer, EdgeLayout> lines = new LinkedHashMap<>();
      for (final XmlNode line : child.children("line")) {
        final Entity entity = entity(integer(line, ENTITY));
        if (!multi.involves(entity)) {
          throw new IllegalArgumentException("A line of an n-ary association goes to one of its classifiers.");
        }
        lines.put(entity.getId(), route(line));
      }
      diagram.putMulti(id, new MultiLayout(bounds(child), color(child), lines));
    }
    for (final XmlNode child : node.children("note")) {
      diagram.addNote(new Note(noteId(child), child.child("text").orElseThrow().text(), bounds(child), color(child),
                               child.children("link").stream()
                                    .filter(link -> !removed.contains(integer(link, ELEMENT)))
                                    .map(link -> new Note.Link(find(integer(link, ELEMENT)).getId(), route(link)))
                                    .toList()));
    }
    return diagram;
  }

  /**
   * Reads the identifier of a note: its attribute {@code id} from the format version {@value ProjectFormat#NOTE_IDS};
   * in a document of version 1, where the notes belong to their diagram, the next number from 1, so that each note
   * is a note of its own.
   *
   * @param node the element {@code note}.
   *
   * @return the identifier.
   *
   * @throws IllegalArgumentException if the identifier is missing from a document of version 2 or later.
   */
  private int noteId(final XmlNode node) {
    if (formatVersion < ProjectFormat.NOTE_IDS) {
      unnamedNotes++;
      return unnamedNotes;
    }
    return integer(node, "id");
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
                          node.child("label").map(ProjectReader::bounds).orElse(null),
                          node.children("role").stream().map(ProjectReader::bounds).toList(),
                          node.children("multiplicity").stream().map(ProjectReader::bounds).toList());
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
  private UmlElement find(final int id) {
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
  private Entity entity(final int id) {
    return (Entity) find(id);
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
    return ProjectWriter.MANY.equals(value) ? Multiplicity.MANY : Integer.parseInt(value);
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
