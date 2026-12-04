package ch.heig.sipa.slyum.model.uml14;

import java.util.Objects;

/**
 * Signals that a value or a change of the model is rejected, with the {@link ValidationError} the user interface
 * translates.
 *
 * <p>The message contains the code of the error only, never the content of the model (AGENTS.md §5).</p>
 *
 * <p>Immutable once thrown, safe for concurrent use.</p>
 */
public final class ModelException extends IllegalArgumentException {

  /** The reason of the rejection. */
  private final ValidationError error;

  /**
   * Creates an exception.
   *
   * @param error the reason of the rejection.
   *
   * @throws NullPointerException if the error is {@code null}.
   */
  public ModelException(final ValidationError error) {
    super(Objects.requireNonNull(error, "error").name());
    this.error = error;
  }

  /**
   * Returns the reason of the rejection.
   *
   * @return the error code.
   */
  public ValidationError getError() {
    return error;
  }

}
