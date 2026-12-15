package ch.heig.sipa.slyum.model.uml;

/**
 * The identifiers of the elements of a model, unique in the project that holds the model: the models of a project
 * and its notes share one space of identifiers, so that a diagram, a note or a later model may refer to any element.
 *
 * <p>A model alone uses its own identifiers ({@link UmlModel#nextId()}); a project gives its models the space of the
 * project ({@link UmlModel#useIdentifiers(Identifiers)}).</p>
 */
public interface Identifiers {

  /**
   * Returns a new identifier, unused in the space.
   *
   * @return the identifier, positive.
   */
  int next();

  /**
   * Tells whether an identifier is used in the space, by an element of a model or by a note.
   *
   * @param id the identifier.
   *
   * @return {@code true} if the identifier is used.
   */
  boolean isUsed(int id);

}
