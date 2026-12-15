package ch.heig.sipa.slyum.model.uml;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link ClassDisplay}.
 */
final class ClassDisplayTest {

  /**
   * The display of a project shows everything by default and must choose how the parameters are shown.
   */
  @Test
  @DisplayName("The display of a project shows everything by default and chooses the view of the parameters")
  void testConstructor() {
    assertAll(
        () -> assertEquals(ViewEntity.ALL, ClassDisplay.DEFAULT.entities()),
        () -> assertEquals(ParametersView.TYPE_AND_NAME, ClassDisplay.DEFAULT.parameters()),
        () -> assertTrue(ClassDisplay.DEFAULT.enumValues()),
        () -> assertTrue(ClassDisplay.DEFAULT.types()),
        () -> assertThrows(NullPointerException.class,
                           () -> new ClassDisplay(null, ParametersView.NAME, true, true)),
        () -> assertThrows(NullPointerException.class, () -> new ClassDisplay(ViewEntity.ALL, null, true, true)),
        () -> assertThrows(IllegalArgumentException.class,
                           () -> new ClassDisplay(ViewEntity.ALL, ParametersView.DEFAULT, true, true)));
  }

  /**
   * A method shows its parameters as the project, unless it has its own view.
   */
  @Test
  @DisplayName("A method shows its parameters as the project unless it has its own view")
  void testParametersOf() {
    final Operation operation = new Operation("run", Type.VOID, Visibility.PUBLIC);
    final ParametersView byDefault = ClassDisplay.DEFAULT.parametersOf(operation);
    operation.setParametersView(ParametersView.NAME);
    assertAll(
        () -> assertEquals(ParametersView.TYPE_AND_NAME, byDefault),
        () -> assertEquals(ParametersView.NAME, ClassDisplay.DEFAULT.parametersOf(operation)));
  }

}
