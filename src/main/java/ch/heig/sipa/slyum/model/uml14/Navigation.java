package ch.heig.sipa.slyum.model.uml14;

/**
 * The navigability of a binary association, shown by an arrow (§2.1 of AGENTS.md).
 *
 * <p>The names of the constants are saved in the files ({@code direction="FIRST_TO_SECOND"}): they never change.</p>
 *
 * <p>Immutable, safe for concurrent use.</p>
 */
public enum Navigation {

  /** Navigable in both directions: no arrow. */
  BIDIRECTIONAL,

  /** Navigable from the first end to the second: an arrow at the second end. */
  FIRST_TO_SECOND,

  /** Navigable from the second end to the first: an arrow at the first end. */
  SECOND_TO_FIRST

}
