package ch.heig.sipa.slyum.model.uml;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/**
 * A stereotype of the standard profile of UML 2.5.1 (§22.3) applied to a dependency: shown in guillemets on the line
 * instead of the keyword of its kind, e.g. «Call» for a usage that calls an operation.
 *
 * <p>Immutable, safe for concurrent use.</p>
 */
public enum StandardStereotype {

  /** A usage in which the client calls an operation of the supplier. */
  CALL("Call", true),

  /** A usage in which the client creates instances of the supplier. */
  CREATE("Create", true),

  /** A usage in which operations of the client create instances of the supplier. */
  INSTANTIATE("Instantiate", true),

  /** A usage in which the client sends the supplier, a signal. */
  SEND("Send", true),

  /** A usage that gives the client a responsibility towards the supplier. */
  RESPONSIBILITY("Responsibility", true),

  /** An abstraction whose client can be computed from the supplier. */
  DERIVE("Derive", false),

  /** An abstraction whose client refines the supplier. */
  REFINE("Refine", false),

  /** An abstraction that traces the client to the supplier, across models. */
  TRACE("Trace", false);

  /** The name of the stereotype, shown in guillemets. */
  private final String keyword;
  /** {@code true} for a stereotype of a usage, {@code false} for one of an abstraction. */
  private final boolean usage;

  /**
   * Declares a stereotype.
   *
   * @param keyword the name of the stereotype.
   * @param usage {@code true} for a stereotype of a usage, {@code false} for one of an abstraction.
   */
  StandardStereotype(final String keyword, final boolean usage) {
    this.keyword = keyword;
    this.usage = usage;
  }

  /**
   * Returns the name of the stereotype, shown in guillemets.
   *
   * @return e.g. {@code Call}.
   */
  public String keyword() {
    return keyword;
  }

  /**
   * Tells whether the stereotype applies to a usage.
   *
   * @return {@code true} for a stereotype of a usage, {@code false} for one of an abstraction.
   */
  public boolean ofUsage() {
    return usage;
  }

  /**
   * Finds a stereotype by its name, compared without case.
   *
   * @param text the name, without guillemets.
   *
   * @return the stereotype, or nothing if no stereotype has this name.
   */
  public static Optional<StandardStereotype> of(final String text) {
    final String wanted = text.toLowerCase(Locale.ROOT);
    return Arrays.stream(values()).filter(stereotype -> stereotype.keyword.toLowerCase(Locale.ROOT).equals(wanted))
                 .findFirst();
  }

}
