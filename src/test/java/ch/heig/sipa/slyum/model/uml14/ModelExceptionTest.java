package ch.heig.sipa.slyum.model.uml14;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests of {@link ModelException}.
 */
final class ModelExceptionTest {

  /**
   * The exception carries its error, also as its message.
   */
  @Test
  @DisplayName("The exception carries its validation error, also as its message")
  void testError() {
    final ModelException exception = new ModelException(ValidationError.UNKNOWN_ELEMENT);
    assertAll(
        () -> assertEquals(ValidationError.UNKNOWN_ELEMENT, exception.getError()),
        () -> assertEquals("UNKNOWN_ELEMENT", exception.getMessage()),
        () -> assertThrows(NullPointerException.class, () -> new ModelException(null)));
  }

}
