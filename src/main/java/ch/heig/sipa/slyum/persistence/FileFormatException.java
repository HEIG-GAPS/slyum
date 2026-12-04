package ch.heig.sipa.slyum.persistence;

import java.io.IOException;
import java.util.Objects;

/**
 * Signals that a file cannot be opened, with the {@link FormatError} the user interface translates.
 *
 * <p>The message contains the code of the error only, never the content of the file (AGENTS.md §5); the exception of
 * the parser that revealed the problem, if any, is kept as cause.</p>
 *
 * <p>Immutable once thrown, safe for concurrent use.</p>
 */
public final class FileFormatException extends IOException {

  /** The reason of the failure. */
  private final FormatError error;

  /**
   * Creates an exception without cause.
   *
   * @param error the reason of the failure.
   *
   * @throws NullPointerException if the error is {@code null}.
   */
  public FileFormatException(final FormatError error) {
    this(error, null);
  }

  /**
   * Creates an exception caused by another one, e.g. an error of the parser.
   *
   * @param error the reason of the failure.
   * @param cause the exception that revealed the problem, or {@code null}.
   *
   * @throws NullPointerException if the error is {@code null}.
   */
  public FileFormatException(final FormatError error, final Throwable cause) {
    super(Objects.requireNonNull(error, "error").name(), cause);
    this.error = error;
  }

  /**
   * Returns the reason of the failure.
   *
   * @return the error code.
   */
  public FormatError getError() {
    return error;
  }

}
