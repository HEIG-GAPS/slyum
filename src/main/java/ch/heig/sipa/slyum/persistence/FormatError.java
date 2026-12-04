package ch.heig.sipa.slyum.persistence;

/**
 * The reasons why a file cannot be opened. The user interface translates each code into a localized message
 * ({@code error.format.<code>}).
 *
 * <p>Immutable, safe for concurrent use.</p>
 */
public enum FormatError {

  /** The file is larger than the largest file accepted. */
  TOO_LARGE,

  /** The file is not well-formed XML, or not a ZIP archive of the expected form. */
  NOT_WELL_FORMED,

  /** The file is well formed, but it is not a file of Slyum (unexpected root element, entries or values). */
  NOT_A_PROJECT,

  /** The file was written by a newer version of Slyum, in a format version this version does not know. */
  UNSUPPORTED_VERSION

}
