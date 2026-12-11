package ch.heig.sipa.slyum.model.uml;

import java.util.List;
import java.util.Objects;

/**
 * A binary association between two classifiers (possibly the same one): a plain association, an aggregation or a
 * composition ({@link AggregationKind}), with its navigability ({@link Navigation}).
 *
 * <p>Rule (UML 2.5.1, §9.9.17, Property {@code multiplicity_of_composite}): the whole of a composition, its first end,
 * has an upper bound of at most one; {@link #setKind} and {@link Role#setMultiplicity} reject a change that breaks
 * it.</p>
 *
 * <p>Not thread-safe, as its model.</p>
 */
public final class Binary extends Association {

  /** The kind of the association. */
  private AggregationKind kind;
  /** The navigability. */
  private Navigation navigation = Navigation.BIDIRECTIONAL;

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
  public Binary(final int id, final AggregationKind kind, final Entity source, final Entity target) {
    super(id, List.of(new Role(source), new Role(target)));
    this.kind = Objects.requireNonNull(kind, "kind");
  }

  /**
   * Returns the kind of the association.
   *
   * @return plain, aggregation or composition.
   */
  public AggregationKind getKind() {
    return kind;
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
    kind = newKind;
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
   * Returns the navigability.
   *
   * @return the navigability.
   */
  public Navigation getNavigation() {
    return navigation;
  }

  /**
   * Changes the navigability.
   *
   * @param newNavigation the navigability.
   *
   * @throws NullPointerException if the navigability is {@code null}.
   */
  public void setNavigation(final Navigation newNavigation) {
    navigation = Objects.requireNonNull(newNavigation, "navigation");
    changed();
  }

  /**
   * Returns the role of the first end.
   *
   * @return the first role.
   */
  public Role getFirst() {
    return getRoles().getFirst();
  }

  /**
   * Returns the role of the second end.
   *
   * @return the second role.
   */
  public Role getSecond() {
    return getRoles().getLast();
  }

  /**
   * Exchanges the classifiers of the two ends, as "Change orientation" of Slyum 5.x: the names, visibilities and
   * multiplicities of the roles, the kind (the diamond stays at the first end) and the navigability stay at their
   * place, so that an aggregation or a composition drawn the wrong way is turned around.
   */
  public void reverse() {
    final Entity first = getFirst().getEntity();
    getFirst().replaceEntity(getSecond().getEntity());
    getSecond().replaceEntity(first);
    changed();
  }

}
