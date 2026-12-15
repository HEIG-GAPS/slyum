package ch.heig.sipa.slyum.persistence.legacy;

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
import ch.heig.sipa.slyum.model.uml.ModelException;
import ch.heig.sipa.slyum.model.uml.Multi;
import ch.heig.sipa.slyum.model.uml.Multiplicity;
import ch.heig.sipa.slyum.model.uml.Names;
import ch.heig.sipa.slyum.model.uml.Navigation;
import ch.heig.sipa.slyum.model.uml.Parameter;
import ch.heig.sipa.slyum.model.uml.ParametersView;
import ch.heig.sipa.slyum.model.uml.SimpleClassifier;
import ch.heig.sipa.slyum.model.uml.Specialization;
import ch.heig.sipa.slyum.model.uml.Type;
import ch.heig.sipa.slyum.model.uml.Element;
import ch.heig.sipa.slyum.model.uml.ViewEntity;
import ch.heig.sipa.slyum.model.uml.Visibility;
import ch.heig.sipa.slyum.persistence.FileFormatException;
import ch.heig.sipa.slyum.persistence.FormatError;
import ch.heig.sipa.slyum.persistence.XmlNode;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * The import of the projects of Slyum 1.x to 5.x ({@code .sly} files) into a {@link Project} (AGENTS.md §1, §5): the
 * format is read only, never written.
 *
 * <p><b>Format</b>: an XML document (ISO-8859-15) whose root {@code classDiagram} holds {@code diagramElements} (the
 * classifiers {@code entity}, the {@code association}s, {@code inheritance}s and {@code dependency}s, identified by
 * their {@code id}) then one {@code umlView} per view (the places of the classifiers {@code componentView}, of the
 * relations {@code relationView}, of the n-ary associations {@code multiView}, and the {@code note}s), as described by
 * {@code doc/DescriptionFileXML.xsd} and read by the {@code XMLParser} of Slyum 5.x.</p>
 *
 * <p><b>Algorithm</b>, in the order of Slyum 5.x: the classes, interfaces and enumerations with their members; the
 * binary and n-ary associations whose ends exist; the association classes, attached to their association; the
 * associations left (an end being an association class); the generalizations and inner classes; the dependencies;
 * then each view becomes a UML class diagram ({@link DiagramType#UML_CLASS}). A name that is not valid is
 * corrected ({@link Names#sanitize(String)}), a type that is not valid replaced, an element that refers to a missing
 * element left out; the conversion of UML 1.4 into UML 2.5.1 ({@link Uml14Conversion}) makes and lists the changes
 * that UML 2.5.1 asks; each correction is reported by a {@link Notice}. A file without view gets a class diagram
 * showing every classifier on a grid.</p>
 *
 * <p>Stateless, safe for concurrent use: each import works on its own objects.</p>
 */
@SuppressWarnings("java:S1162")
public final class SlyImporter {

  /** The largest file accepted, in bytes (32 MiB; the largest known files are about 300 KiB). */
  public static final long MAX_SIZE = 32L << 20;
  /** The root element of the files. */
  private static final String ROOT = "classDiagram";
  /** The name of a classifier whose name cannot be corrected. */
  private static final String UNNAMED = "Unnamed";
  /** The type replacing a type that cannot be corrected. */
  private static final Type FALLBACK_TYPE = Type.VOID;
  /** A sequence of ASCII white spaces: space, tabulation, line feed, vertical tabulation, form feed, return. */
  private static final Pattern SPACES = Pattern.compile("[ \\t\\n\\x0B\\f\\r]+");
  /** The width of a classifier placed on the grid of a file without view. */
  private static final double GRID_WIDTH = 150;
  /** The height of a classifier placed on the grid of a file without view. */
  private static final double GRID_HEIGHT = 60;
  /** The space between the classifiers placed on the grid of a file without view. */
  private static final double GRID_GAP = 50;
  /** The number of classifiers per row on the grid of a file without view. */
  private static final int GRID_COLUMNS = 5;
  /** The attribute of a view holding the identifier of the relation or of the classifier it shows. */
  private static final String RELATION_ID = "relationId";
  /** The smallest number of points of a route kept: a single point leaves the routing to the diagram. */
  private static final int MIN_ROUTE_POINTS = 2;
  /** The colour of a node or a link without colour in the file: the default colour of Slyum 5.x. */
  private static final Rgb DEFAULT_COLOR = Rgb.fromArgb(-1);
  /** The default colour of the links of Slyum 5.x. */
  private static final Rgb DEFAULT_LINK_COLOR = Rgb.of(0x40, 0x40, 0x40);

  /** The project being built. */
  private final Project project;
  /** The model of the project. */
  private final UmlModel model;
  /** The corrections of the import reported: the names, the types and the elements left out. */
  private final List<Notice> notices = new ArrayList<>();
  /** The conversion of UML 1.4 into UML 2.5.1, which lists its own changes. */
  private final Uml14Conversion conversion;
  /**
   * The association classes, by identifier of the association they were made of: an association class is one
   * element in Slyum 6, the line of its association drawn under its identifier.
   */
  private final Map<Integer, Integer> merged = new LinkedHashMap<>();
  /** The name of the first diagram when the file does not name it. */
  private final String defaultDiagramName;

  /**
   * The result of an import: the project and the corrections made.
   *
   * @param project the project, not saved yet.
   * @param notices the corrections, in the order they were made; empty if the file was imported as is.
   */
  public record Result(Project project, List<Notice> notices) {

    /**
     * Copies the corrections.
     *
     * @param project the project.
     * @param notices the corrections.
     */
    public Result {
      notices = List.copyOf(notices);
    }

  }

  /**
   * Prepares an import.
   *
   * @param projectName the name of the project when the file does not name it.
   * @param defaultDiagramName the name of a diagram when the file does not name it.
   */
  private SlyImporter(final String projectName, final String defaultDiagramName) {
    this.project = new Project(projectName);
    this.model = project.getModel();
    this.conversion = new Uml14Conversion(model);
    this.defaultDiagramName = defaultDiagramName;
  }

  /**
   * Imports a file.
   *
   * @param file the {@code .sly} file.
   * @param defaultDiagramName the name of a diagram when the file does not name it, in the language of the user.
   *
   * @return the project and the corrections; the project is named after the file when the file does not name it.
   *
   * @throws FileFormatException if the file is too large, not well formed or not a file of Slyum.
   * @throws IOException if the file cannot be read.
   */
  public static Result read(final Path file, final String defaultDiagramName) throws IOException {
    if (Files.size(file) > MAX_SIZE) {
      throw new FileFormatException(FormatError.TOO_LARGE);
    }
    final String fileName = file.getFileName().toString();
    final int dot = fileName.lastIndexOf('.');
    try (InputStream in = Files.newInputStream(file)) {
      return read(in, dot > 0 ? fileName.substring(0, dot) : fileName, defaultDiagramName);
    }
  }

  /**
   * Imports a document.
   *
   * @param in the document; it is not closed.
   * @param projectName the name of the project when the file does not name it.
   * @param defaultDiagramName the name of a diagram when the file does not name it, in the language of the user.
   *
   * @return the project and the corrections.
   *
   * @throws FileFormatException if the document is too large, not well formed or not a file of Slyum.
   * @throws IOException if the document cannot be read.
   */
  public static Result read(final InputStream in, final String projectName, final String defaultDiagramName)
      throws IOException {
    final XmlNode root = XmlNode.read(in, MAX_SIZE);
    if (!ROOT.equals(root.name())) {
      throw new FileFormatException(FormatError.NOT_A_PROJECT);
    }
    final SlyImporter importer = new SlyImporter(projectName, defaultDiagramName);
    try {
      importer.importProject(root);
    } catch (final IllegalArgumentException e) {
      throw new FileFormatException(FormatError.NOT_A_PROJECT, e);
    }
    final List<Notice> notices = new ArrayList<>(importer.notices);
    notices.addAll(importer.conversion.notices());
    return new Result(importer.project, notices);
  }

  // *******************************************************************************************************************
  // Project and model
  // *******************************************************************************************************************

  /**
   * Imports the whole document.
   *
   * @param root the root element {@code classDiagram}.
   */
  private void importProject(final XmlNode root) {
    final XmlNode elements = root.child("diagramElements").orElse(root);
    final String name = elements.attribute("name").filter(text -> !text.isBlank())
                                .or(() -> root.attribute("name").filter(text -> !text.isBlank()))
                                .orElse(project.getName());
    project.setName(name);
    project.setDescription(elements.attribute("informations").orElse(""));
    project.setDisplay(display(elements));
    final List<XmlNode> entities = elements.children("entity");
    entities.stream().filter(node -> !isAssociationClass(node)).forEach(this::importEntity);
    final List<XmlNode> associations = new ArrayList<>(elements.children("association"));
    associations.removeIf(this::importAssociation);
    entities.stream().filter(SlyImporter::isAssociationClass).forEach(this::importAssociationClass);
    associations.removeIf(this::importAssociation);
    associations.forEach(node -> skip(id(node)));
    elements.children("inheritance").forEach(this::importInheritance);
    elements.children("dependency").forEach(this::importDependency);
    conversion.arrays();
    final List<XmlNode> views = root.children("umlView");
    if (views.isEmpty()) {
      createLayout();
    } else {
      views.forEach(this::importView);
    }
  }

  /**
   * Reads the display of the project.
   *
   * @param elements the element {@code diagramElements}.
   *
   * @return the display, the default for every value missing or unknown.
   */
  private static ClassDisplay display(final XmlNode elements) {
    final ClassDisplay defaults = ClassDisplay.DEFAULT;
    ParametersView parameters = constant(elements, "defaultViewMethods", ParametersView.class)
        .orElse(defaults.parameters());
    if (parameters == ParametersView.DEFAULT) {
      parameters = defaults.parameters();
    }
    return new ClassDisplay(constant(elements, "defaultViewEntities", ViewEntity.class)
                                .orElse(defaults.entities()), parameters,
                            bool(elements, "defaultViewEnum", defaults.enumValues()),
                            bool(elements, "defaultVisibleTypes", defaults.types()));
  }

  /**
   * Tells whether an element {@code entity} is an association class.
   *
   * @param node the element.
   *
   * @return {@code true} for the type {@code ASSOCIATION_CLASS}.
   */
  private static boolean isAssociationClass(final XmlNode node) {
    return "ASSOCIATION_CLASS".equals(node.attribute("entityType").orElse(""));
  }

  /**
   * Imports a class, an interface or an enumeration, with its members.
   *
   * @param node the element {@code entity}.
   */
  private void importEntity(final XmlNode node) {
    final int id = id(node);
    final String name = name(node.attribute("name").orElse(""));
    final Classifier classifier = switch (node.attribute("entityType").orElse("CLASS")) {
      case "INTERFACE" -> new Interface(id, name);
      case "ENUM" -> new Enumeration(id, name);
      default -> new UmlClass(id, name);
    };
    fill(classifier, node);
    model.add(classifier);
  }

  /**
   * Imports an association class: a class merged with its association, one element in Slyum 6 whose association has
   * its identifier (decided by the maintainer on 2026-12-11), or a class if the association is missing (as Slyum
   * 5.x); a name of the association is lost, the association class having one name.
   *
   * @param node the element {@code entity}.
   */
  private void importAssociationClass(final XmlNode node) {
    final int id = id(node);
    final String name = name(node.attribute("name").orElse(""));
    final Optional<Element> association = node.child("associationClassID").map(XmlNode::text)
                                                 .map(Integer::parseInt).flatMap(model::find);
    final UmlClass umlClass = new UmlClass(id, name);
    fill(umlClass, node);
    model.add(umlClass);
    // The associations of the first pass never have an association class as an end: the association class is valid.
    association.filter(Binary.class::isInstance).map(Binary.class::cast).ifPresent(binary -> {
      conversion.attach(umlClass, binary);
      merged.put(binary.getId(), id);
    });
  }

  /**
   * Returns the key in a diagram of the line of an element of Slyum 5.x: the line of an association made an
   * association class is drawn under the identifier of the association class; the dashed line of an association class
   * under its key ({@link Diagram#classLineKey}).
   *
   * @param id the identifier of the element in the file.
   *
   * @return the key of its line.
   */
  private int lineKey(final int id) {
    if (merged.containsKey(id)) {
      return merged.get(id);
    }
    return model.find(id).filter(AssociationClass.class::isInstance).isPresent() ? Diagram.classLineKey(id) : id;
  }

  /**
   * Fills a classifier with its visibility, its abstract state and its members.
   *
   * @param classifier the classifier, not in the model.
   * @param node the element {@code entity}.
   */
  private void fill(final Classifier classifier, final XmlNode node) {
    if (classifier instanceof Enumeration enumeration) {
      node.children("EnumValue").forEach(value -> enumeration.addLiteral(new EnumerationLiteral(name(value.text()))));
      return;
    }
    final SimpleClassifier simple = (SimpleClassifier) classifier;
    simple.setVisibility(visibility(node, Visibility.PUBLIC));
    simple.setAbstract(bool(node, "isAbstract", false));
    node.children("attribute").forEach(attribute -> simple.addAttribute(attribute(attribute)));
    node.children("method").forEach(method -> simple.addOperation(method(method, simple.isAbstract())));
  }

  /**
   * Reads an attribute.
   *
   * @param node the element {@code attribute}.
   *
   * @return the attribute.
   */
  private Property attribute(final XmlNode node) {
    final Property property = new Property(name(node.attribute("name").orElse("")),
                                              type(node.attribute("type").orElse("")));
    property.setVisibility(visibility(node, Visibility.PRIVATE));
    property.setStatic(bool(node, "isStatic", false));
    property.setReadOnly(bool(node, "const", false));
    property.setDefaultValue(node.attribute("defaultValue").orElse(""));
    return property;
  }

  /**
   * Reads an operation.
   *
   * @param node the element {@code method}.
   * @param abstractEntity {@code true} if its classifier is abstract: only then can the operation be abstract.
   *
   * @return the operation.
   */
  private Operation method(final XmlNode node, final boolean abstractEntity) {
    final String name = name(node.attribute("name").orElse(""));
    final Visibility visibility = visibility(node, Visibility.PUBLIC);
    final Operation operation = bool(node, "is-constructor", false)
                          ? Operation.constructor(name, visibility)
                          : new Operation(name, type(node.attribute("returnType").orElse("void")), visibility);
    operation.setStatic(bool(node, "isStatic", false));
    if (abstractEntity) {
      operation.setAbstract(bool(node, "isAbstract", false));
    }
    operation.setParametersView(constant(node, "view", ParametersView.class).orElse(ParametersView.DEFAULT));
    operation.setParameters(node.children("variable").stream()
                             .map(variable -> new Parameter(name(variable.attribute("name").orElse("")),
                                                            type(variable.attribute("type").orElse(""))))
                             .toList());
    return operation;
  }

  /**
   * Imports an association whose ends are in the model.
   *
   * @param node the element {@code association}.
   *
   * @return {@code true} if the association is imported, {@code false} if an end is missing (yet).
   */
  private boolean importAssociation(final XmlNode node) {
    final List<XmlNode> roles = node.children("role");
    final List<Classifier> entities = new ArrayList<>();
    for (final XmlNode role : roles) {
      final Optional<Element> entity = model.find(Integer.parseInt(role.attribute("componentId").orElse("-1")));
      if (entity.isEmpty() || !(entity.get() instanceof Classifier)) {
        return false;
      }
      entities.add((Classifier) entity.get());
    }
    final int id = id(node);
    try {
      final var association = "MULTI".equals(node.attribute("aggregation").orElse("")) || entities.size() > 2
                              ? new Multi(id, entities) : binary(node, id, entities);
      association.setName(node.attribute("name").orElse(""));
      if (association instanceof Binary binary) {
        conversion.composition(binary, roles.getFirst().child("multiplicity")
                                            .map(multiplicity -> integer(multiplicity, "max", 1)).orElse(1));
      }
      for (int index = 0; index < roles.size(); index++) {
        role(association.getMemberEnds().get(index), roles.get(index));
      }
      model.add(association);
    } catch (ModelException | IndexOutOfBoundsException _) {
      skip(id);
    }
    return true;
  }

  /**
   * Creates a binary association.
   *
   * @param node the element {@code association}.
   * @param id the identifier.
   * @param entities the classifiers of the ends, two.
   *
   * @return the association.
   *
   * @throws IndexOutOfBoundsException if fewer than two ends are given.
   */
  private static Binary binary(final XmlNode node, final int id, final List<Classifier> entities) {
    final AggregationKind kind = switch (node.attribute("aggregation").orElse("NONE")) {
      case "AGGREGATE" -> AggregationKind.AGGREGATION;
      case "COMPOSE" -> AggregationKind.COMPOSITION;
      default -> AggregationKind.NONE;
    };
    final Binary binary = new Binary(id, kind, entities.get(0), entities.get(1));
    binary.setNavigation(navigation(node.attribute("direction").orElse("")));
    return binary;
  }

  /**
   * Reads the navigability of an association: a constant of {@link Navigation}, or a boolean in the oldest files
   * ({@code true}: from the first end to the second).
   *
   * @param text the value of the attribute {@code direction}.
   *
   * @return the navigability.
   */
  private static Navigation navigation(final String text) {
    return constant(text, Navigation.class)
        .orElse(Boolean.parseBoolean(text) ? Navigation.FIRST_TO_SECOND : Navigation.BIDIRECTIONAL);
  }

  /**
   * Fills a role with its name, its visibility and its multiplicity.
   *
   * @param role the role.
   * @param node the element {@code role}.
   */
  private void role(final Property role, final XmlNode node) {
    final String name = node.attribute("name").orElse("");
    role.setName(name.isBlank() ? "" : name(name));
    role.setVisibility(visibility(node, Visibility.PRIVATE));
    node.child("multiplicity").ifPresent(multiplicity -> {
      try {
        role.setMultiplicity(new Multiplicity(integer(multiplicity, "min", 1), integer(multiplicity, "max", 1)));
      } catch (ModelException _) {
        notices.add(new Notice(Notice.Kind.ELEMENT_SKIPPED, String.valueOf(id(node.attributes(), "componentId"))));
      }
    });
  }

  /**
   * Imports a generalization, or an inner class.
   *
   * @param node the element {@code inheritance}.
   */
  private void importInheritance(final XmlNode node) {
    final int id = id(node);
    final Optional<Classifier> child = entity(node, "child");
    final Optional<Classifier> parent = entity(node, "parent");
    if (child.isEmpty() || parent.isEmpty()) {
      skip(id);
      return;
    }
    try {
      if (bool(node, "innerClass", false)) {
        conversion.add(new Nesting(id, child.get(), parent.get()));
      } else if (child.get() instanceof SimpleClassifier specialized
                 && parent.get() instanceof SimpleClassifier general) {
        conversion.add(Specialization.between(id, specialized, general));
      } else {
        skip(id);
      }
    } catch (ModelException _) {
      skip(id);
    }
  }

  /**
   * Imports a dependency: its label, free in Slyum 5.x, gives its kind and its name as the conversion of AGENTS.md
   * §2.2 says ({@link Dependency#of}): a keyword of UML 1.4 that UML 2.5.1 keeps gives the kind, any other text the
   * name.
   *
   * @param node the element {@code dependency}.
   */
  private void importDependency(final XmlNode node) {
    final int id = id(node);
    final Optional<Classifier> source = entity(node, "source");
    final Optional<Classifier> target = entity(node, "target");
    if (source.isEmpty() || target.isEmpty()) {
      skip(id);
      return;
    }
    model.add(conversion.dependency(id, source.get(), target.get(),
                                    node.attribute("label").orElse(Dependency.DEFAULT_LABEL)));
  }

  // *******************************************************************************************************************
  // Views
  // *******************************************************************************************************************

  /**
   * Imports a view as a diagram.
   *
   * @param node the element {@code umlView}.
   */
  private void importView(final XmlNode node) {
    final Diagram diagram = new Diagram(node.attribute("name").filter(text -> !text.isBlank())
                                            .orElse(defaultDiagramName), DiagramType.UML_CLASS);
    diagram.setOpen(bool(node, "open", true));
    diagram.setGridSize(Math.max(0, integerAttribute(node, "grid", Diagram.DEFAULT_GRID)));
    for (final XmlNode child : node.children()) {
      switch (child.name()) {
        case "componentView" -> importNode(diagram, child);
        case "relationView" -> importEdge(diagram, child);
        case "multiView" -> importMulti(diagram, child);
        case "note" -> importNote(diagram, child);
        default -> {
          // Another element of a view (none is known): ignored, as Slyum 5.x did.
        }
      }
    }
    project.addDiagram(diagram);
  }

  /**
   * Imports the place of a classifier.
   *
   * @param diagram the diagram.
   * @param node the element {@code componentView}.
   */
  private void importNode(final Diagram diagram, final XmlNode node) {
    final int id = id(node.attributes(), "componentID");
    if (!(model.find(id).orElse(null) instanceof Classifier)) {
      return;
    }
    final ClassifierDisplay display = new ClassifierDisplay(bool(node, "displayDefault", true),
                                                    bool(node, "displayAttributes", true),
                                                    bool(node, "displayMethods", true),
                                                    constant(node, "enumValuesVisible",
                                                             ClassifierDisplay.EnumValues.class)
                                                        .orElse(ClassifierDisplay.EnumValues.DEFAULT));
    diagram.putNode(id, new NodeLayout(node.child("geometry").map(SlyImporter::rectangle).orElse(Rectangle.EMPTY),
                                       color(node, DEFAULT_COLOR), display));
  }

  /**
   * Imports the route of a relation, or of the dashed line of an association class.
   *
   * @param diagram the diagram.
   * @param node the element {@code relationView}.
   */
  private void importEdge(final Diagram diagram, final XmlNode node) {
    final int id = id(node.attributes(), RELATION_ID);
    final Optional<Element> element = model.find(merged.getOrDefault(id, id));
    if (element.isEmpty() || element.get() instanceof Multi) {
      return;
    }
    diagram.putEdge(lineKey(id), edge(node));
  }

  /**
   * Imports the diamond of an n-ary association and its lines.
   *
   * @param diagram the diagram.
   * @param node the element {@code multiView}.
   */
  private void importMulti(final Diagram diagram, final XmlNode node) {
    final int id = id(node.attributes(), RELATION_ID);
    if (!(model.find(id).orElse(null) instanceof Multi multi)) {
      return;
    }
    final Map<Integer, EdgeLayout> lines = new LinkedHashMap<>();
    for (final XmlNode line : node.children("multiLineView")) {
      final int entity = id(line.attributes(), RELATION_ID);
      if (multi.getClassifiers().stream().anyMatch(end -> end.getId() == entity)) {
        lines.put(entity, edge(line));
      }
    }
    diagram.putMulti(id, new MultiLayout(node.child("multiViewBounds").map(SlyImporter::rectangle)
                                             .orElse(Rectangle.EMPTY), color(node, DEFAULT_LINK_COLOR), lines));
  }

  /**
   * Imports a note and its lines.
   *
   * @param diagram the diagram.
   * @param node the element {@code note}.
   */
  private void importNote(final Diagram diagram, final XmlNode node) {
    final List<Note.Link> links = new ArrayList<>();
    for (final XmlNode line : node.children("noteLine")) {
      final int id = merged.getOrDefault(id(line.attributes(), RELATION_ID), id(line.attributes(), RELATION_ID));
      if (model.find(id).isPresent()) {
        links.add(new Note.Link(id, new EdgeLayout(color(line, DEFAULT_LINK_COLOR), route(line), null, List.of(),
                                                   List.of())));
      }
    }
    diagram.addNote(new Note(project.nextId(), node.attribute("content").orElse(""),
                             node.child("noteGeometry").map(SlyImporter::rectangle).orElse(Rectangle.EMPTY),
                             color(node, DEFAULT_COLOR), links));
  }

  /**
   * Reads the route and the labels of a link.
   *
   * @param node the element {@code relationView} or {@code multiLineView}.
   *
   * @return the layout of the link.
   */
  private static EdgeLayout edge(final XmlNode node) {
    final List<Point> points = node.child("line").map(SlyImporter::route).orElse(List.of());
    return new EdgeLayout(color(node, DEFAULT_LINK_COLOR), points,
                          node.child("labelAssociation").map(SlyImporter::rectangle).orElse(null),
                          node.children("roleAssociation").stream().map(SlyImporter::rectangle).toList(),
                          node.children("multipliciteAssociation").stream().map(SlyImporter::rectangle).toList());
  }

  /**
   * Reads the points of a route.
   *
   * @param node the element holding the {@code point}s.
   *
   * @return the points, or an empty route if there is a single point (the diagram then routes the link).
   */
  private static List<Point> route(final XmlNode node) {
    final List<Point> points = node.children("point").stream()
                                   .map(point -> new Point(integer(point, "x", 0), integer(point, "y", 0))).toList();
    return (points.size() < MIN_ROUTE_POINTS) ? List.of() : points;
  }

  /**
   * Creates a diagram showing every classifier on a grid, for a file without view.
   */
  private void createLayout() {
    final Diagram diagram = new Diagram(defaultDiagramName, DiagramType.UML_CLASS);
    int index = 0;
    for (final Classifier classifier : model.getClassifiers()) {
      final int column = index % GRID_COLUMNS;
      final int row = index / GRID_COLUMNS;
      final double x = GRID_GAP + column * (GRID_WIDTH + GRID_GAP);
      final double y = GRID_GAP + row * (GRID_HEIGHT + GRID_GAP);
      diagram.putNode(classifier.getId(), new NodeLayout(new Rectangle(x, y, GRID_WIDTH, GRID_HEIGHT), DEFAULT_COLOR,
                                                     ClassifierDisplay.DEFAULT));
      index++;
    }
    model.getRelationships().forEach(relation -> {
      if (relation instanceof Multi multi) {
        diagram.putMulti(multi.getId(), new MultiLayout(Rectangle.EMPTY, DEFAULT_LINK_COLOR, Map.of()));
      } else {
        diagram.putEdge(relation.getId(), EdgeLayout.of(DEFAULT_LINK_COLOR));
      }
    });
    model.elementsOf(AssociationClass.class).forEach(associationClass -> {
      diagram.putEdge(associationClass.getId(), EdgeLayout.of(DEFAULT_LINK_COLOR));
      diagram.putEdge(Diagram.classLineKey(associationClass.getId()), EdgeLayout.of(DEFAULT_LINK_COLOR));
    });
    project.addDiagram(diagram);
    notices.add(new Notice(Notice.Kind.LAYOUT_CREATED, project.getName()));
  }

  // *******************************************************************************************************************
  // Values
  // *******************************************************************************************************************

  /**
   * Returns a valid name, corrected if needed.
   *
   * @param text the name of the file.
   *
   * @return the name, or the name with its spaces replaced, or {@value #UNNAMED} if it is empty.
   */
  private String name(final String text) {
    if (Names.isValid(text)) {
      return text;
    }
    final String sanitized = Names.sanitize(text);
    notices.add(new Notice(Notice.Kind.NAME_CORRECTED, text));
    return sanitized.isEmpty() ? UNNAMED : sanitized;
  }

  /**
   * Returns a valid type, corrected if needed.
   *
   * @param text the type of the file.
   *
   * @return the type, or the type without its spaces, or {@code void} if it cannot be corrected.
   */
  private Type type(final String text) {
    if (Type.isValid(text)) {
      return new Type(text);
    }
    notices.add(new Notice(Notice.Kind.TYPE_CORRECTED, text));
    final String compact = SPACES.matcher(text).replaceAll("");
    return Type.isValid(compact) ? new Type(compact) : FALLBACK_TYPE;
  }

  /**
   * Reports an element left out.
   *
   * @param id the identifier of the element.
   */
  private void skip(final int id) {
    notices.add(new Notice(Notice.Kind.ELEMENT_SKIPPED, String.valueOf(id)));
  }

  /**
   * Returns the classifier named by a child holding an identifier.
   *
   * @param node the element.
   * @param child the name of the child holding the identifier.
   *
   * @return the classifier, or nothing if the child, or the classifier, is missing.
   */
  private Optional<Classifier> entity(final XmlNode node, final String child) {
    return node.child(child).map(XmlNode::text).map(Integer::parseInt).flatMap(id -> model.find(id, Classifier.class));
  }

  /**
   * Reads the identifier of an element.
   *
   * @param node the element, with an attribute {@code id}.
   *
   * @return the identifier.
   *
   * @throws NumberFormatException if the identifier is missing or not a number.
   */
  private static int id(final XmlNode node) {
    return id(node.attributes(), "id");
  }

  /**
   * Reads an identifier from an attribute.
   *
   * @param attributes the attributes of the element.
   * @param attribute the name of the attribute.
   *
   * @return the identifier.
   *
   * @throws NumberFormatException if the attribute is missing or not a number.
   */
  private static int id(final Map<String, String> attributes, final String attribute) {
    return Integer.parseInt(attributes.getOrDefault(attribute, ""));
  }

  /**
   * Reads a visibility.
   *
   * @param node the element, with an attribute {@code visibility}.
   * @param fallback the visibility when the attribute is missing or unknown.
   *
   * @return the visibility.
   */
  private static Visibility visibility(final XmlNode node, final Visibility fallback) {
    return constant(node, "visibility", Visibility.class).orElse(fallback);
  }

  /**
   * Reads a colour saved as a signed integer ARGB.
   *
   * @param node the element, with an attribute {@code color}.
   * @param fallback the colour when the attribute is missing.
   *
   * @return the colour.
   *
   * @throws NumberFormatException if the attribute is not a number.
   */
  private static Rgb color(final XmlNode node, final Rgb fallback) {
    return node.attribute("color").map(Integer::parseInt).map(Rgb::fromArgb).orElse(fallback);
  }

  /**
   * Reads a rectangle saved as the children {@code x}, {@code y}, {@code w} and {@code h}.
   *
   * @param node the element.
   *
   * @return the rectangle; a negative size is read as zero.
   */
  private static Rectangle rectangle(final XmlNode node) {
    return new Rectangle(integer(node, "x", 0), integer(node, "y", 0), Math.max(0, integer(node, "w", 0)),
                         Math.max(0, integer(node, "h", 0)));
  }

  /**
   * Reads an integer held by a child.
   *
   * @param node the element.
   * @param child the name of the child.
   * @param fallback the value when the child is missing.
   *
   * @return the integer.
   *
   * @throws NumberFormatException if the text of the child is not a number.
   */
  private static int integer(final XmlNode node, final String child, final int fallback) {
    return node.child(child).map(XmlNode::text).map(Integer::parseInt).orElse(fallback);
  }

  /**
   * Reads an integer held by an attribute.
   *
   * @param node the element.
   * @param name the name of the attribute.
   * @param fallback the value when the attribute is missing or not a number.
   *
   * @return the integer.
   */
  private static int integerAttribute(final XmlNode node, final String name, final int fallback) {
    try {
      return node.attribute(name).map(Integer::parseInt).orElse(fallback);
    } catch (NumberFormatException _) {
      return fallback;
    }
  }

  /**
   * Reads a boolean held by an attribute.
   *
   * @param node the element.
   * @param name the name of the attribute.
   * @param fallback the value when the attribute is missing.
   *
   * @return {@code true} if the value is {@code true} (whatever its case).
   */
  private static boolean bool(final XmlNode node, final String name, final boolean fallback) {
    return node.attribute(name).map(Boolean::parseBoolean).orElse(fallback);
  }

  /**
   * Reads a constant of an enumeration held by an attribute.
   *
   * @param node the element.
   * @param name the name of the attribute.
   * @param type the enumeration.
   * @param <E> the type of the enumeration.
   *
   * @return the constant, or nothing if the attribute is missing or not a constant.
   */
  private static <E extends Enum<E>> Optional<E> constant(final XmlNode node, final String name,
                                                          final Class<E> type) {
    return node.attribute(name).flatMap(text -> constant(text, type));
  }

  /**
   * Reads a constant of an enumeration from its name, whatever its case and the white spaces around it.
   *
   * @param text the name of the constant.
   * @param type the enumeration.
   * @param <E> the type of the enumeration.
   *
   * @return the constant, or nothing if the text is not a constant.
   */
  private static <E extends Enum<E>> Optional<E> constant(final String text, final Class<E> type) {
    try {
      return Optional.of(Enum.valueOf(type, text.strip().toUpperCase(Locale.ROOT)));
    } catch (IllegalArgumentException _) {
      return Optional.empty();
    }
  }

}
