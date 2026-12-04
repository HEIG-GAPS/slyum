package ch.heig.sipa.slyum.model.uml14;

/**
 * The kind of a binary association: plain, aggregation (hollow diamond) or composition (filled diamond), the diamond
 * being at the end of the aggregate, the first end (§2.1 of AGENTS.md).
 *
 * <p>Immutable, safe for concurrent use.</p>
 */
public enum AggregationKind {

  /** A plain association. */
  NONE,

  /** An aggregation: a hollow diamond at the first end. */
  AGGREGATION,

  /** A composition: a filled diamond at the first end. */
  COMPOSITION

}
