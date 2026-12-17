package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.model.uml.UmlModel;
import ch.heig.sipa.slyum.model.uml.UmlClass;
import ch.heig.sipa.slyum.model.uml.ClassifierDisplay;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.project.NodeLayout;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.DiagramType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests of the names of the new diagrams given by {@link DiagramCommands} (issue 126 of GitLab); the commands
 * themselves are tested through the main window.
 */
final class DiagramCommandsTest {

  /** A size of the grid other than the default one. */
  private static final int GRID = 25;

  /**
   * Returns the commands of a language, without window.
   *
   * @param language the language of the texts.
   *
   * @return the commands, whose names only are used.
   */
  private static DiagramCommands commands(final java.util.Locale language) {
    return new DiagramCommands(new Messages(language), null, null, null, null, null, null);
  }

  /**
   * A new diagram is named after its type, in the language of the application, its first letter in capital.
   */
  @Test
  @DisplayName("Diagram: a new diagram is named after its type, in the language of the application")
  void testDefaultName() {
    assertAll(
        () -> assertEquals("Class diagram", commands(Languages.ENGLISH).defaultName(DiagramType.UML_CLASS)),
        () -> assertEquals("Diagramme de classes", commands(Languages.FRENCH).defaultName(DiagramType.UML_CLASS)),
        () -> assertEquals("Klassendiagramm", commands(Languages.GERMAN).defaultName(DiagramType.UML_CLASS)),
        () -> assertEquals("Diagramma delle classi", commands(Languages.ITALIAN).defaultName(DiagramType.UML_CLASS)));
  }

  /**
   * A name taken by a diagram gets the first number from 2 that makes it free.
   */
  @Test
  @DisplayName("Diagram: a name taken is followed by the first number that makes it free")
  void testFreeName() {
    final List<Diagram> diagrams = List.of(new Diagram("Domain"), new Diagram("Domain 2"), new Diagram("Other"));
    assertAll(
        () -> assertEquals("Domain 3", DiagramCommands.freeName("Domain", diagrams)),
        () -> assertEquals("Other 2", DiagramCommands.freeName("Other", diagrams)),
        () -> assertEquals("New", DiagramCommands.freeName("New", diagrams)));
  }

  /**
   * The copy of a diagram, named after it and placed after it, has its version and its grid, shows the same elements,
   * is recorded and opened; nothing is added to the model (decided by the maintainer, 2026-12-15).
   * Without diagram shown, nothing is duplicated.
   */
  @Test
  @DisplayName("Diagram: a duplicated diagram shows the same elements, after the original, and is opened")
  void testDuplicate() {
    final Project project = new Project("Shop");
    final UmlModel model = project.getModel();
    final UmlClass order = model.add(new UmlClass(model.nextId(), "Order"));
    final Diagram main = project.addDiagram(new Diagram("Main"));
    project.addDiagram(new Diagram("Other"));
    main.setVersion("1.2");
    main.setGridSize(GRID);
    main.putNode(order.getId(), new NodeLayout(new Rectangle(1, 2, GRID, GRID), Rgb.BLACK, ClassifierDisplay.DEFAULT));
    final List<String> recorded = new ArrayList<>();
    final List<Diagram> opened = new ArrayList<>();
    final DiagramCommands commands = new DiagramCommands(new Messages(Languages.ENGLISH), null, () -> project,
                                                         Optional::empty, recorded::add, opened::add, null);
    commands.duplicateShown();
    final int without = project.getDiagrams().size();
    commands.duplicate(main);
    final Diagram copy = project.getDiagrams().get(1);
    assertAll(
        () -> assertEquals(2, without),
        () -> assertEquals(List.of("Main", "Main 2", "Other"),
                           project.getDiagrams().stream().map(Diagram::getName).toList()),
        () -> assertEquals("1.2", copy.getVersion()),
        () -> assertEquals(GRID, copy.getGridSize()),
        () -> assertEquals(main.getNodes(), copy.getNodes()),
        () -> assertEquals(List.of(order), model.getElements()),
        () -> assertEquals(List.of("action.duplicate.diagram"), recorded),
        () -> assertEquals(List.of(copy), opened));
  }

}
