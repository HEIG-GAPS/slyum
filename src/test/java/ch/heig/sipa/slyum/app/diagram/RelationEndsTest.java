package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.EdgeLayout;
import ch.heig.sipa.slyum.model.project.NodeLayout;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.uml.AggregationKind;
import ch.heig.sipa.slyum.model.uml.AssociationClass;
import ch.heig.sipa.slyum.model.uml.Binary;
import ch.heig.sipa.slyum.model.uml.Classifier;
import ch.heig.sipa.slyum.model.uml.ClassifierDisplay;
import ch.heig.sipa.slyum.model.uml.Dependency;
import ch.heig.sipa.slyum.model.uml.Enumeration;
import ch.heig.sipa.slyum.model.uml.Generalization;
import ch.heig.sipa.slyum.model.uml.Interface;
import ch.heig.sipa.slyum.model.uml.InterfaceRealization;
import ch.heig.sipa.slyum.model.uml.ModelException;
import ch.heig.sipa.slyum.model.uml.Nesting;
import ch.heig.sipa.slyum.model.uml.Relationship;
import ch.heig.sipa.slyum.model.uml.UmlClass;
import ch.heig.sipa.slyum.model.uml.UmlModel;
import ch.heig.sipa.slyum.model.uml.ValidationError;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link RelationEnds}: each kind of relation moved to another classifier, the ends that its rules refuse, and
 * the diagrams of the project that show the relation (issue 127 of GitLab).
 */
final class RelationEndsTest {

  /** The project. */
  private Project project;
  /** The diagram where the ends are moved. */
  private Diagram current;
  /** The model. */
  private UmlModel model;
  /** A class. */
  private UmlClass a;
  /** Another class. */
  private UmlClass b;
  /** The class to which the ends are moved. */
  private UmlClass c;

  /**
   * Builds a project of three classes, shown by its diagram.
   */
  @BeforeEach
  void setUp() {
    project = new Project("P");
    model = project.getModel();
    a = model.add(new UmlClass(model.nextId(), "A"));
    b = model.add(new UmlClass(model.nextId(), "B"));
    c = model.add(new UmlClass(model.nextId(), "C"));
    current = diagram(a, b, c);
  }

  /**
   * Adds a diagram to the project.
   *
   * @param shown the classifiers it shows.
   *
   * @return the diagram.
   */
  private Diagram diagram(final Classifier... shown) {
    final Diagram diagram = project.addDiagram(new Diagram("D" + project.getDiagrams().size()));
    for (final Classifier classifier : shown) {
      diagram.putNode(classifier.getId(), new NodeLayout(new Rectangle(1, 1, 1, 1), Rgb.WHITE,
                                                         ClassifierDisplay.DEFAULT));
    }
    return diagram;
  }

  /**
   * Moves the first end of a relation, then its last one.
   *
   * @param relation the relation, added to the model.
   * @param first the new classifier of the first end.
   * @param last the new classifier of the last end.
   *
   * @return the classifiers of the relation afterwards.
   */
  private List<Classifier> moved(final Relationship relation, final Classifier first, final Classifier last) {
    model.add(relation);
    RelationEnds.move(project, current, relation, true, first);
    RelationEnds.move(project, current, relation, false, last);
    return relation.getClassifiers();
  }

  /**
   * Both ends of every kind of relation move to another classifier.
   */
  @Test
  @DisplayName("Relation moved: each end of an association, a dependency, a nesting, a generalization, a realization")
  void testKinds() {
    final UmlClass d = model.add(new UmlClass(model.nextId(), "D"));
    final Interface i = model.add(new Interface(model.nextId(), "I"));
    final Interface j = model.add(new Interface(model.nextId(), "J"));
    assertAll(
        () -> assertEquals(List.of(c, d), moved(new Binary(model.nextId(), AggregationKind.COMPOSITION, a, b), c, d)),
        () -> assertEquals(List.of(c, d), moved(new Dependency(model.nextId(), a, b), c, d)),
        () -> assertEquals(List.of(c, d), moved(new Nesting(model.nextId(), a, b), c, d)),
        () -> assertEquals(List.of(c, d), moved(new Generalization(model.nextId(), a, b), c, d)),
        () -> assertEquals(List.of(c, j), moved(new InterfaceRealization(model.nextId(), a, i), c, j)));
  }

  /**
   * The rules of the model refuse an end, the relation then unchanged: an enumeration or an interface as the parent of
   * a class, a cycle of generalizations, an association class as an end of its own association.
   */
  @Test
  @DisplayName("Relation moved: an end that UML 2.5.1 does not allow is refused, the relation unchanged")
  void testRefused() {
    final Enumeration enumeration = model.add(new Enumeration(model.nextId(), "E"));
    final Interface contract = model.add(new Interface(model.nextId(), "I"));
    final Generalization generalization = model.add(new Generalization(model.nextId(), a, b));
    final AssociationClass line = model.add(new AssociationClass(model.nextId(), "L", a, b));
    assertAll(
        () -> assertEquals(ValidationError.GENERALIZATION_KINDS, refusal(generalization, enumeration)),
        () -> assertEquals(ValidationError.CLASS_INHERITS_INTERFACE, refusal(generalization, contract)),
        () -> assertEquals(ValidationError.INHERITANCE_CYCLE, refusal(generalization, a)),
        () -> assertEquals(ValidationError.ASSOCIATION_CLASS_CYCLE, refusal(line.getAssociation(), line)),
        () -> assertEquals(List.of(a, b), generalization.getClassifiers()),
        () -> assertEquals(List.of(a, b), line.getAssociation().getClassifiers()));
  }

  /**
   * Moves the last end of a relation to a classifier that its rules refuse.
   *
   * @param relation the relation.
   * @param classifier the classifier.
   *
   * @return the reason of the refusal.
   */
  private ValidationError refusal(final Relationship relation, final Classifier classifier) {
    return assertThrows(ModelException.class,
                        () -> RelationEnds.move(project, current, relation, false, classifier)).getError();
  }

  /**
   * The other diagrams follow: the route becomes straight, the relation appears where its new classifiers are shown,
   * is no longer drawn where they are not, and stays hidden where the user hid it.
   */
  @Test
  @DisplayName("Relation moved: the other diagrams draw it if they show its classifiers, unless it was hidden there")
  void testOtherDiagrams() {
    final Binary relation = model.add(new Binary(model.nextId(), AggregationKind.NONE, a, b));
    final int id = relation.getId();
    final EdgeLayout bent = new EdgeLayout(Rgb.BLACK, List.of(Point.ORIGIN, new Point(1, 2), new Point(2, 2)), null,
                                           List.of(), List.of());
    final Diagram all = diagram(a, b, c);
    final Diagram formerEnds = diagram(a, b);
    final Diagram newEnds = diagram(a, c);
    final Diagram hidden = diagram(a, b, c);
    List.of(current, all, formerEnds).forEach(diagram -> diagram.putEdge(id, bent));
    RelationEnds.move(project, current, relation, false, c);
    assertAll(
        () -> assertEquals(bent, current.edge(id).orElseThrow(), "left to the caller"),
        () -> assertEquals(EdgeLayout.of(Rgb.BLACK), all.edge(id).orElseThrow()),
        () -> assertFalse(AddToDiagram.isShown(formerEnds, relation)),
        () -> assertTrue(AddToDiagram.isShown(newEnds, relation)),
        () -> assertFalse(AddToDiagram.isShown(hidden, relation)));
  }

  /**
   * An association class whose association is moved appears, with its class, in the diagrams of its new ends.
   */
  @Test
  @DisplayName("Relation moved: an association class follows its association in the other diagrams")
  void testAssociationClass() {
    final AssociationClass line = model.add(new AssociationClass(model.nextId(), "L", a, b));
    final Diagram newEnds = diagram(a, c);
    RelationEnds.move(project, current, line.getAssociation(), false, c);
    assertAll(
        () -> assertTrue(AddToDiagram.isShown(newEnds, line)),
        () -> assertTrue(AddToDiagram.isShown(newEnds, line.getAssociation())));
  }

}
