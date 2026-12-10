package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.DiagramType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests of the names of the new diagrams given by {@link DiagramCommands} (issue 126 of GitLab); the commands
 * themselves are tested through the main window.
 */
final class DiagramCommandsTest {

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

}
