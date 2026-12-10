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
import ch.heig.sipa.slyum.model.uml.Association;
import ch.heig.sipa.slyum.model.uml.AssociationClass;
import ch.heig.sipa.slyum.model.uml.Attribute;
import ch.heig.sipa.slyum.model.uml.Binary;
import ch.heig.sipa.slyum.model.uml.ClassDisplay;
import ch.heig.sipa.slyum.model.uml.ClassEntity;
import ch.heig.sipa.slyum.model.uml.ClassModel;
import ch.heig.sipa.slyum.model.uml.Dependency;
import ch.heig.sipa.slyum.model.uml.Entity;
import ch.heig.sipa.slyum.model.uml.EnumEntity;
import ch.heig.sipa.slyum.model.uml.EnumValue;
import ch.heig.sipa.slyum.model.uml.Inheritance;
import ch.heig.sipa.slyum.model.uml.InnerClass;
import ch.heig.sipa.slyum.model.uml.InterfaceEntity;
import ch.heig.sipa.slyum.model.uml.Method;
import ch.heig.sipa.slyum.model.uml.Multi;
import ch.heig.sipa.slyum.model.uml.Multiplicity;
import ch.heig.sipa.slyum.model.uml.Parameter;
import ch.heig.sipa.slyum.model.uml.Relation;
import ch.heig.sipa.slyum.model.uml.Role;
import ch.heig.sipa.slyum.model.uml.SimpleEntity;
import ch.heig.sipa.slyum.model.uml.UmlElement;

import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;

/**
 * Writes {@code project.xml}, the main entry of the project format ({@link ProjectFormat}), described by
 * {@code project.xsd}.
 *
 * <p><b>Order of the model</b>: an element is written after the elements it refers to, so that the reader adds each
 * one to the model as it reads it: the classifiers but the association classes, the associations whose ends are not
 * association classes, the association classes, then the other relations; inside each group, by identifier, so that
 * the same project is always written the same way (issue #96: files under version control).</p>
 *
 * <p>Stateless, safe for concurrent use; a project must not change while it is written.</p>
 */
final class ProjectWriter {

  /** The value of an unlimited bound of a multiplicity. */
  public static final String MANY = "*";
  /** The attribute holding a visibility. */
  private static final String VISIBILITY = "visibility";
  /** The attribute holding the identifier of an element of the model shown or linked. */
  private static final String ELEMENT = "element";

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
   * @param out the stream receiving the document, in UTF-8; it is not closed.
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
   * Writes the document.
   *
   * @param project the project.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void project(final Project project) throws XMLStreamException {
    xml.writeStartDocument("UTF-8", "1.0");
    xml.writeStartElement("project");
    xml.writeDefaultNamespace(ProjectFormat.NAMESPACE);
    xml.writeAttribute("formatVersion", String.valueOf(ProjectFormat.FORMAT_VERSION));
    xml.writeAttribute("name", project.getName());
    if (!project.getAuthors().isEmpty()) {
      xml.writeAttribute("authors", project.getAuthors());
    }
    xml.writeAttribute("titleBlock", String.valueOf(project.hasTitleBlock()));
    if (!project.getDescription().isEmpty()) {
      xml.writeStartElement("description");
      xml.writeCharacters(project.getDescription());
      xml.writeEndElement();
    }
    display(project.getDisplay());
    model(project.getModel());
    for (final Diagram diagram : project.getDiagrams()) {
      diagram(diagram);
    }
    xml.writeEndElement();
    xml.writeEndDocument();
  }

  /**
   * Writes the display of the project.
   *
   * @param display the display.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void display(final ClassDisplay display) throws XMLStreamException {
    xml.writeEmptyElement("display");
    xml.writeAttribute("entities", display.entities().name());
    xml.writeAttribute("parameters", display.parameters().name());
    xml.writeAttribute("enumValues", String.valueOf(display.enumValues()));
    xml.writeAttribute("types", String.valueOf(display.types()));
  }

  /**
   * Writes the model, each element after the elements it refers to, so that the reader adds them in the order of the
   * document: the classifiers that are not association classes, then the associations between them, then, pass after
   * pass, the association classes and the other relations whose references are written (an association class after
   * its association, a relation after its classifiers, an association class being one of them). Within each group and
   * pass, the elements are sorted by identifier, so that the same project always gives the same document; the model
   * has no cycle of association classes, so every element is written within as many passes as there are elements.
   *
   * @param model the model.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void model(final ClassModel model) throws XMLStreamException {
    xml.writeStartElement("model");
    final Set<UmlElement> written = new HashSet<>();
    final List<UmlElement> pending = new ArrayList<>(sorted(model.elementsOf(AssociationClass.class)));
    for (final Entity entity : sorted(model.getEntities())) {
      if (!(entity instanceof AssociationClass)) {
        entity(entity);
        written.add(entity);
      }
    }
    final List<UmlElement> later = new ArrayList<>();
    for (final Relation relation : sorted(model.getRelations())) {
      if (relation instanceof Association && written.containsAll(relation.getEntities())) {
        relation(relation);
        written.add(relation);
      } else {
        later.add(relation);
      }
    }
    pending.addAll(later);
    final int passes = pending.size();
    for (int pass = 0; pass < passes && !pending.isEmpty(); pass++) {
      final Iterator<UmlElement> iterator = pending.iterator();
      while (iterator.hasNext()) {
        final UmlElement element = iterator.next();
        if (written.containsAll(references(element))) {
          write(element);
          written.add(element);
          iterator.remove();
        }
      }
    }
    xml.writeEndElement();
  }

  /**
   * Returns the elements an element of the last passes refers to.
   *
   * @param element an association class or a relation.
   *
   * @return the association of an association class, the classifiers of a relation.
   */
  private static List<? extends UmlElement> references(final UmlElement element) {
    return element instanceof AssociationClass associationClass ? List.of(associationClass.getAssociation())
                                                                 : ((Relation) element).getEntities();
  }

  /**
   * Writes an association class or a relation.
   *
   * @param element the element.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void write(final UmlElement element) throws XMLStreamException {
    if (element instanceof AssociationClass associationClass) {
      entity(associationClass);
    } else {
      relation((Relation) element);
    }
  }

  /**
   * Sorts elements by identifier.
   *
   * @param elements the elements.
   * @param <T> the type of the elements.
   *
   * @return the elements, by increasing identifier.
   */
  private static <T extends UmlElement> List<T> sorted(final List<T> elements) {
    return elements.stream().sorted(Comparator.comparingInt(UmlElement::getId)).toList();
  }

  /**
   * Writes a classifier with its members.
   *
   * @param entity the classifier.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void entity(final Entity entity) throws XMLStreamException {
    switch (entity) {
      case EnumEntity enumeration -> enumeration(enumeration);
      case AssociationClass associationClass -> {
        startClassifier("associationClass", associationClass);
        xml.writeAttribute("association", String.valueOf(associationClass.getAssociation().getId()));
        members(associationClass);
      }
      case InterfaceEntity interfaceEntity -> {
        startClassifier("interface", interfaceEntity);
        members(interfaceEntity);
      }
      case ClassEntity classEntity -> {
        startClassifier("class", classEntity);
        members(classEntity);
      }
    }
    xml.writeEndElement();
  }

  /**
   * Starts the element of an enumeration and writes its literals; the element is left open.
   *
   * @param enumeration the enumeration.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void enumeration(final EnumEntity enumeration) throws XMLStreamException {
    xml.writeStartElement("enumeration");
    xml.writeAttribute("id", String.valueOf(enumeration.getId()));
    xml.writeAttribute("name", enumeration.getName());
    for (final EnumValue value : enumeration.getValues()) {
      xml.writeStartElement("literal");
      xml.writeCharacters(value.getValue());
      xml.writeEndElement();
    }
  }

  /**
   * Starts the element of a classifier with attributes and operations.
   *
   * @param name the name of the element.
   * @param entity the classifier.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void startClassifier(final String name, final SimpleEntity entity) throws XMLStreamException {
    xml.writeStartElement(name);
    xml.writeAttribute("id", String.valueOf(entity.getId()));
    xml.writeAttribute("name", entity.getName());
    xml.writeAttribute(VISIBILITY, entity.getVisibility().name());
    xml.writeAttribute("abstract", String.valueOf(entity.isAbstract()));
  }

  /**
   * Writes the attributes and the operations of a classifier.
   *
   * @param entity the classifier.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void members(final SimpleEntity entity) throws XMLStreamException {
    for (final Attribute attribute : entity.getAttributes()) {
      xml.writeEmptyElement("attribute");
      xml.writeAttribute("name", attribute.getName());
      xml.writeAttribute("type", attribute.getType().text());
      xml.writeAttribute(VISIBILITY, attribute.getVisibility().name());
      xml.writeAttribute("static", String.valueOf(attribute.isStatic()));
      xml.writeAttribute("constant", String.valueOf(attribute.isConstant()));
      xml.writeAttribute("default", attribute.getDefaultValue());
    }
    for (final Method method : entity.getMethods()) {
      xml.writeStartElement("method");
      xml.writeAttribute("name", method.getName());
      xml.writeAttribute("returnType", method.getReturnType().text());
      xml.writeAttribute(VISIBILITY, method.getVisibility().name());
      xml.writeAttribute("static", String.valueOf(method.isStatic()));
      xml.writeAttribute("abstract", String.valueOf(method.isAbstract()));
      xml.writeAttribute("constructor", String.valueOf(method.isConstructor()));
      xml.writeAttribute("parameters", method.getParametersView().name());
      for (final Parameter parameter : method.getParameters()) {
        xml.writeEmptyElement("parameter");
        xml.writeAttribute("name", parameter.name());
        xml.writeAttribute("type", parameter.type().text());
      }
      xml.writeEndElement();
    }
  }

  /**
   * Writes a relation.
   *
   * @param relation the relation.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void relation(final Relation relation) throws XMLStreamException {
    switch (relation) {
      case Binary binary -> binary(binary);
      case Multi multi -> multi(multi);
      case Inheritance inheritance -> parentChild("inheritance", inheritance.getId(), inheritance.getChild(),
                                                  inheritance.getParent());
      case InnerClass inner -> parentChild("innerClass", inner.getId(), inner.getChild(), inner.getParent());
      case Dependency dependency -> dependency(dependency);
    }
  }

  /**
   * Writes a binary association: its kind, its navigation and its two roles.
   *
   * @param binary the association.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void binary(final Binary binary) throws XMLStreamException {
    xml.writeStartElement("binary");
    association(binary);
    xml.writeAttribute("kind", binary.getKind().name());
    xml.writeAttribute("navigation", binary.getNavigation().name());
    roles(binary);
    xml.writeEndElement();
  }

  /**
   * Writes an n-ary association and its roles.
   *
   * @param multi the association.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void multi(final Multi multi) throws XMLStreamException {
    xml.writeStartElement("multi");
    association(multi);
    roles(multi);
    xml.writeEndElement();
  }

  /**
   * Writes a dependency: its source, its target and its label.
   *
   * @param dependency the dependency.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void dependency(final Dependency dependency) throws XMLStreamException {
    xml.writeEmptyElement("dependency");
    xml.writeAttribute("id", String.valueOf(dependency.getId()));
    xml.writeAttribute("source", String.valueOf(dependency.getSource().getId()));
    xml.writeAttribute("target", String.valueOf(dependency.getTarget().getId()));
    xml.writeAttribute("label", dependency.getLabel());
  }

  /**
   * Writes the identifier and the name of an association.
   *
   * @param association the association.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void association(final Association association) throws XMLStreamException {
    xml.writeAttribute("id", String.valueOf(association.getId()));
    xml.writeAttribute("name", association.getName());
  }

  /**
   * Writes the roles of an association.
   *
   * @param association the association.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void roles(final Association association) throws XMLStreamException {
    for (final Role role : association.getRoles()) {
      xml.writeEmptyElement("role");
      xml.writeAttribute("entity", String.valueOf(role.getEntity().getId()));
      xml.writeAttribute("name", role.getName());
      xml.writeAttribute(VISIBILITY, role.getVisibility().name());
      xml.writeAttribute("lower", bound(role.getMultiplicity().lower()));
      xml.writeAttribute("upper", bound(role.getMultiplicity().upper()));
    }
  }

  /**
   * Writes a bound of a multiplicity.
   *
   * @param bound the bound.
   *
   * @return the bound, or {@value #MANY} for an unlimited bound.
   */
  private static String bound(final int bound) {
    return bound == Multiplicity.MANY ? MANY : String.valueOf(bound);
  }

  /**
   * Writes a generalization or an inner class.
   *
   * @param name the name of the element.
   * @param id the identifier of the relation.
   * @param child the child.
   * @param parent the parent.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void parentChild(final String name, final int id, final Entity child, final Entity parent)
      throws XMLStreamException {
    xml.writeEmptyElement(name);
    xml.writeAttribute("id", String.valueOf(id));
    xml.writeAttribute("child", String.valueOf(child.getId()));
    xml.writeAttribute("parent", String.valueOf(parent.getId()));
  }

  /**
   * Writes a diagram.
   *
   * @param diagram the diagram.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void diagram(final Diagram diagram) throws XMLStreamException {
    xml.writeStartElement("diagram");
    xml.writeAttribute("name", diagram.getName());
    xml.writeAttribute("type", diagram.getType().id());
    if (!diagram.getVersion().isEmpty()) {
      xml.writeAttribute("version", diagram.getVersion());
    }
    xml.writeAttribute("open", String.valueOf(diagram.isOpen()));
    xml.writeAttribute("grid", String.valueOf(diagram.getGridSize()));
    for (final Map.Entry<Integer, NodeLayout> node : diagram.getNodes().entrySet()) {
      final NodeLayout layout = node.getValue();
      xml.writeEmptyElement("node");
      xml.writeAttribute(ELEMENT, String.valueOf(node.getKey()));
      bounds(layout.bounds());
      color(layout.color());
      xml.writeAttribute("useDefault", String.valueOf(layout.display().useDefault()));
      xml.writeAttribute("attributes", String.valueOf(layout.display().attributes()));
      xml.writeAttribute("methods", String.valueOf(layout.display().methods()));
      xml.writeAttribute("enumValues", layout.display().enumValues().name());
    }
    for (final Map.Entry<Integer, EdgeLayout> edge : diagram.getEdges().entrySet()) {
      route("edge", ELEMENT, edge.getKey(), edge.getValue());
    }
    for (final Map.Entry<Integer, MultiLayout> multi : diagram.getMultis().entrySet()) {
      xml.writeStartElement("multi");
      xml.writeAttribute(ELEMENT, String.valueOf(multi.getKey()));
      bounds(multi.getValue().bounds());
      color(multi.getValue().color());
      for (final Map.Entry<Integer, EdgeLayout> line : multi.getValue().lines().entrySet()) {
        route("line", "entity", line.getKey(), line.getValue());
      }
      xml.writeEndElement();
    }
    for (final Note note : diagram.getNotes()) {
      xml.writeStartElement("note");
      xml.writeAttribute("id", String.valueOf(note.id()));
      bounds(note.bounds());
      color(note.color());
      xml.writeStartElement("text");
      xml.writeCharacters(note.text());
      xml.writeEndElement();
      for (final Note.Link link : note.links()) {
        route("link", ELEMENT, link.elementId(), link.route());
      }
      xml.writeEndElement();
    }
    xml.writeEndElement();
  }

  /**
   * Writes the route and the labels of a link.
   *
   * @param name the name of the element.
   * @param key the name of the attribute of the identifier.
   * @param id the identifier of the element linked.
   * @param edge the layout of the link.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void route(final String name, final String key, final int id, final EdgeLayout edge)
      throws XMLStreamException {
    xml.writeStartElement(name);
    xml.writeAttribute(key, String.valueOf(id));
    color(edge.color());
    for (final Point point : edge.points()) {
      xml.writeEmptyElement("point");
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
      box("multiplicity", multiplicity);
    }
    xml.writeEndElement();
  }

  /**
   * Writes an empty element holding bounds.
   *
   * @param name the name of the element.
   * @param bounds the bounds.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void box(final String name, final Rectangle bounds) throws XMLStreamException {
    xml.writeEmptyElement(name);
    bounds(bounds);
  }

  /**
   * Writes the attributes of bounds.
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
   * Writes the attribute of a colour.
   *
   * @param color the colour.
   *
   * @throws XMLStreamException if the document cannot be written.
   */
  private void color(final Rgb color) throws XMLStreamException {
    xml.writeAttribute("color", color.toHex());
  }

}
