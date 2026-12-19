package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.EdgeLayout;
import ch.heig.sipa.slyum.model.project.MultiLayout;
import ch.heig.sipa.slyum.model.project.NodeLayout;
import ch.heig.sipa.slyum.model.project.Note;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.uml.AggregationKind;
import ch.heig.sipa.slyum.model.uml.AssociationClass;
import ch.heig.sipa.slyum.model.uml.Property;
import ch.heig.sipa.slyum.model.uml.Binary;
import ch.heig.sipa.slyum.model.uml.UmlClass;
import ch.heig.sipa.slyum.model.uml.Classifier;
import ch.heig.sipa.slyum.model.uml.UmlModel;
import ch.heig.sipa.slyum.model.uml.Dependency;
import ch.heig.sipa.slyum.model.uml.ClassifierDisplay;
import ch.heig.sipa.slyum.model.uml.Enumeration;
import ch.heig.sipa.slyum.model.uml.EnumerationLiteral;
import ch.heig.sipa.slyum.model.uml.Interface;
import ch.heig.sipa.slyum.model.uml.Specialization;
import ch.heig.sipa.slyum.model.uml.Operation;
import ch.heig.sipa.slyum.model.uml.Reception;
import ch.heig.sipa.slyum.model.uml.Multi;
import ch.heig.sipa.slyum.model.uml.Multiplicity;
import ch.heig.sipa.slyum.model.uml.Parameter;
import ch.heig.sipa.slyum.model.uml.Type;
import ch.heig.sipa.slyum.model.uml.Visibility;
import ch.heig.sipa.slyum.render.FixedMeasurer;
import ch.heig.sipa.slyum.render.uml.ClassDiagramFigures;
import ch.heig.sipa.slyum.render.uml.DiagramStyle;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link DiagramSearch}: the elements of a diagram whose texts hold a query, without case nor accent, in the
 * order of reading, as the search of Slyum 5.x.
 *
 * <p>The diagram of the tests: the classes Cours (left) and Étudiant (right) on a first row, the enumeration Couleur
 * (left) and the interface IAffichable (right) on a second row, a note above them; Étudiant follows Cours (association
 * "suit", role "élève", multiplicity {@code 1..*}), uses IAffichable (dependency "affiche") and realizes it; the n-ary
 * association "Inscription" joins Étudiant, Cours and the association class Ligne, between them, shown with its
 * lines. The class Absent is not shown.</p>
 */
final class DiagramSearchTest {

  /** The left column. */
  private static final double LEFT = 50;
  /** The right column. */
  private static final double RIGHT = 400;
  /** The first row. */
  private static final double TOP = 100;
  /** The second row. */
  private static final double BOTTOM = 500;
  /** The width of a classifier. */
  private static final double WIDTH = 150;
  /** The colour of the figures. */
  private static final Rgb COLOR = Rgb.WHITE;

  /** The project. */
  private Project project;
  /** The diagram. */
  private Diagram diagram;
  /** Cours. */
  private UmlClass cours;
  /** Étudiant. */
  private UmlClass etudiant;
  /** Couleur. */
  private Enumeration couleur;
  /** IAffichable. */
  private Interface affichable;
  /** The association "suit". */
  private Binary suit;
  /** Its association class. */
  private AssociationClass ligne;
  /** The dependency "affiche". */
  private Dependency affiche;
  /** The n-ary association "Inscription". */
  private Multi inscription;

  /**
   * Builds the project of the tests.
   */
  @BeforeEach
  void setUp() {
    project = new Project("École");
    final UmlModel model = project.getModel();
    cours = model.add(new UmlClass(model.nextId(), "Cours"));
    etudiant = model.add(new UmlClass(model.nextId(), "Étudiant"));
    etudiant.addAttribute(new Property("matricule", new Type("String")));
    final Operation inscrire = new Operation("inscrire", new Type("void"), Visibility.PUBLIC);
    inscrire.setParameters(List.of(new Parameter("cible", new Type("Cours"))));
    etudiant.addOperation(inscrire);
    etudiant.addReception(new Reception("Rappel"));
    couleur = model.add(new Enumeration(model.nextId(), "Couleur"));
    couleur.addLiteral(new EnumerationLiteral("ROUGE"));
    affichable = model.add(new Interface(model.nextId(), "IAffichable"));
    final UmlClass absent = model.add(new UmlClass(model.nextId(), "Absent"));
    suit = model.add(new Binary(model.nextId(), AggregationKind.NONE, etudiant, cours));
    suit.setName("suit");
    suit.getFirst().setName("élève");
    suit.getMemberEnds().getLast().setMultiplicity(Multiplicity.parse("1..*"));
    ligne = model.add(new AssociationClass(model.nextId(), "Ligne", etudiant, cours));
    affiche = model.add(new Dependency(model.nextId(), etudiant, affichable));
    affiche.setName("affiche");
    model.add(Specialization.between(model.nextId(), etudiant, affichable));
    inscription = model.add(new Multi(model.nextId(), List.of(etudiant, cours, ligne)));
    inscription.setName("Inscription");
    model.add(new Dependency(model.nextId(), etudiant, absent)).setName("Cours absent");
    diagram = project.addDiagram(new Diagram("Main"));
    place(cours, LEFT, TOP);
    place(etudiant, RIGHT, TOP);
    place(couleur, LEFT, BOTTOM);
    place(affichable, RIGHT, BOTTOM);
    place(ligne, (LEFT + RIGHT) / 2, BOTTOM / 2);
    model.getRelationships().stream().filter(relation -> !(relation instanceof Multi))
         .filter(relation -> !relation.involves(absent))
         .forEach(relation -> diagram.putEdge(relation.getId(), EdgeLayout.of(COLOR)));
    diagram.putEdge(ligne.getId(), EdgeLayout.of(COLOR));
    diagram.putEdge(Diagram.classLineKey(ligne.getId()), EdgeLayout.of(COLOR));
    diagram.putMulti(inscription.getId(), new MultiLayout(Rectangle.EMPTY, COLOR, Map.of()));
    diagram.addNote(new Note(1, "Un étudiant suit des cours.", new Rectangle(RIGHT, 0, WIDTH, LEFT), COLOR, List.of()));
  }

  /**
   * Shows a classifier.
   *
   * @param classifier the classifier.
   * @param x the abscissa of its figure.
   * @param y the ordinate of its figure.
   */
  private void place(final Classifier classifier, final double x, final double y) {
    diagram.putNode(classifier.getId(), new NodeLayout(new Rectangle(x, y, WIDTH, 0), COLOR,
                                                       ClassifierDisplay.DEFAULT));
  }

  /**
   * Searches the diagram.
   *
   * @param query the query.
   *
   * @return the selections of the elements found, in order.
   */
  private List<Selected> find(final String query) {
    final ClassDiagramFigures figures = ClassDiagramFigures.layout(project, diagram, DiagramStyle.DEFAULT,
                                                                   new FixedMeasurer());
    return DiagramSearch.find(project.getModel(), diagram.getNotes(), figures, query).stream()
                        .map(DiagramSearch.Found::selected).toList();
  }

  /**
   * The case and the accents are ignored.
   */
  @Test
  @DisplayName("Search: the case and the accents are ignored, as Slyum 5.x")
  void testNormalize() {
    assertAll(() -> assertEquals("etudiant", DiagramSearch.normalize("Étudiant")),
              () -> assertEquals(List.of(Selected.note(0), Selected.element(etudiant.getId())), find("ETUDIANT")),
              () -> assertEquals(find("étudiant"), find("etudiant")));
  }

  /**
   * A classifier is found by its stereotype, its name, its attributes, its operations, its receptions and its
   * literals; the results are in the order of reading.
   */
  @Test
  @DisplayName("Search: a classifier is found by its stereotype, name, members and literals, in the order of reading")
  void testClassifier() {
    assertAll(() -> assertEquals(List.of(Selected.element(etudiant.getId())), find("matricule : string")),
              () -> assertEquals(List.of(Selected.note(0), Selected.element(cours.getId()),
                                         Selected.element(etudiant.getId())), find("cours")),
              () -> assertEquals(List.of(Selected.element(etudiant.getId())), find("+ inscrire (cible")),
              () -> assertEquals(List.of(Selected.element(etudiant.getId())), find("«signal» + rappel")),
              () -> assertEquals(List.of(Selected.element(couleur.getId())), find("rouge")),
              () -> assertEquals(List.of(Selected.element(affichable.getId())), find("interface")),
              () -> assertEquals(List.of(Selected.element(ligne.getId())), find("ligne")));
  }

  /**
   * A relation is found by its name, its roles and multiplicities, or its label; an n-ary association by its name.
   */
  @Test
  @DisplayName("Search: a relation is found by its name, roles, multiplicities or label; a diamond by its name")
  void testRelation() {
    assertAll(() -> assertEquals(List.of(Selected.note(0), Selected.element(suit.getId())), find("suit")),
              () -> assertEquals(List.of(Selected.element(suit.getId())), find("eleve")),
              () -> assertEquals(List.of(Selected.element(suit.getId())), find("1..*")),
              () -> assertEquals(List.of(Selected.element(affiche.getId())), find("affiche")),
              () -> assertEquals(List.of(Selected.element(inscription.getId())), find("inscription")));
  }

  /**
   * A blank query, or one that no text holds, finds nothing; an element the diagram does not show is never found.
   *
   * @param query the query.
   */
  @ParameterizedTest
  @ValueSource(strings = {"", "   ", "inexistant", "absent"})
  @DisplayName("Search: a blank query finds nothing, nor does a text no element shown holds")
  void testNothing(final String query) {
    assertTrue(find(query).isEmpty());
  }

  /**
   * The next result follows the first selected element that is a result, and the results form a loop.
   */
  @Test
  @DisplayName("Search: the next and the previous results follow the selection and loop")
  void testStep() {
    final ClassDiagramFigures figures = ClassDiagramFigures.layout(project, diagram, DiagramStyle.DEFAULT,
                                                                   new FixedMeasurer());
    final List<DiagramSearch.Found> found = DiagramSearch.find(project.getModel(), diagram.getNotes(), figures,
                                                               "e");
    final int last = found.size() - 1;
    final Selected second = found.get(1).selected();
    final Selected other = Selected.line(Diagram.classLineKey(ligne.getId()));
    assertAll(() -> assertEquals(0, DiagramSearch.step(found, List.of(), 0)),
              () -> assertEquals(0, DiagramSearch.step(found, List.of(), 1)),
              () -> assertEquals(last, DiagramSearch.step(found, List.of(other), -1)),
              () -> assertEquals(1, DiagramSearch.step(found, List.of(other, second), 0)),
              () -> assertEquals(2, DiagramSearch.step(found, List.of(second), 1)),
              () -> assertEquals(0, DiagramSearch.step(found, List.of(found.get(last).selected()), 1)),
              () -> assertEquals(last, DiagramSearch.step(found, List.of(found.getFirst().selected()), -1)));
  }

}
