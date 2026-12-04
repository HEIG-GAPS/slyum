package ch.heig.sipa.slyum.model.uml14;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests of {@link Parameter}.
 */
final class ParameterTest {

  /** The type of the parameters of the tests. */
  private static final Type INT = new Type("int");

  /**
   * A parameter has a valid name and a type.
   */
  @Test
  @DisplayName("Parameter: a parameter has a valid name and a type")
  void testConstructor() {
    final ModelException exception = assertThrows(ModelException.class, () -> new Parameter("a b", INT));
    assertAll(
        () -> assertEquals(ValidationError.INVALID_NAME, exception.getError()),
        () -> assertThrows(NullPointerException.class, () -> new Parameter("count", null)),
        () -> assertEquals(INT, new Parameter("count", INT).type()));
  }

  /**
   * A parameter is shown as {@code name : type}.
   */
  @Test
  @DisplayName("Parameter: a parameter is shown as name : type")
  void testToString() {
    assertEquals("count : int", new Parameter("count", INT).toString());
  }

}
