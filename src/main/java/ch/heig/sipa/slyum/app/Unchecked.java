package ch.heig.sipa.slyum.app;

import java.io.IOException;
import java.io.UncheckedIOException;

/**
 * Runs an operation of input and output whose failure is not expected (a project written to memory, a view of the
 * application read from its resources), its {@link IOException} turned into an {@link UncheckedIOException}, which the
 * actions of the user explain to the user (a damaged installation, a bug).
 *
 * <p>Stateless, thread-safe.</p>
 */
final class Unchecked {

  // *******************************************************************************************************************
  // Types
  // *******************************************************************************************************************

  /**
   * An operation of input and output that returns a value.
   *
   * @param <T> the type of the value.
   */
  @FunctionalInterface
  interface IoSupplier<T> {

    /**
     * Runs the operation.
     *
     * @return its value.
     *
     * @throws IOException if the operation fails.
     */
    T get() throws IOException;

  }

  // *******************************************************************************************************************
  // Construction & Initialization
  // *******************************************************************************************************************

  /**
   * Prevents the instantiation of this utility class.
   */
  private Unchecked() {
  }

  // *******************************************************************************************************************
  // Operations
  // *******************************************************************************************************************

  /**
   * Runs an operation of input and output.
   *
   * @param operation the operation.
   * @param <T> the type of its value.
   *
   * @return its value.
   *
   * @throws UncheckedIOException if the operation fails, its {@link IOException} as cause.
   */
  static <T> T io(final IoSupplier<T> operation) {
    try {
      return operation.get();
    } catch (final IOException e) {
      throw new UncheckedIOException(e);
    }
  }

}
