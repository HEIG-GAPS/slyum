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
import ch.heig.sipa.slyum.model.uml.Abstraction;
import ch.heig.sipa.slyum.model.uml.AggregationKind;
import ch.heig.sipa.slyum.model.uml.Association;
import ch.heig.sipa.slyum.model.uml.AssociationClass;
import ch.heig.sipa.slyum.model.uml.Binary;
import ch.heig.sipa.slyum.model.uml.ClassDisplay;
import ch.heig.sipa.slyum.model.uml.Classifier;
import ch.heig.sipa.slyum.model.uml.ClassifierDisplay;
import ch.heig.sipa.slyum.model.uml.Constraint;
import ch.heig.sipa.slyum.model.uml.DataType;
import ch.heig.sipa.slyum.model.uml.Dependency;
import ch.heig.sipa.slyum.model.uml.Element;
import ch.heig.sipa.slyum.model.uml.Enumeration;
import ch.heig.sipa.slyum.model.uml.EnumerationLiteral;
import ch.heig.sipa.slyum.model.uml.Generalization;
import ch.heig.sipa.slyum.model.uml.GeneralizationSet;
import ch.heig.sipa.slyum.model.uml.Interface;
import ch.heig.sipa.slyum.model.uml.InterfaceRealization;
import ch.heig.sipa.slyum.model.uml.Multi;
import ch.heig.sipa.slyum.model.uml.Multiplicity;
import ch.heig.sipa.slyum.model.uml.Nesting;
import ch.heig.sipa.slyum.model.uml.Operation;
import ch.heig.sipa.slyum.model.uml.Parameter;
import ch.heig.sipa.slyum.model.uml.ParameterDirectionKind;
import ch.heig.sipa.slyum.model.uml.ParameterProperty;
import ch.heig.sipa.slyum.model.uml.ParametersView;
import ch.heig.sipa.slyum.model.uml.Port;
import ch.heig.sipa.slyum.model.uml.PrimitiveType;
import ch.heig.sipa.slyum.model.uml.Property;
import ch.heig.sipa.slyum.model.uml.Realization;
import ch.heig.sipa.slyum.model.uml.Reception;
import ch.heig.sipa.slyum.model.uml.Relationship;
import ch.heig.sipa.slyum.model.uml.Signal;
import ch.heig.sipa.slyum.model.uml.SimpleClassifier;
import ch.heig.sipa.slyum.model.uml.StandardStereotype;
import ch.heig.sipa.slyum.model.uml.Substitution;
import ch.heig.sipa.slyum.model.uml.TemplateBinding;
import ch.heig.sipa.slyum.model.uml.TemplateParameter;
import ch.heig.sipa.slyum.model.uml.TemplateParameterSubstitution;
import ch.heig.sipa.slyum.model.uml.Type;
import ch.heig.sipa.slyum.model.uml.UmlClass;
import ch.heig.sipa.slyum.model.uml.UmlModel;
import ch.heig.sipa.slyum.model.uml.UmlPackage;
import ch.heig.sipa.slyum.model.uml.Usage;
import ch.heig.sipa.slyum.model.uml.ViewEntity;
import ch.heig.sipa.slyum.model.uml.Visibility;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.NoSuchElementException;
import java.util.Set;

/**
 * Builds a {@link Project} from {@code project.xml} of the format version {@value ProjectFormat#FORMAT_VERSION},
 * already checked against {@code project.xsd} and {@code uml.xsd} by {@link ProjectFormat}: the values have the
 * expected form, only the references between the elements and the rules of the model remain to be checked, by the
 * reader and by the model itself.
 *
 * <p><b>Algorithm</b>: the elements of a model are gathered with the package that owns them (a walk of the packages),
 * then added in three rounds: the packages, in the order of the document, which puts a package before those it owns;
 * the classifiers, which refer to nothing; then the other elements in passes, each pass adding the elements whose
 * references are all in the model, until no element is left: a document whose references cannot all be resolved is
 * not a project. The notes of the project are read before the diagrams, which place them with the routes of their
 * links.</p>
 *
 * <p>Not thread-safe: an instance reads one document, confined to the thread that reads it.</p>
 */
@SuppressWarnings("java:S1162")
final class ProjectReader {

  /** The prefix of the stereotypes of the standard profile. */
  private static final String STANDARD_PROFILE = ProjectWriter.STANDARD_PROFILE;
  /** The notation of the UML models. */
  private static final String UML = "uml";
  /** The attribute holding a name. */
  private static final String NAME = "name";
  /** The attribute holding a type. */
  private static final String TYPE = "type";
  /** The attribute holding an identifier. */
  private static final String ID = "id";
  /** The attribute holding a reference. */
  private static final String REF = "ref";
  /** The attribute holding the identifier of the element shown or linked. */
  private static final String ELEMENT = "element";
  /** The attribute holding a visibility. */
  private static final String VISIBILITY = "visibility";
  /** The attribute holding a multiplicity. */
  private static final String MULTIPLICITY = "multiplicity";
  /** The attribute holding a stereotype. */
  private static final String STEREOTYPE = "stereotype";
  /** The element of an end of an association. */
  private static final String MEMBER_END = "memberEnd";
  /** The element of a constraint, of a feature or of the model. */
  private static final String CONSTRAINT = "constraint";
  /** The element of a nesting, and its attribute holding the nesting classifier. */
  private static final String NESTING = "nesting";
  /** The element of a generalization, and the child of a generalization set referring to one. */
  private static final String GENERALIZATION = "generalization";
  /** The attribute holding a default value. */
  private static final String DEFAULT = "default";
  /** The attribute telling whether the values are ordered. */
  private static final String ORDERED = "ordered";
  /** The attribute telling whether the values are unique. */
  private static final String UNIQUE = "unique";
  /** The attributes holding the identifier of an element referred to. */
  private static final Set<String> REFERENCE_ATTRIBUTES = Set.of("specific", "general", "nested", NESTING, "bound",
                                                                  "template", "powertype");
  /** The children whose attribute {@code ref} refers to an element. */
  private static final Set<String> REFERENCE_CHILDREN = Set.of("client", "supplier", "constrained",
                                                                GENERALIZATION);
  /** The elements of a model that are classifiers, added before the others. */
  private static final Set<String> CLASSIFIERS = Set.of("class", "interface", "dataType", "primitiveType", "signal",
                                                         "enumeration");

  /** The project being built. */
  private Project project;
  /** The texts of the notes of the project, by identifier. */
  private final Map<Integer, String> noteTexts = new HashMap<>();
  /** The elements each note of the project is attached to, by identifier of the note. */
  private final Map<Integer, List<Integer>> noteLinks = new HashMap<>();

  /**
   * An element of a model to add, with the package that owns it.
   *
   * @param node the element of the document.
   * @param namespace the package, or {@code null} for the model itself.
   */
  private record Pending(XmlNode node, UmlPackage namespace) {
  }

  /**
   * Prepares the reading of a document.
   */
  private ProjectReader() {
    // The project is created with its first model.
  }

  /**
   * Builds a project.
   *
   * @param root the root element {@code project}, valid.
   *
   * @return the project.
   *
   * @throws FileFormatException with {@link FormatError#NOT_A_PROJECT} if an element refers to a missing element,
   *                             of an unexpected kind, or breaks a rule of the model.
   */
  static Project read(final XmlNode root) throws FileFormatException {
    final ProjectReader reader = new ProjectReader();
    try {
      return reader.project(root);
    } catch (final IllegalArgumentException | IllegalStateException | ClassCastException
                   | NoSuchElementException | IndexOutOfBoundsException e) {
      throw new FileFormatException(FormatError.NOT_A_PROJECT, e);
    }
  }

  /**
   * Reads the project.
   *
   * @param root the root element.
   *
   * @return the project.
   */
  private Project project(final XmlNode root) {
    final List<XmlNode> models = root.children("model");
    final String name = attribute(root, NAME);
    for (final XmlNode node : models) {
      if (!UML.equals(attribute(node, "notation"))) {
        throw new IllegalArgumentException("The notation of a model is not known.");
      }
      final UmlModel model = new UmlModel(integer(node, ID));
      model.setName(attribute(node, NAME));
      if (project == null) {
        project = new Project(name, model);
        node.child("display").ifPresent(display -> project.setDisplay(display(display)));
      } else {
        project.addModel(model);
      }
      elements(model, node);
    }
    root.child("description").ifPresent(description -> project.setDescription(description.text()));
    root.attribute("authors").ifPresent(project::setAuthors);
    project.setTitleBlock(root.attribute("titleBlock").map(Boolean::parseBoolean).orElse(true));
    for (final XmlNode note : root.children("note")) {
      final int id = integer(note, ID);
      if (project.getModels().stream().anyMatch(model -> model.find(id).isPresent())) {
        throw new IllegalArgumentException("A note has the identifier of an element.");
      }
      noteTexts.put(id, note.child("text").orElseThrow().text());
      final List<Integer> links = note.children("link").stream().map(link -> integer(link, ELEMENT)).toList();
      if (!links.stream().allMatch(element -> project.getModels().stream()
          .anyMatch(model -> model.find(element).isPresent()))) {
        throw new IllegalArgumentException("A note is attached to a missing element.");
      }
      noteLinks.put(id, links);
    }
    for (final XmlNode diagram : root.children("diagram")) {
      project.addDiagram(diagram(diagram));
    }
    root.attribute("selectedDiagram").map(Integer::parseInt)
        .ifPresent(index -> project.setSelectedDiagram(project.getDiagrams().get(index)));
    noteTexts.forEach((id, text) -> {
      if (project.note(id).isEmpty()) {
        project.addNote(new Note(id, text, Rectangle.of(new Point(0, 0), Note.DEFAULT_SIZE), Note.DEFAULT_COLOR,
                                 noteLinks.get(id).stream().map(element -> new Note.Link(
                                     element, EdgeLayout.of(Rgb.BLACK))).toList()));
      }
    });
    return project;
  }

  /**
   * Reads the display of the class diagrams.
   *
   * @param node the element {@code display}.
   *
   * @return the display.
   */
  private static ClassDisplay display(final XmlNode node) {
    return new ClassDisplay(ViewEntity.valueOf(attribute(node, "entities")),
                            ParametersView.valueOf(attribute(node, "parameters")),
                            Boolean.parseBoolean(attribute(node, "enumValues")),
                            Boolean.parseBoolean(attribute(node, "types")));
  }

  // *******************************************************************************************************************
  // Elements
  // *******************************************************************************************************************

  /**
   * Reads the elements of a model: the packages, the classifiers, then the other elements in passes.
   *
   * @param model the model.
   * @param node the element {@code model}.
   *
   * @throws IllegalArgumentException if an element refers to an element that is never added.
   */
  private static void elements(final UmlModel model, final XmlNode node) {
    final List<Pending> pending = new ArrayList<>();
    gather(model, node, null, pending);
    final List<Pending> classifiers = pending.stream().filter(entry -> CLASSIFIERS.contains(entry.node().name()))
                                             .toList();
    classifiers.forEach(entry -> add(model, classifier(entry.node()), entry.namespace()));
    pending.removeAll(classifiers);
    while (!pending.isEmpty()) {
      final List<Pending> ready = pending.stream().filter(entry -> references(entry.node()).stream().allMatch(
          id -> model.find(id).isPresent())).toList();
      if (ready.isEmpty()) {
        throw new IllegalArgumentException("An element refers to a missing element.");
      }
      ready.forEach(entry -> add(model, element(model, entry.node()), entry.namespace()));
      pending.removeAll(ready);
    }
  }

  /**
   * Gathers the elements owned by a namespace, adding the packages on the way.
   *
   * @param model the model.
   * @param node the element of the namespace: {@code model} or {@code package}.
   * @param namespace the package, or {@code null} for the model itself.
   * @param pending receives the elements to add, with their package.
   */
  private static void gather(final UmlModel model, final XmlNode node, final UmlPackage namespace,
                             final List<Pending> pending) {
    for (final XmlNode child : node.children()) {
      switch (child.name()) {
        case "display" -> {
          // The display is read with the project.
        }
        case "package" -> {
          final UmlPackage umlPackage = new UmlPackage(integer(child, ID), attribute(child, NAME));
          add(model, umlPackage, namespace);
          gather(model, child, umlPackage, pending);
        }
        default -> pending.add(new Pending(child, namespace));
      }
    }
  }

  /**
   * Adds an element to a model in its package.
   *
   * @param model the model.
   * @param element the element.
   * @param namespace the package, or {@code null}.
   */
  private static void add(final UmlModel model, final Element element, final UmlPackage namespace) {
    element.setNamespace(namespace);
    model.add(element);
  }

  /**
   * Returns the identifiers of the elements an element of the document refers to.
   *
   * @param node the element.
   *
   * @return the identifiers.
   */
  private static List<Integer> references(final XmlNode node) {
    final List<Integer> references = new ArrayList<>();
    REFERENCE_ATTRIBUTES.forEach(name -> node.attribute(name).map(Integer::parseInt).ifPresent(references::add));
    node.children().forEach(child -> reference(child).ifPresent(references::add));
    return references;
  }

  /**
   * Returns the identifier of the element that a child of an element of the document refers to.
   *
   * @param child the child.
   *
   * @return the identifier held by its attribute {@code ref}, or by the attribute {@code type} of an end of an
   *     association; nothing for another child.
   */
  private static Optional<Integer> reference(final XmlNode child) {
    if (REFERENCE_CHILDREN.contains(child.name())) {
      return Optional.of(integer(child, REF));
    }
    return MEMBER_END.equals(child.name()) ? Optional.of(integer(child, TYPE)) : Optional.empty();
  }

  /**
   * Reads an element that refers to other elements, all of them in the model.
   *
   * @param model the model.
   * @param node the element.
   *
   * @return the element, not added yet.
   */
  private static Element element(final UmlModel model, final XmlNode node) {
    final int id = integer(node, ID);
    return switch (node.name()) {
      case "associationClass" -> associationClass(model, node);
      case "association" -> association(model, node);
      case GENERALIZATION -> new Generalization(id, find(model, node, "specific", SimpleClassifier.class),
                                                  find(model, node, "general", SimpleClassifier.class));
      case NESTING -> new Nesting(id, find(model, node, "nested", Classifier.class),
                                  find(model, node, NESTING, Classifier.class));
      case CONSTRAINT -> constraint(model, node);
      case "generalizationSet" -> generalizationSet(model, node);
      case "templateBinding" -> templateBinding(model, node);
      default -> dependency(model, node);
    };
  }

  /**
   * Reads a template binding: its bound classifier, its template and its substitutions.
   *
   * @param model the model.
   * @param node the element {@code templateBinding}.
   *
   * @return the binding, not added yet.
   */
  private static TemplateBinding templateBinding(final UmlModel model, final XmlNode node) {
    return new TemplateBinding(integer(node, ID), find(model, node, "bound", Classifier.class),
                               find(model, node, "template", Classifier.class),
                               node.children("substitution").stream().map(
                                   substitution -> new TemplateParameterSubstitution(
                                       attribute(substitution, "formal"), attribute(substitution, "actual")))
                                   .toList());
  }

  /**
   * Finds an element referred to by an attribute.
   *
   * @param model the model.
   * @param node the element of the document.
   * @param attribute the attribute holding the identifier.
   * @param type the kind of element expected.
   * @param <T> the kind of element.
   *
   * @return the element.
   *
   * @throws IllegalArgumentException if the model has no element of that kind with this identifier.
   */
  private static <T extends Element> T find(final UmlModel model, final XmlNode node, final String attribute,
                                            final Class<T> type) {
    return find(model, integer(node, attribute), type);
  }

  /**
   * Finds an element by its identifier.
   *
   * @param model the model.
   * @param id the identifier.
   * @param type the kind of element expected.
   * @param <T> the kind of element.
   *
   * @return the element.
   *
   * @throws IllegalArgumentException if the model has no element of that kind with this identifier.
   */
  private static <T extends Element> T find(final UmlModel model, final int id, final Class<T> type) {
    return model.find(id, type).orElseThrow(() -> new IllegalArgumentException("An element is not of its kind."));
  }

  /**
   * Finds the elements referred to by the children of an element.
   *
   * @param model the model.
   * @param node the element of the document.
   * @param child the name of the children.
   * @param type the kind of element expected.
   * @param <T> the kind of element.
   *
   * @return the elements, in order.
   */
  private static <T extends Element> List<T> references(final UmlModel model, final XmlNode node, final String child,
                                                        final Class<T> type) {
    return node.children(child).stream().map(reference -> find(model, integer(reference, REF), type)).toList();
  }

  /**
   * Reads a classifier, which refers to no other element.
   *
   * @param node the element.
   *
   * @return the classifier, not added yet.
   */
  private static Classifier classifier(final XmlNode node) {
    final int id = integer(node, ID);
    final String name = attribute(node, NAME);
    return switch (node.name()) {
      case "enumeration" -> enumeration(new Enumeration(id, name), node);
      case "interface" -> structured(node, new Interface(id, name));
      case "dataType" -> structured(node, new DataType(id, name));
      case "primitiveType" -> structured(node, new PrimitiveType(id, name));
      case "signal" -> structured(node, new Signal(id, name));
      default -> structured(node, new UmlClass(id, name));
    };
  }
  /**
   * Fills an enumeration with its template parameters and its literals.
   *
   * @param enumeration the enumeration.
   * @param node the element {@code enumeration}.
   *
   * @return the enumeration.
   */
  private static Enumeration enumeration(final Enumeration enumeration, final XmlNode node) {
    enumeration.setTemplateParameters(templateParameters(node));
    node.children("enumerationLiteral").forEach(
        literal -> enumeration.addLiteral(new EnumerationLiteral(attribute(literal, NAME))));
    return enumeration;
  }


  /**
   * Fills a classifier with attributes and operations: its visibility, whether it is abstract, its template
   * parameters, its features; for a class, whether it is active, its receptions and its ports.
   *
   * @param node the element.
   * @param classifier the classifier.
   * @param <T> the kind of classifier.
   *
   * @return the classifier.
   */
  private static <T extends SimpleClassifier> T structured(final XmlNode node, final T classifier) {
    classifier.setVisibility(visibility(node));
    classifier.setAbstract(bool(node, "abstract", false));
    classifier.setTemplateParameters(templateParameters(node));
    node.children("property").forEach(property -> classifier.addAttribute(property(property)));
    node.children("operation").forEach(operation -> classifier.addOperation(operation(operation)));
    if (classifier instanceof UmlClass umlClass) {
      umlClass.setActive(bool(node, "active", false));
      for (final XmlNode child : node.children("reception")) {
        final Reception reception = new Reception(attribute(child, NAME));
        reception.setVisibility(visibility(child));
        reception.setParameters(parameters(child));
        umlClass.addReception(reception);
      }
      node.children("port").forEach(port -> umlClass.addPort(port(port)));
    }
    return classifier;
  }

  /**
   * Reads the template parameters of a classifier.
   *
   * @param node the element of the classifier.
   *
   * @return the parameters.
   */
  private static List<TemplateParameter> templateParameters(final XmlNode node) {
    return node.children("templateParameter").stream()
               .map(parameter -> new TemplateParameter(attribute(parameter, NAME),
                                                       parameter.attribute(TYPE).orElse(""),
                                                       parameter.attribute(DEFAULT).orElse(""))).toList();
  }

  /**
   * Reads an attribute.
   *
   * @param node the element {@code property} or {@code qualifier}.
   *
   * @return the attribute.
   */
  private static Property property(final XmlNode node) {
    final Property property = new Property(attribute(node, NAME), new Type(attribute(node, TYPE)));
    modifiers(node, property);
    return property;
  }

  /**
   * Reads the values of a property that an attribute and an end share; the aggregation is read apart, the
   * multiplicities of both ends of a composition being read before it.
   *
   * @param node the element.
   * @param property the property.
   */
  private static void modifiers(final XmlNode node, final Property property) {
    property.setVisibility(visibility(node));
    property.setMultiplicity(multiplicity(node));
    property.setOrdered(bool(node, ORDERED, false));
    property.setUnique(bool(node, UNIQUE, true));
    property.setDefaultValue(node.attribute(DEFAULT).orElse(""));
    property.setStatic(bool(node, "static", false));
    property.setReadOnly(bool(node, "readOnly", false));
    property.setDerived(bool(node, "derived", false));
    property.setDerivedUnion(bool(node, "union", false));
    property.setId(bool(node, ID, false));
    property.setRedefined(names(node, "redefines"));
    property.setSubsetted(names(node, "subsets"));
    property.setConstraints(texts(node));
    if (!property.isEnd()) {
      property.setAggregation(aggregation(node));
    }
  }

  /**
   * Reads the kind of aggregation of a property.
   *
   * @param node the element.
   *
   * @return the kind, none by default.
   */
  private static AggregationKind aggregation(final XmlNode node) {
    return switch (node.attribute("aggregation").orElse("none")) {
      case "shared" -> AggregationKind.AGGREGATION;
      case "composite" -> AggregationKind.COMPOSITION;
      default -> AggregationKind.NONE;
    };
  }

  /**
   * Reads a multiplicity, one by default. A {@code *} alone is the multiplicity {@code *..*} of Slyum 5.x and of the
   * alphas, both bounds unlimited, kept as it is shown, {@code *}; the writer writes {@code 0..*} whole.
   *
   * @param node the element.
   *
   * @return the multiplicity.
   */
  private static Multiplicity multiplicity(final XmlNode node) {
    return node.attribute(MULTIPLICITY).map(text -> ProjectWriter.MANY.equals(text)
        ? new Multiplicity(Multiplicity.MANY, Multiplicity.MANY) : Multiplicity.parse(text)).orElse(Multiplicity.ONE);
  }

  /**
   * Reads names held by children.
   *
   * @param node the element.
   * @param child the name of the children.
   *
   * @return the names, in order.
   */
  private static List<String> names(final XmlNode node, final String child) {
    return node.children(child).stream().map(named -> attribute(named, NAME)).toList();
  }

  /**
   * Reads the constraints of a feature.
   *
   * @param node the element of the feature.
   *
   * @return the texts of its constraints, in order.
   */
  private static List<String> texts(final XmlNode node) {
    return node.children(CONSTRAINT).stream().map(XmlNode::text).toList();
  }

  /**
   * Reads an operation: an operation with the stereotype «Create» is a constructor, whose result is its class; an
   * operation has no other stereotype.
   *
   * @param node the element {@code operation}.
   *
   * @return the operation.
   */
  private static Operation operation(final XmlNode node) {
    final boolean constructor = node.attribute(STEREOTYPE).isPresent();
    if (constructor && stereotype(attribute(node, STEREOTYPE)) != StandardStereotype.CREATE) {
      throw new IllegalArgumentException("An operation has the stereotype «Create» only.");
    }
    final XmlNode result = node.child("result").orElse(null);
    final Type returnType = result == null ? Type.VOID : new Type(attribute(result, TYPE));
    final String name = attribute(node, NAME);
    final Operation operation = constructor ? Operation.constructor(name, visibility(node))
                                            : new Operation(name, returnType, visibility(node));
    operation.setStatic(bool(node, "static", false));
    operation.setAbstract(bool(node, "abstract", false));
    operation.setQuery(bool(node, "query", false));
    operation.setParametersView(ParametersView.valueOf(node.attribute("parametersView").orElse("DEFAULT")));
    operation.setParameters(parameters(node));
    if (result != null) {
      operation.setResultMultiplicity(multiplicity(result));
      operation.setResultOrdered(bool(result, ORDERED, false));
      operation.setResultUnique(bool(result, UNIQUE, true));
    }
    operation.setRaisedExceptions(names(node, "raisedException").stream().map(Type::new).toList());
    operation.setRedefined(names(node, "redefines"));
    operation.setConstraints(texts(node));
    return operation;
  }

  /**
   * Reads a stereotype of the standard profile.
   *
   * @param text the stereotype, named by its profile.
   *
   * @return the stereotype.
   *
   * @throws IllegalArgumentException if it is not a stereotype of the standard profile known.
   */
  private static StandardStereotype stereotype(final String text) {
    if (!text.startsWith(STANDARD_PROFILE)) {
      throw new IllegalArgumentException("The stereotype is not of the standard profile.");
    }
    return StandardStereotype.of(text.substring(STANDARD_PROFILE.length()))
                             .orElseThrow(() -> new IllegalArgumentException("The stereotype is not known."));
  }

  /**
   * Reads the parameters of an operation or of a reception.
   *
   * @param node the element.
   *
   * @return the parameters, in order.
   */
  private static List<Parameter> parameters(final XmlNode node) {
    final List<Parameter> parameters = new ArrayList<>();
    for (final XmlNode child : node.children("parameter")) {
      final Set<ParameterProperty> properties = EnumSet.noneOf(ParameterProperty.class);
      if (bool(child, ORDERED, false)) {
        properties.add(ParameterProperty.ORDERED);
      }
      if (!bool(child, UNIQUE, true)) {
        properties.add(ParameterProperty.NONUNIQUE);
      }
      if (bool(child, "exception", false)) {
        properties.add(ParameterProperty.EXCEPTION);
      }
      if (bool(child, "stream", false)) {
        properties.add(ParameterProperty.STREAM);
      }
      parameters.add(new Parameter(attribute(child, NAME), new Type(attribute(child, TYPE)),
                                   ParameterDirectionKind.valueOf(child.attribute("direction").orElse("in")
                                                                       .toUpperCase(Locale.ROOT)),
                                   multiplicity(child), child.attribute(DEFAULT).orElse(""), properties));
    }
    return parameters;
  }

  /**
   * Reads a port.
   *
   * @param node the element {@code port}.
   *
   * @return the port.
   */
  private static Port port(final XmlNode node) {
    final Port port = new Port(attribute(node, NAME), new Type(attribute(node, TYPE)));
    port.setVisibility(visibility(node));
    port.setMultiplicity(multiplicity(node));
    port.setService(bool(node, "service", true));
    port.setBehavior(bool(node, "behavior", false));
    port.setConjugated(bool(node, "conjugated", false));
    return port;
  }

  /**
   * Reads an association: binary with two ends, n-ary with more. The kind of a binary association is the aggregation
   * of its ends, set once their multiplicities are read.
   *
   * @param model the model.
   * @param node the element {@code association}.
   *
   * @return the association, not added yet.
   */
  private static Relationship association(final UmlModel model, final XmlNode node) {
    final int id = integer(node, ID);
    final List<XmlNode> ends = node.children(MEMBER_END);
    final List<Classifier> types = types(model, ends);
    final Association association =
        ends.size() == 2 ? new Binary(id, AggregationKind.NONE, types.getFirst(), types.getLast())
                         : new Multi(id, types);
    association.setName(attribute(node, NAME));
    ends(association, ends);
    return association;
  }

  /**
   * Reads an association class: a class whose association has the two ends of the element.
   *
   * @param model the model.
   * @param node the element {@code associationClass}.
   *
   * @return the association class, not added yet.
   */
  private static AssociationClass associationClass(final UmlModel model, final XmlNode node) {
    final List<XmlNode> ends = node.children(MEMBER_END);
    final List<Classifier> types = types(model, ends);
    final AssociationClass associationClass = new AssociationClass(integer(node, ID), attribute(node, NAME),
                                                                   types.getFirst(), types.getLast());
    ends(associationClass.getAssociation(), ends);
    return structured(node, associationClass);
  }

  /**
   * Returns the classifiers at the ends of an association.
   *
   * @param model the model.
   * @param ends the elements {@code memberEnd}.
   *
   * @return the classifiers, in the order of the ends.
   */
  private static List<Classifier> types(final UmlModel model, final List<XmlNode> ends) {
    return ends.stream().map(end -> find(model, integer(end, TYPE), Classifier.class)).toList();
  }

  /**
   * Reads the names, modifiers, navigabilities, qualifiers and aggregations of the ends of an association.
   *
   * @param association the association, with as many ends as elements.
   * @param ends the elements {@code memberEnd}.
   */
  private static void ends(final Association association, final List<XmlNode> ends) {
    for (int index = 0; index < ends.size(); index++) {
      final Property end = association.getMemberEnds().get(index);
      end.setName(attribute(ends.get(index), NAME));
      modifiers(ends.get(index), end);
      end.setNavigable(bool(ends.get(index), "navigable", true));
      end.setQualifiers(ends.get(index).children("qualifier").stream().map(ProjectReader::property).toList());
    }
    for (int index = 0; index < ends.size(); index++) {
      association.getMemberEnds().get(index).setAggregation(aggregation(ends.get(index)));
    }
  }

  /**
   * Reads a dependency of any kind, named by its element.
   *
   * @param model the model.
   * @param node the element.
   *
   * @return the dependency, not added yet.
   */
  private static Dependency dependency(final UmlModel model, final XmlNode node) {
    final int id = integer(node, ID);
    final List<Classifier> clients = references(model, node, "client", Classifier.class);
    final List<Classifier> suppliers = references(model, node, "supplier", Classifier.class);
    final StandardStereotype stereotype = node.attribute(STEREOTYPE).map(ProjectReader::stereotype).orElse(null);
    final Dependency dependency = switch (node.name()) {
      case "usage" -> new Usage(id, clients, suppliers, stereotype);
      case "abstraction" -> Abstraction.create(id, clients, suppliers, stereotype);
      case "realization" -> new Realization(id, clients, suppliers);
      case "substitution" -> new Substitution(id, clients, suppliers);
      case "interfaceRealization" -> new InterfaceRealization(id, (UmlClass) clients.getFirst(),
                                                              (Interface) suppliers.getFirst());
      default -> new Dependency(id, clients, suppliers);
    };
    dependency.setName(attribute(node, NAME));
    return dependency;
  }

  /**
   * Reads a constraint.
   *
   * @param model the model.
   * @param node the element {@code constraint}.
   *
   * @return the constraint, not added yet.
   */
  private static Constraint constraint(final UmlModel model, final XmlNode node) {
    final Constraint constraint = new Constraint(integer(node, ID), attribute(node, "specification"),
                                                 references(model, node, "constrained", Element.class));
    constraint.setName(node.attribute(NAME).orElse(""));
    return constraint;
  }

  /**
   * Reads a generalization set.
   *
   * @param model the model.
   * @param node the element {@code generalizationSet}.
   *
   * @return the set, not added yet.
   */
  private static GeneralizationSet generalizationSet(final UmlModel model, final XmlNode node) {
    final GeneralizationSet set = new GeneralizationSet(integer(node, ID), references(model, node, GENERALIZATION,
                                                                                      Generalization.class));
    set.setName(node.attribute(NAME).orElse(""));
    set.setCovering(bool(node, "covering", false));
    set.setDisjoint(bool(node, "disjoint", false));
    node.attribute("powertype").ifPresent(
        powertype -> set.setPowertype(find(model, Integer.parseInt(powertype), Classifier.class)));
    return set;
  }

  // *******************************************************************************************************************
  // Diagrams
  // *******************************************************************************************************************

  /**
   * Reads a diagram: its nodes, its edges and the places of its notes.
   *
   * @param node the element {@code diagram}.
   *
   * @return the diagram.
   *
   * @throws IllegalArgumentException if its type is not known, if the project has no model of its identifier of
   *     model, or if a node, an edge or a note refers to an element of an unexpected kind.
   */
  private Diagram diagram(final XmlNode node) {
    final DiagramType type = DiagramType.fromId(attribute(node, TYPE)).orElseThrow(
        () -> new IllegalArgumentException("The type of a diagram is not known."));
    final Diagram diagram = new Diagram(attribute(node, NAME), type, integer(node, "model"));
    final UmlModel model = project.modelOf(diagram);
    node.attribute("version").ifPresent(diagram::setVersion);
    diagram.setOpen(Boolean.parseBoolean(attribute(node, "open")));
    diagram.setGridSize(integer(node, "grid"));
    final Map<Integer, MultiLayout> multis = new LinkedHashMap<>();
    for (final XmlNode child : node.children("node")) {
      final Element element = find(model, integer(child, ELEMENT), Element.class);
      if (element instanceof Multi) {
        multis.put(element.getId(), new MultiLayout(bounds(child), color(child), Map.of()));
      } else {
        if (!(element instanceof Classifier)) {
          throw new IllegalArgumentException("A node shows a classifier or the diamond of an n-ary association.");
        }
        final XmlNode compartments = child.child("compartments").orElseThrow(
            () -> new IllegalArgumentException("The node of a classifier tells its compartments."));
        diagram.putNode(element.getId(), new NodeLayout(bounds(child), color(child),
            new ClassifierDisplay(Boolean.parseBoolean(attribute(compartments, "useDefault")),
                                  Boolean.parseBoolean(attribute(compartments, "attributes")),
                                  Boolean.parseBoolean(attribute(compartments, "operations")),
                                  ClassifierDisplay.EnumValues.valueOf(attribute(compartments, "literals")))));
      }
    }
    final Map<Integer, Map<Integer, EdgeLayout>> lines = new HashMap<>();
    for (final XmlNode child : node.children("edge")) {
      edge(model, diagram, child, lines);
    }
    multis.forEach((id, multi) -> diagram.putMulti(id, multi.withLines(lines.getOrDefault(id, Map.of()))));
    for (final XmlNode child : node.children("note")) {
      diagram.addNote(note(child));
    }
    return diagram;
  }

  /**
   * Reads an edge: a line of an n-ary association (with its end), the dashed line of an association class (its part
   * {@code associationClass}), or the line of a relationship or of the association of an association class.
   *
   * @param model the model of the diagram.
   * @param diagram the diagram.
   * @param node the element {@code edge}.
   * @param lines receives the lines of the n-ary associations, by association and by classifier.
   *
   * @throws IllegalArgumentException if the element is not of the kind of the edge.
   */
  private static void edge(final UmlModel model, final Diagram diagram, final XmlNode node,
                           final Map<Integer, Map<Integer, EdgeLayout>> lines) {
    final int id = integer(node, ELEMENT);
    final EdgeLayout route = route(node);
    if (node.attribute("end").isPresent()) {
      final Multi multi = find(model, id, Multi.class);
      final Classifier end = find(model, integer(node, "end"), Classifier.class);
      if (!multi.involves(end)) {
        throw new IllegalArgumentException("A line of an n-ary association goes to one of its classifiers.");
      }
      lines.computeIfAbsent(id, key -> new LinkedHashMap<>()).put(end.getId(), route);
    } else if (node.attribute("part").isPresent()) {
      if (!"associationClass".equals(attribute(node, "part"))) {
        throw new IllegalArgumentException("The part of an edge is not known.");
      }
      diagram.putEdge(Diagram.classLineKey(find(model, id, AssociationClass.class).getId()), route);
    } else {
      final Element element = find(model, id, Element.class);
      if (!(element instanceof Relationship || element instanceof AssociationClass) || element instanceof Multi) {
        throw new IllegalArgumentException("An edge is the line of a relationship or of an association class.");
      }
      diagram.putEdge(id, route);
    }
  }

  /**
   * Reads the place of a note of the project in a diagram, with the routes of its links.
   *
   * @param node the element {@code note} of the diagram.
   *
   * @return the copy of the note in the diagram.
   *
   * @throws IllegalArgumentException if the project has no note of this identifier, or if a link goes to an element
   *     the note is not attached to.
   */
  private Note note(final XmlNode node) {
    final int id = integer(node, REF);
    final String text = noteTexts.get(id);
    if (text == null) {
      throw new IllegalArgumentException("The diagram places a note that the project does not have.");
    }
    final Map<Integer, EdgeLayout> routes = new HashMap<>();
    node.children("link").forEach(link -> routes.put(integer(link, ELEMENT), route(link)));
    final List<Integer> links = noteLinks.get(id);
    if (!links.containsAll(routes.keySet())) {
      throw new IllegalArgumentException("A link of a note goes to an element the note is not attached to.");
    }
    return new Note(id, text, bounds(node), color(node), links.stream().map(
        element -> new Note.Link(element, routes.getOrDefault(element, EdgeLayout.of(Rgb.BLACK)))).toList());
  }

  /**
   * Reads a route: its colour, its bends and the boxes of its labels.
   *
   * @param node the element.
   *
   * @return the layout of the line.
   */
  private static EdgeLayout route(final XmlNode node) {
    return new EdgeLayout(color(node),
                          node.children("point").stream().map(point -> new Point(number(point, "x"),
                                                                                 number(point, "y"))).toList(),
                          node.child("label").map(ProjectReader::bounds).orElse(null),
                          node.children("role").stream().map(ProjectReader::bounds).toList(),
                          node.children(MULTIPLICITY).stream().map(ProjectReader::bounds).toList());
  }

  // *******************************************************************************************************************
  // Values
  // *******************************************************************************************************************

  /**
   * Reads a required attribute.
   *
   * @param node the element.
   * @param name the name of the attribute.
   *
   * @return its value.
   *
   * @throws java.util.NoSuchElementException if the attribute is missing; the schema makes it required.
   */
  private static String attribute(final XmlNode node, final String name) {
    return node.attribute(name).orElseThrow();
  }

  /**
   * Reads an attribute holding a whole number.
   *
   * @param node the element.
   * @param name the name of the attribute.
   *
   * @return the number.
   */
  private static int integer(final XmlNode node, final String name) {
    return Integer.parseInt(attribute(node, name));
  }

  /**
   * Reads an attribute holding a decimal number.
   *
   * @param node the element.
   * @param name the name of the attribute.
   *
   * @return the number.
   */
  private static double number(final XmlNode node, final String name) {
    return Double.parseDouble(attribute(node, name));
  }

  /**
   * Reads an optional boolean attribute.
   *
   * @param node the element.
   * @param name the name of the attribute.
   * @param byDefault the value of the schema when it is missing.
   *
   * @return the value.
   */
  private static boolean bool(final XmlNode node, final String name, final boolean byDefault) {
    return node.attribute(name).map(Boolean::parseBoolean).orElse(byDefault);
  }

  /**
   * Reads a visibility, written in lower case.
   *
   * @param node the element.
   *
   * @return the visibility.
   */
  private static Visibility visibility(final XmlNode node) {
    return Visibility.valueOf(attribute(node, VISIBILITY).toUpperCase(Locale.ROOT));
  }

  /**
   * Reads bounds.
   *
   * @param node the element.
   *
   * @return the rectangle.
   */
  private static Rectangle bounds(final XmlNode node) {
    return new Rectangle(number(node, "x"), number(node, "y"), number(node, "width"), number(node, "height"));
  }

  /**
   * Reads a colour.
   *
   * @param node the element.
   *
   * @return the colour.
   */
  private static Rgb color(final XmlNode node) {
    return Rgb.parse(attribute(node, "color"));
  }

}
