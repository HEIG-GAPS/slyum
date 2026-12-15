package ch.heig.sipa.slyum.model.uml;

import java.util.Locale;

/**
 * The direction of a parameter of an operation (UML 2.5.1, §9.4.4, ParameterDirectionKind), written before its name;
 * {@link #IN} when it is omitted. The result of an operation, the kind {@code return} of the specification, is the
 * return type of the operation ({@link Operation#getReturnType()}), not one of its parameters.
 *
 * <p>Immutable, safe for concurrent use.</p>
 */
public enum ParameterDirectionKind {

  /** A value passed by the caller, the default. */
  IN,

  /** A value returned to the caller. */
  OUT,

  /** A value passed by the caller and possibly changed for it. */
  INOUT;

  /**
   * Returns the keyword of the direction in the notation.
   *
   * @return {@code in}, {@code out} or {@code inout}.
   */
  public String keyword() {
    return name().toLowerCase(Locale.ROOT);
  }

}
