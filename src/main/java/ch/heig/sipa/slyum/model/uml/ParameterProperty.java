package ch.heig.sipa.slyum.model.uml;

/**
 * A property of a parameter of an operation, written in braces after it (UML 2.5.1, §9.4.4): the values of a
 * parameter are unordered and unique unless it says otherwise.
 *
 * <p>Immutable, safe for concurrent use.</p>
 */
public enum ParameterProperty {

  /** The values are ordered: {@code {ordered}}, {@code {seq}} with {@link #NONUNIQUE}. */
  ORDERED,

  /** The values may repeat: {@code {nonunique}}. */
  NONUNIQUE,

  /** The parameter is an exception raised by the operation (§9.4.3, {@code isException}). */
  EXCEPTION,

  /** The values are passed as a stream while the operation runs (§9.4.3, {@code isStream}). */
  STREAM

}
