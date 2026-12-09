package ch.heig.sipa.slyum.model.uml;

import java.util.Objects;

/**
 * A dependency: a dashed line with an open arrow from the client towards the supplier, with a label
 * (§2.1 of AGENTS.md).
 *
 * <p>Not thread-safe, as its model.</p>
 */
public final class Dependency extends Relation {

  /** The label of a new dependency, as in Slyum 5.x. */
  public static final String DEFAULT_LABEL = "use";

  /** The client. */
  private Entity source;
  /** The supplier. */
  private Entity target;
  /** The label, possibly empty. */
  private String label = DEFAULT_LABEL;

  /**
   * Creates a dependency labelled {@value #DEFAULT_LABEL}.
   *
   * @param id the identifier, unique in the model, positive.
   * @param source the client.
   * @param target the supplier.
   *
   * @throws IllegalArgumentException if the identifier is not positive.
   * @throws NullPointerException if a classifier is {@code null}.
   */
  public Dependency(final int id, final Entity source, final Entity target) {
    super(id);
    this.source = Objects.requireNonNull(source, "source");
    this.target = Objects.requireNonNull(target, "target");
  }

  /**
   * Returns the label, the name shown in the tree of the project.
   *
   * @return the label.
   */
  @Override
  public String getName() {
    return getLabel();
  }

  /**
   * Returns the label.
   *
   * @return the label, empty if the dependency has none.
   */
  public String getLabel() {
    return label;
  }

  /**
   * Changes the label, free text.
   *
   * @param newLabel the label, empty for none.
   *
   * @throws NullPointerException if the label is {@code null}.
   */
  public void setLabel(final String newLabel) {
    label = Objects.requireNonNull(newLabel, "label").strip();
    changed();
  }

  /**
   * Returns the client.
   *
   * @return the source.
   */
  @Override
  public Entity getSource() {
    return source;
  }

  /**
   * Returns the supplier.
   *
   * @return the target.
   */
  @Override
  public Entity getTarget() {
    return target;
  }

  /**
   * Changes the client.
   *
   * @param newSource the client.
   *
   * @throws ModelException with {@link ValidationError#UNKNOWN_ELEMENT} if the relation is in a model that does not
   *     hold the classifier; the relation is then unchanged.
   * @throws NullPointerException if the classifier is {@code null}.
   */
  public void setSource(final Entity newSource) {
    checkKnown(newSource);
    source = newSource;
    changed();
  }

  /**
   * Changes the supplier.
   *
   * @param newTarget the supplier.
   *
   * @throws ModelException with {@link ValidationError#UNKNOWN_ELEMENT} if the relation is in a model that does not
   *     hold the classifier; the relation is then unchanged.
   * @throws NullPointerException if the classifier is {@code null}.
   */
  public void setTarget(final Entity newTarget) {
    checkKnown(newTarget);
    target = newTarget;
    changed();
  }

  /**
   * Reverses the dependency, as "Change orientation" of Slyum 5.x: the supplier becomes the client and the client the
   * supplier.
   */
  public void reverse() {
    final Entity former = source;
    source = target;
    target = former;
    changed();
  }

  /**
   * Replaces the source or the target of this relation, without check.
   *
   * @param entity the classifier replaced.
   * @param replacement the classifier that replaces it.
   */
  @Override
  void replaceEntity(final Entity entity, final SimpleEntity replacement) {
    if (source == entity) {
      source = replacement;
    }
    if (target == entity) {
      target = replacement;
    }
  }
}
