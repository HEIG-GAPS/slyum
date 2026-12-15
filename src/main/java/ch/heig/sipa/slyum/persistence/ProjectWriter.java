package ch.heig.sipa.slyum.persistence;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.EdgeLayout;
import ch.heig.sipa.slyum.model.project.MultiLayout;
import ch.heig.sipa.slyum.model.project.NodeLayout;
import ch.heig.sipa.slyum.model.project.Note;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.uml.Abstraction;
import ch.heig.sipa.slyum.model.uml.AggregationKind;
import ch.heig.sipa.slyum.model.uml.Association;
import ch.heig.sipa.slyum.model.uml.AssociationClass;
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
import ch.heig.sipa.slyum.model.uml.Multiplicity;
import ch.heig.sipa.slyum.model.uml.Nesting;
import ch.heig.sipa.slyum.model.uml.Operation;
import ch.heig.sipa.slyum.model.uml.Parameter;
import ch.heig.sipa.slyum.model.uml.ParameterDirectionKind;
import ch.heig.sipa.slyum.model.uml.ParameterProperty;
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
import ch.heig.sipa.slyum.model.uml.Visibility;

import java.io.OutputStream;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;

/**
 * Writes a {@link Project} as {@code project.xml}, in the format version {@value ProjectFormat#FORMAT_VERSION}
 * described by {@code project.xsd} and {@code uml.xsd} (doc/uml-class-diagram-plan.md, §2.1).
 *
 * <p><b>Algorithm</b>: the project, then each model with the display of the class diagrams and its elements, each one
 * in the package that owns it, the elements of a namespace by increasing identifier (the reader adds them in an order
 * where each one follows the elements it refers to, whatever their order in the document); then the notes of the
 * project, each one once with the elements it is attached to; then the diagrams, with the nodes, the edges (an n-ary
 * association: its diamond as a node, its lines as edges with their {@code end}; the dashed line of an association
 * class as the edge of the part {@code associationClass}) and the places of the notes. An optional value of the
 * schema is written only when it differs from its default.</p>
 *
 * <p>Stateless between two documents; an instance writes one document, confined to the thread that writes it.</p>
 */
final class ProjectWriter {

  /** The text of an unlimited bound, and of the multiplicity {@code *..*} of Slyum 5.x, written alone. */
  public static final String MANY = "*";
  /** The prefix of the namespace of UML. */
  private static final String UML = "uml";
  /** The prefix of the stereotypes of the standard profile of UML 2.5.1 (§22.3). */
  public static final String STANDARD_PROFILE = "StandardProfile::";
  /** The attribute holding a default value. */
  private static final String DEFAULT = "default";
  /** The attribute holding a visibility. */
  private static final String VISIBILITY = "visibility";
  /** The attribute holding a name. */
  private static final String NAME = "name";
  /** The attribute holding a type. */
  private static final String TYPE = "type";
  /** The attribute holding an identifier. */
  private static final String ID = "id";
  /** The attribute holding the identifier of the element shown or linked. */
  private static final String ELEMENT = "element";
  /** The attribute holding a reference to an element. */
  private static final String REF = "ref";
  /** The attribute holding a multiplicity. */
  private static final String MULTIPLICITY = "multiplicity";
  /** The attribute holding a stereotype. */
  private static final String STEREOTYPE = "stereotype";
  /** The element holding a constraint of a feature. */
  private static final String CONSTRAINT = "constraint";
  /** The element holding the name of a redefined feature. */
  private static final String REDEFINES = "redefines";

  /** The writer of the document. */
  private final XMLStreamWriter xml;

  /**
   * Prepares the writing of a document.
   *
   * @param xml the writer of the document.
   */
  private ProjectWriter(final XMLStreamWriter xml) {
    this.xml = xml;
  }

  /**
   * Writes a project.
   *
   * @param project the project.
   * @param out the stream receiving {@code project.xml}, left open.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  static void write(final Project project, final OutputStream out) throws XMLStreamException {
    final XMLStreamWriter xml = XMLOutputFactory.newFactory().createXMLStreamWriter(out, "UTF-8");
    try {
      new ProjectWriter(xml).project(project);
    } finally {
      xml.close();
    }
  }

  /**
   * Writes the document: the root, the description, the models, the notes and the diagrams.
   *
   * @param project the project.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void project(final Project project) throws XMLStreamException {
    xml.writeStartDocument("UTF-8", "1.0");
    xml.setDefaultNamespace(ProjectFormat.NAMESPACE);
    xml.setPrefix(UML, ProjectFormat.UML_NAMESPACE);
    xml.writeStartElement(ProjectFormat.NAMESPACE, "project");
    xml.writeDefaultNamespace(ProjectFormat.NAMESPACE);
    xml.writeNamespace(UML, ProjectFormat.UML_NAMESPACE);
    xml.writeAttribute("formatVersion", String.valueOf(ProjectFormat.FORMAT_VERSION));
    xml.writeAttribute(NAME, project.getName());
    if (!project.getAuthors().isEmpty()) {
      xml.writeAttribute("authors", project.getAuthors());
    }
    xml.writeAttribute("titleBlock", String.valueOf(project.hasTitleBlock()));
    if (project.getSelectedDiagram().isPresent()) {
      xml.writeAttribute("selectedDiagram",
                         String.valueOf(project.getDiagrams().indexOf(project.getSelectedDiagram().get())));
    }
    if (!project.getDescription().isEmpty()) {
      text("description", project.getDescription());
    }
    for (final UmlModel model : project.getModels()) {
      model(project, model);
    }
    for (final Note note : project.getNotes()) {
      note(note);
    }
    for (final Diagram diagram : project.getDiagrams()) {
      diagram(diagram);
    }
    xml.writeEndElement();
    xml.writeEndDocument();
  }

  /**
   * Writes an element of the project holding a text.
   *
   * @param name the name of the element.
   * @param text the text.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void text(final String name, final String text) throws XMLStreamException {
    xml.writeStartElement(ProjectFormat.NAMESPACE, name);
    xml.writeCharacters(text);
    xml.writeEndElement();
  }

  // *******************************************************************************************************************
  // Models
  // *******************************************************************************************************************

  /**
   * Writes a model: its display of the class diagrams and the elements the model itself owns, the packages with
   * their content.
   *
   * @param project the project, holding the display of the class diagrams.
   * @param model the model.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void model(final Project project, final UmlModel model) throws XMLStreamException {
    xml.writeStartElement(ProjectFormat.NAMESPACE, "model");
    xml.writeAttribute(ID, String.valueOf(model.getId()));
    xml.writeAttribute("notation", "uml");
    xml.writeAttribute(NAME, model.getName());
    display(project.getDisplay());
    owned(model, null);
    xml.writeEndElement();
  }

  /**
   * Writes the display of the class diagrams.
   *
   * @param display the display.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void display(final ClassDisplay display) throws XMLStreamException {
    empty("display");
    xml.writeAttribute("entities", display.entities().name());
    xml.writeAttribute("parameters", display.parameters().name());
    xml.writeAttribute("enumValues", String.valueOf(display.enumValues()));
    xml.writeAttribute("types", String.valueOf(display.types()));
  }

  /**
   * Writes the elements owned by a namespace, by increasing identifier.
   *
   * @param model the model.
   * @param namespace the package, or {@code null} for the model itself.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void owned(final UmlModel model, final UmlPackage namespace) throws XMLStreamException {
    final List<Element> elements = model.ownedElements(namespace).stream()
                                        .sorted(Comparator.comparingInt(Element::getId)).toList();
    for (final Element element : elements) {
      element(model, element);
    }
  }

  /**
   * Writes an element of a model.
   *
   * @param model the model.
   * @param element the element.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void element(final UmlModel model, final Element element) throws XMLStreamException {
    switch (element) {
      case UmlPackage umlPackage -> {
        start("package", umlPackage);
        owned(model, umlPackage);
        xml.writeEndElement();
      }
      case Classifier classifier -> classifier(classifier);
      case Relationship relationship -> relationship(relationship);
      case Constraint constraint -> constraint(constraint);
      case GeneralizationSet set -> generalizationSet(set);
      case TemplateBinding binding -> templateBinding(binding);
    }
  }

  /**
   * Starts an element of UML with its identifier and its name.
   *
   * @param name the name of the element of the document.
   * @param element the element of the model.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void start(final String name, final Element element) throws XMLStreamException {
    xml.writeStartElement(ProjectFormat.UML_NAMESPACE, name);
    xml.writeAttribute(ID, String.valueOf(element.getId()));
    xml.writeAttribute(NAME, element.getName());
  }

  /**
   * Starts an element of UML without content.
   *
   * @param name the name of the element.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void empty(final String name) throws XMLStreamException {
    xml.writeEmptyElement(ProjectFormat.UML_NAMESPACE, name);
  }

  /**
   * Starts an element of UML with content.
   *
   * @param name the name of the element.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void open(final String name) throws XMLStreamException {
    xml.writeStartElement(ProjectFormat.UML_NAMESPACE, name);
  }

  // *******************************************************************************************************************
  // Classifiers and features
  // *******************************************************************************************************************

  /**
   * Writes a classifier with its template parameters and its features.
   *
   * @param classifier the classifier.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void classifier(final Classifier classifier) throws XMLStreamException {
    switch (classifier) {
      case Enumeration enumeration -> enumeration(enumeration);
      case UmlClass umlClass -> umlClass(umlClass);
      case Interface umlInterface -> structured("interface", umlInterface);
      case PrimitiveType primitive -> structured("primitiveType", primitive);
      case DataType dataType -> structured("dataType", dataType);
      case Signal signal -> structured("signal", signal);
    }
    xml.writeEndElement();
  }

  /**
   * Writes an enumeration, left open: its template parameters and its literals.
   *
   * @param enumeration the enumeration.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void enumeration(final Enumeration enumeration) throws XMLStreamException {
    start("enumeration", enumeration);
    templateParameters(enumeration);
    for (final EnumerationLiteral literal : enumeration.getLiterals()) {
      empty("enumerationLiteral");
      xml.writeAttribute(NAME, literal.getName());
    }
  }

  /**
   * Writes a class or an association class, left open: its attributes, operations, receptions and ports, and the two
   * ends of the association of an association class.
   *
   * @param umlClass the class.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void umlClass(final UmlClass umlClass) throws XMLStreamException {
    structured(umlClass instanceof AssociationClass ? "associationClass" : "class", umlClass);
    for (final Reception reception : umlClass.getReceptions()) {
      open("reception");
      xml.writeAttribute(NAME, reception.getName());
      visibility(reception.getVisibility());
      parameters(reception.getParameters());
      xml.writeEndElement();
    }
    for (final Port port : umlClass.getPorts()) {
      port(port);
    }
    if (umlClass instanceof AssociationClass associationClass) {
      for (final Property end : associationClass.getAssociation().getMemberEnds()) {
        property("memberEnd", end);
      }
    }
  }

  /**
   * Writes a classifier with attributes and operations, left open.
   *
   * @param name the name of the element.
   * @param classifier the classifier.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void structured(final String name, final SimpleClassifier classifier) throws XMLStreamException {
    start(name, classifier);
    visibility(classifier.getVisibility());
    xml.writeAttribute("abstract", String.valueOf(classifier.isAbstract()));
    if (classifier instanceof UmlClass umlClass && umlClass.isActive()) {
      xml.writeAttribute("active", "true");
    }
    templateParameters(classifier);
    for (final Property property : classifier.getAttributes()) {
      property("property", property);
    }
    for (final Operation operation : classifier.getOperations()) {
      operation(operation);
    }
  }

  /**
   * Writes the template parameters of a classifier.
   *
   * @param classifier the classifier.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void templateParameters(final Classifier classifier) throws XMLStreamException {
    for (final TemplateParameter parameter : classifier.getTemplateParameters()) {
      empty("templateParameter");
      xml.writeAttribute(NAME, parameter.name());
      optional(TYPE, parameter.type(), "");
      optional(DEFAULT, parameter.defaultValue(), "");
    }
  }

  /**
   * Writes a visibility, in lower case.
   *
   * @param visibility the visibility.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void visibility(final Visibility visibility) throws XMLStreamException {
    xml.writeAttribute(VISIBILITY, lower(visibility));
  }

  /**
   * Returns the value of an enumeration in lower case, as the schema writes it.
   *
   * @param value the value.
   *
   * @return its name in lower case.
   */
  private static String lower(final Enum<?> value) {
    return value.name().toLowerCase(Locale.ROOT);
  }

  /**
   * Writes an attribute of the document when its value differs from its default.
   *
   * @param name the name of the attribute.
   * @param value the value.
   * @param byDefault the default value of the schema.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void optional(final String name, final String value, final String byDefault) throws XMLStreamException {
    if (!value.equals(byDefault)) {
      xml.writeAttribute(name, value);
    }
  }

  /**
   * Writes a boolean attribute of the document when it differs from its default.
   *
   * @param name the name of the attribute.
   * @param value the value.
   * @param byDefault the default value of the schema.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void flag(final String name, final boolean value, final boolean byDefault) throws XMLStreamException {
    if (value != byDefault) {
      xml.writeAttribute(name, String.valueOf(value));
    }
  }

  /**
   * Writes a property: an attribute, an end of an association or a qualifier.
   *
   * @param name the name of the element: {@code property}, {@code memberEnd} or {@code qualifier}.
   * @param property the property.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void property(final String name, final Property property) throws XMLStreamException {
    open(name);
    xml.writeAttribute(NAME, property.getName());
    visibility(property.getVisibility());
    xml.writeAttribute(TYPE, property.isEnd() ? String.valueOf(property.getEndType().getId())
                                              : property.getType().text());
    multiplicity(property.getMultiplicity(), property.isOrdered(), property.isUnique());
    optional(DEFAULT, property.getDefaultValue(), "");
    flag("static", property.isStatic(), false);
    flag("readOnly", property.isReadOnly(), false);
    flag("derived", property.isDerived(), false);
    flag("union", property.isDerivedUnion(), false);
    flag(ID, property.isId(), false);
    if (property.getAggregation() != AggregationKind.NONE) {
      xml.writeAttribute("aggregation", property.getAggregation() == AggregationKind.AGGREGATION ? "shared"
                                                                                                 : "composite");
    }
    if (property.isEnd()) {
      flag("navigable", property.isNavigable(), true);
    }
    names(REDEFINES, property.getRedefined());
    names("subsets", property.getSubsetted());
    texts(property.getConstraints());
    for (final Property qualifier : property.getQualifiers()) {
      property("qualifier", qualifier);
    }
    xml.writeEndElement();
  }

  /**
   * Writes the multiplicity of an element and whether its values are ordered and unique.
   *
   * @param multiplicity the multiplicity.
   * @param ordered {@code true} for ordered values.
   * @param unique {@code true} for values without duplicate.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void multiplicity(final Multiplicity multiplicity, final boolean ordered, final boolean unique)
      throws XMLStreamException {
    optional(MULTIPLICITY, multiplicity.toString(), Multiplicity.ONE.toString());
    flag("ordered", ordered, false);
    flag("unique", unique, true);
  }

  /**
   * Writes names as elements with an attribute {@code name}.
   *
   * @param element the name of the elements.
   * @param names the names.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void names(final String element, final List<String> names) throws XMLStreamException {
    for (final String name : names) {
      empty(element);
      xml.writeAttribute(NAME, name);
    }
  }

  /**
   * Writes the constraints of a feature, each one an element holding its text.
   *
   * @param constraints the constraints.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void texts(final List<String> constraints) throws XMLStreamException {
    for (final String constraint : constraints) {
      open(CONSTRAINT);
      xml.writeCharacters(constraint);
      xml.writeEndElement();
    }
  }

  /**
   * Writes an operation: a constructor is an operation with the stereotype «Create» whose result is its class.
   *
   * @param operation the operation.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void operation(final Operation operation) throws XMLStreamException {
    open("operation");
    xml.writeAttribute(NAME, operation.getName());
    visibility(operation.getVisibility());
    flag("static", operation.isStatic(), false);
    flag("abstract", operation.isAbstract(), false);
    flag("query", operation.isQuery(), false);
    if (operation.isConstructor()) {
      xml.writeAttribute(STEREOTYPE, STANDARD_PROFILE + StandardStereotype.CREATE.keyword());
    }
    optional("parametersView", operation.getParametersView().name(), "DEFAULT");
    parameters(operation.getParameters());
    final String result = operation.isConstructor() ? operation.getOwner().getName()
                                                    : operation.getReturnType().text();
    if (operation.isConstructor() || !Type.VOID.text().equals(result)) {
      empty("result");
      xml.writeAttribute(TYPE, result);
      multiplicity(operation.getResultMultiplicity(), operation.isResultOrdered(), operation.isResultUnique());
    }
    for (final Type raised : operation.getRaisedExceptions()) {
      empty("raisedException");
      xml.writeAttribute(NAME, raised.text());
    }
    names(REDEFINES, operation.getRedefined());
    texts(operation.getConstraints());
    xml.writeEndElement();
  }

  /**
   * Writes parameters.
   *
   * @param parameters the parameters.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void parameters(final List<Parameter> parameters) throws XMLStreamException {
    for (final Parameter parameter : parameters) {
      empty("parameter");
      xml.writeAttribute(NAME, parameter.name());
      xml.writeAttribute(TYPE, parameter.type().text());
      if (parameter.direction() != ParameterDirectionKind.IN) {
        xml.writeAttribute("direction", parameter.direction().keyword());
      }
      multiplicity(parameter.multiplicity(), parameter.has(ParameterProperty.ORDERED),
                   !parameter.has(ParameterProperty.NONUNIQUE));
      optional(DEFAULT, parameter.defaultValue(), "");
      flag("exception", parameter.has(ParameterProperty.EXCEPTION), false);
      flag("stream", parameter.has(ParameterProperty.STREAM), false);
    }
  }

  /**
   * Writes a port.
   *
   * @param port the port.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void port(final Port port) throws XMLStreamException {
    empty("port");
    xml.writeAttribute(NAME, port.getName());
    xml.writeAttribute(TYPE, port.getType().text());
    visibility(port.getVisibility());
    optional(MULTIPLICITY, port.getMultiplicity().toString(), Multiplicity.ONE.toString());
    flag("service", port.isService(), true);
    flag("behavior", port.isBehavior(), false);
    flag("conjugated", port.isConjugated(), false);
  }

  // *******************************************************************************************************************
  // Relationships and other elements
  // *******************************************************************************************************************

  /**
   * Writes a relationship.
   *
   * @param relationship the relationship.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void relationship(final Relationship relationship) throws XMLStreamException {
    switch (relationship) {
      case Association association -> association(association);
      case Generalization generalization -> link("generalization", generalization, "specific",
                                                 generalization.getSpecific(), "general", generalization.getGeneral());
      case Nesting nesting -> link("nesting", nesting, "nested", nesting.getNestedClassifier(), "nesting",
                                   nesting.getNestingClassifier());
      case Dependency dependency -> dependency(dependency);
    }
  }

  /**
   * Writes an association with its member ends.
   *
   * @param association the association.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void association(final Association association) throws XMLStreamException {
    start("association", association);
    for (final Property end : association.getMemberEnds()) {
      property("memberEnd", end);
    }
    xml.writeEndElement();
  }

  /**
   * Writes a relationship between two classifiers named by two attributes: a generalization or a nesting.
   *
   * @param name the name of the element.
   * @param relationship the relationship.
   * @param first the attribute of the first classifier.
   * @param firstClassifier the first classifier.
   * @param second the attribute of the second classifier.
   * @param secondClassifier the second classifier.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void link(final String name, final Relationship relationship, final String first,
                    final Classifier firstClassifier, final String second, final Classifier secondClassifier)
      throws XMLStreamException {
    empty(name);
    xml.writeAttribute(ID, String.valueOf(relationship.getId()));
    xml.writeAttribute(first, String.valueOf(firstClassifier.getId()));
    xml.writeAttribute(second, String.valueOf(secondClassifier.getId()));
  }

  /**
   * Writes a dependency of any kind, its element named by its kind, with its stereotype, its clients and its
   * suppliers.
   *
   * @param dependency the dependency.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void dependency(final Dependency dependency) throws XMLStreamException {
    start(switch (dependency) {
      case Usage _ -> "usage";
      case InterfaceRealization _ -> "interfaceRealization";
      case Substitution _ -> "substitution";
      case Realization _ -> "realization";
      case Abstraction _ -> "abstraction";
      default -> "dependency";
    }, dependency);
    final StandardStereotype stereotype = switch (dependency) {
      case Usage usage -> usage.getStereotype();
      case Abstraction abstraction -> abstraction.getStereotype();
      default -> null;
    };
    if (stereotype != null) {
      xml.writeAttribute(STEREOTYPE, STANDARD_PROFILE + stereotype.keyword());
    }
    references("client", dependency.getClients());
    references("supplier", dependency.getSuppliers());
    xml.writeEndElement();
  }

  /**
   * Writes references to elements.
   *
   * @param name the name of the elements of the document.
   * @param elements the elements referred to.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void references(final String name, final List<? extends Element> elements) throws XMLStreamException {
    for (final Element element : elements) {
      empty(name);
      xml.writeAttribute(REF, String.valueOf(element.getId()));
    }
  }

  /**
   * Writes a constraint.
   *
   * @param constraint the constraint.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void constraint(final Constraint constraint) throws XMLStreamException {
    open(CONSTRAINT);
    xml.writeAttribute(ID, String.valueOf(constraint.getId()));
    optional(NAME, constraint.getName(), "");
    xml.writeAttribute("specification", constraint.getSpecification());
    references("constrained", constraint.getConstrainedElements());
    xml.writeEndElement();
  }

  /**
   * Writes a generalization set.
   *
   * @param set the set.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void generalizationSet(final GeneralizationSet set) throws XMLStreamException {
    open("generalizationSet");
    xml.writeAttribute(ID, String.valueOf(set.getId()));
    optional(NAME, set.getName(), "");
    flag("covering", set.isCovering(), false);
    flag("disjoint", set.isDisjoint(), false);
    if (set.getPowertype() != null) {
      xml.writeAttribute("powertype", String.valueOf(set.getPowertype().getId()));
    }
    references("generalization", set.getGeneralizations());
    xml.writeEndElement();
  }

  /**
   * Writes a template binding.
   *
   * @param binding the binding.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void templateBinding(final TemplateBinding binding) throws XMLStreamException {
    open("templateBinding");
    xml.writeAttribute(ID, String.valueOf(binding.getId()));
    xml.writeAttribute("bound", String.valueOf(binding.getBound().getId()));
    xml.writeAttribute("template", String.valueOf(binding.getTemplate().getId()));
    for (final TemplateParameterSubstitution substitution : binding.getSubstitutions()) {
      empty("substitution");
      xml.writeAttribute("formal", substitution.formal());
      xml.writeAttribute("actual", substitution.actual());
    }
    xml.writeEndElement();
  }

  // *******************************************************************************************************************
  // Notes and diagrams
  // *******************************************************************************************************************

  /**
   * Writes a note of the project: its text and the elements it is attached to.
   *
   * @param note a copy of the note.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void note(final Note note) throws XMLStreamException {
    xml.writeStartElement(ProjectFormat.NAMESPACE, "note");
    xml.writeAttribute(ID, String.valueOf(note.id()));
    text("text", note.text());
    for (final Note.Link link : note.links()) {
      xml.writeEmptyElement(ProjectFormat.NAMESPACE, "link");
      xml.writeAttribute(ELEMENT, String.valueOf(link.elementId()));
    }
    xml.writeEndElement();
  }

  /**
   * Writes a diagram: its nodes, its edges and the places of its notes.
   *
   * @param diagram the diagram.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void diagram(final Diagram diagram) throws XMLStreamException {
    xml.writeStartElement(ProjectFormat.NAMESPACE, "diagram");
    xml.writeAttribute(NAME, diagram.getName());
    xml.writeAttribute(TYPE, diagram.getType().id());
    xml.writeAttribute("model", String.valueOf(diagram.getModelId()));
    optional("version", diagram.getVersion(), "");
    xml.writeAttribute("open", String.valueOf(diagram.isOpen()));
    xml.writeAttribute("grid", String.valueOf(diagram.getGridSize()));
    for (final Map.Entry<Integer, NodeLayout> node : diagram.getNodes().entrySet()) {
      final NodeLayout layout = node.getValue();
      startNode(node.getKey(), layout.bounds(), layout.color());
      final ClassifierDisplay display = layout.display();
      empty("compartments");
      xml.writeAttribute("useDefault", String.valueOf(display.useDefault()));
      xml.writeAttribute("attributes", String.valueOf(display.attributes()));
      xml.writeAttribute("operations", String.valueOf(display.methods()));
      xml.writeAttribute("literals", display.enumValues().name());
      xml.writeEndElement();
    }
    for (final Map.Entry<Integer, MultiLayout> multi : diagram.getMultis().entrySet()) {
      startNode(multi.getKey(), multi.getValue().bounds(), multi.getValue().color());
      xml.writeEndElement();
    }
    for (final Map.Entry<Integer, EdgeLayout> edge : diagram.getEdges().entrySet()) {
      route("edge", Math.abs(edge.getKey()), edge.getValue(), edge.getKey() < 0 ? "associationClass" : null, 0);
    }
    for (final Map.Entry<Integer, MultiLayout> multi : diagram.getMultis().entrySet()) {
      for (final Map.Entry<Integer, EdgeLayout> line : multi.getValue().lines().entrySet()) {
        route("edge", multi.getKey(), line.getValue(), null, line.getKey());
      }
    }
    for (final Note note : diagram.getNotes()) {
      xml.writeStartElement(ProjectFormat.NAMESPACE, "note");
      xml.writeAttribute(REF, String.valueOf(note.id()));
      bounds(note.bounds());
      color(note.color());
      for (final Note.Link link : note.links()) {
        route("link", link.elementId(), link.route(), null, 0);
      }
      xml.writeEndElement();
    }
    xml.writeEndElement();
  }

  /**
   * Starts a node, left open.
   *
   * @param element the identifier of the element.
   * @param bounds the bounds.
   * @param color the colour.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void startNode(final int element, final Rectangle bounds, final Rgb color) throws XMLStreamException {
    xml.writeStartElement(ProjectFormat.NAMESPACE, "node");
    xml.writeAttribute(ELEMENT, String.valueOf(element));
    bounds(bounds);
    color(color);
  }

  /**
   * Writes a route: an edge or a link of a note.
   *
   * @param name the name of the element of the document.
   * @param element the identifier of the element of the line.
   * @param edge the layout of the line.
   * @param part the part of the element, or {@code null}.
   * @param end the identifier of the classifier at the end of a line of an n-ary association, or 0.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void route(final String name, final int element, final EdgeLayout edge, final String part, final int end)
      throws XMLStreamException {
    xml.writeStartElement(ProjectFormat.NAMESPACE, name);
    xml.writeAttribute(ELEMENT, String.valueOf(element));
    if (end > 0) {
      xml.writeAttribute("end", String.valueOf(end));
    }
    if (part != null) {
      xml.writeAttribute("part", part);
    }
    color(edge.color());
    for (final Point point : edge.points()) {
      xml.writeEmptyElement(ProjectFormat.NAMESPACE, "point");
      xml.writeAttribute("x", String.valueOf(point.x()));
      xml.writeAttribute("y", String.valueOf(point.y()));
    }
    if (edge.label() != null) {
      box("label", edge.label());
    }
    for (final Rectangle role : edge.roles()) {
      box("role", role);
    }
    for (final Rectangle multiplicity : edge.multiplicities()) {
      box(MULTIPLICITY, multiplicity);
    }
    xml.writeEndElement();
  }

  /**
   * Writes a box of a label.
   *
   * @param name the name of the element.
   * @param bounds the bounds.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void box(final String name, final Rectangle bounds) throws XMLStreamException {
    xml.writeEmptyElement(ProjectFormat.NAMESPACE, name);
    bounds(bounds);
  }

  /**
   * Writes the bounds of a box.
   *
   * @param bounds the bounds.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void bounds(final Rectangle bounds) throws XMLStreamException {
    xml.writeAttribute("x", String.valueOf(bounds.x()));
    xml.writeAttribute("y", String.valueOf(bounds.y()));
    xml.writeAttribute("width", String.valueOf(bounds.width()));
    xml.writeAttribute("height", String.valueOf(bounds.height()));
  }

  /**
   * Writes a colour.
   *
   * @param color the colour.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void color(final Rgb color) throws XMLStreamException {
    xml.writeAttribute("color", color.toHex());
  }

}
