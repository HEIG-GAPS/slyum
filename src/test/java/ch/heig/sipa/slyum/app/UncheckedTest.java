package ch.heig.sipa.slyum.app;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests of {@link Unchecked}: the value of an operation of input and output, or its failure as an
 * {@link UncheckedIOException}.
 */
final class UncheckedTest {

  /**
   * An operation that succeeds gives its value; one that fails throws an {@link UncheckedIOException} with its cause.
   */
  @Test
  @DisplayName("An input and output failure is reported as an UncheckedIOException with its cause")
  void testIo() {
    final IOException failure = new IOException("damaged");
    final UncheckedIOException thrown = assertThrows(UncheckedIOException.class, () -> Unchecked.io(() -> {
      throw failure;
    }));
    assertAll(() -> assertEquals("value", Unchecked.io(() -> "value")),
              () -> assertSame(failure, thrown.getCause()));
  }

}
