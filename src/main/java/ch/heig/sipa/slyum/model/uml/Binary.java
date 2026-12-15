package ch.heig.sipa.slyum.model.uml;

import java.util.List;
import java.util.Objects;

/**
 * A binary association between two classifiers (possibly the same one): a plain association, an aggregation or a
 * composition ({@link AggregationKind}), with its navigability ({@link Navigation}).
 *
 * <p><b>Ends</b> (UML 2.5.1, §9.5.3, §11.5.4): the aggregation and the navigability belong to the ends. The first end
 * is the whole, where the diamond is drawn; the second end, typed by the part, holds the kind of aggregation
 * ({@link Property#getAggregation()}). {@link #getKind()} and {@link #getNavigation()} give them as Slyum 5.x shows and
 * edits them: the kind of the second end, and the navigability of both ends (an end not navigable on each side is
 * shown as a navigability in both directions, until the crosses of the non-navigable ends).</p>
 *
 * <p>Rule (UML 2.5.1, §9.9.17, Property {@code multiplicity_of_composite}): the whole of a composition, its first end,
 * has an upper bound of at most one; {@link #setKind} and {@link Property#setMultiplicity} reject a change that breaks
 * it.</p>
 *
 * <p>Not thread-safe, as its model.</p>
 */
public final class Binary extends Association {

  /**
   * Creates a binary association, navigable in both directions, with two ends without name and of multiplicity one.
   *
   * @param id the identifier, unique in the model, positive.
   * @param kind the kind of the association.
   * @param source the classifier of the first end (the aggregate of an aggregation or a composition).
   * @param target the classifier of the second end.
   *
   * @throws IllegalArgumentException if the identifier is not positive.
   * @throws NullPointerException if a value is {@code null}.
   */
  public Binary(final int id, final AggregationKind kind, final Classifier source, final Classifier target) {
    super(id, List.of(new Property(source), new Property(target)));
    getSecond().putAggregation(Objects.requireNonNull(kind, "kind"));
  }

  /**
   * Creates a binary association with its ends, the association of an association class.
   *
   * @param id the identifier, the one of the association class.
   * @param first the first end, of no association.
   * @param second the second end, of no association.
   */
  Binary(final int id, final Property first, final Property second) {
    super(id, List.of(first, second));
  }

  /**
   * Returns the kind of the association: the aggregation of its second end, the part.
   *
   * @return plain, aggregation or composition.
   */
  public AggregationKind getKind() {
    return getSecond().getAggregation();
  }

  /**
   * Changes the kind of the association.
   *
   * @param newKind plain, aggregation or composition.
   *
   * @throws ModelException with {@link ValidationError#COMPOSITE_MULTIPLICITY} if the association becomes a
   *                        composition while the upper bound of its first end, the whole, is above one; the kind is
   *                        then unchanged.
   * @throws NullPointerException if the kind is {@code null}.
   */
  public void setKind(final AggregationKind newKind) {
    Objects.requireNonNull(newKind, "kind");
    if (newKind == AggregationKind.COMPOSITION && !wholeAllowed(getFirst().getMultiplicity())) {
      throw new ModelException(ValidationError.COMPOSITE_MULTIPLICITY);
    }
    getFirst().putAggregation(AggregationKind.NONE);
    getSecond().putAggregation(newKind);
    changed();
  }

  /**
   * Tells whether a multiplicity may be the one of the whole of a composition (UML 2.5.1, §9.9.17, Property
   * {@code multiplicity_of_composite}).
   *
   * @param multiplicity the multiplicity.
   *
   * @return {@code true} if its upper bound is at most one.
   */
  static boolean wholeAllowed(final Multiplicity multiplicity) {
    return multiplicity.upper() <= 1;
  }

  /**
   * Returns the navigability, from the navigability of the ends.
   *
   * @return {@link Navigation#FIRST_TO_SECOND} if only the second end is navigable,
   *         {@link Navigation#SECOND_TO_FIRST} if only the first one is, {@link Navigation#BIDIRECTIONAL} otherwise.
   */
  public Navigation getNavigation() {
    final boolean toFirst = getFirst().isNavigable();
    final boolean toSecond = getSecond().isNavigable();
    if (toSecond && !toFirst) {
      return Navigation.FIRST_TO_SECOND;
    }
    if (toFirst && !toSecond) {
      return Navigation.SECOND_TO_FIRST;
    }
    return Navigation.BIDIRECTIONAL;
  }

  /**
   * Changes the navigability of the ends.
   *
   * @param newNavigation the navigability: both ends navigable, or only the second one, or only the first one.
   *
   * @throws NullPointerException if the navigability is {@code null}.
   */
  public void setNavigation(final Navigation newNavigation) {
    Objects.requireNonNull(newNavigation, "navigation");
    getFirst().putNavigable(newNavigation != Navigation.FIRST_TO_SECOND);
    getSecond().putNavigable(newNavigation != Navigation.SECOND_TO_FIRST);
    changed();
  }

  /**
   * Returns the role of the first end.
   *
   * @return the first role.
   */
  public Property getFirst() {
    return getMemberEnds().getFirst();
  }

  /**
   * Returns the role of the second end.
   *
   * @return the second role.
   */
  public Property getSecond() {
    return getMemberEnds().getLast();
  }

  /**
   * Exchanges the classifiers of the two ends, as "Change orientation" of Slyum 5.x: the names, visibilities,
   * multiplicities, aggregations and navigabilities of the ends stay at their place (the diamond stays at the first
   * end), so that an aggregation or a composition drawn the wrong way is turned around.
   */
  public void reverse() {
    final Classifier first = getFirst().getEndType();
    getFirst().replaceEndType(getSecond().getEndType());
    getSecond().replaceEndType(first);
    changed();
  }

}
