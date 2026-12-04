package ch.heig.sipa.slyum.persistence;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests of {@link FileFormatException} and {@link FormatError}.
 */
final class FileFormatExceptionTest {

  /**
   * The message is the code of the error only, and the cause is kept.
   */
  @Test
  @DisplayName("Format error: the message is the code only, the cause is kept")
  void testMessage() {
    final IOException cause = new IOException("parser");
    final FileFormatException withCause = new FileFormatException(FormatError.NOT_WELL_FORMED, cause);
    final FileFormatException withoutCause = new FileFormatException(FormatError.TOO_LARGE);
    assertAll(
        () -> assertEquals(FormatError.NOT_WELL_FORMED, withCause.getError()),
        () -> assertEquals("NOT_WELL_FORMED", withCause.getMessage()),
        () -> assertSame(cause, withCause.getCause()),
        () -> assertEquals(FormatError.TOO_LARGE, withoutCause.getError()),
        () -> assertNull(withoutCause.getCause()),
        () -> assertEquals(FormatError.UNSUPPORTED_VERSION, FormatError.valueOf("UNSUPPORTED_VERSION")));
  }

  /**
   * An exception always has an error.
   */
  @Test
  @DisplayName("Format error: an exception always has an error code")
  void testNull() {
    assertThrows(NullPointerException.class, () -> new FileFormatException(null));
  }

}
