package ch.heig.sipa.slyum.model.uml14;

/**
 * The compartments of the classifiers shown by default in the diagrams of a project.
 *
 * <p>The names of the constants are saved in the files ({@code defaultViewEntities="ALL"}): they never change.</p>
 *
 * <p>Immutable, safe for concurrent use.</p>
 */
public enum ViewEntity {

  /** The attributes and the operations. */
  ALL,

  /** The attributes only. */
  ONLY_ATTRIBUTES,

  /** The operations only. */
  ONLY_METHODS,

  /** The name only. */
  NOTHING;

  /**
   * Tells whether the attributes are shown.
   *
   * @return {@code true} for {@link #ALL} and {@link #ONLY_ATTRIBUTES}.
   */
  public boolean attributes() {
    return this == ALL || this == ONLY_ATTRIBUTES;
  }

  /**
   * Tells whether the operations are shown.
   *
   * @return {@code true} for {@link #ALL} and {@link #ONLY_METHODS}.
   */
  public boolean methods() {
    return this == ALL || this == ONLY_METHODS;
  }

}
