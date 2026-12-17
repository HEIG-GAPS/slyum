package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.model.project.Diagram;

/**
 * The actions on the diagrams offered by the tree of the project (issue 126 of GitLab): adding a diagram, renaming,
 * duplicating or deleting one; implemented by {@link DiagramCommands}, which asks the user.
 *
 * <p>Confined to the JavaFX Application Thread.</p>
 */
interface DiagramActions {

  /**
   * Adds a diagram to the project and opens it.
   */
  void newDiagram();

  /**
   * Asks for the new name of a diagram and renames it.
   *
   * @param diagram the diagram.
   */
  void rename(Diagram diagram);

  /**
   * Duplicates a diagram, which shows the same elements, and opens the copy.
   *
   * @param diagram the diagram.
   */
  void duplicate(Diagram diagram);

  /**
   * Deletes a diagram after a confirmation, unless it is the last one.
   *
   * @param diagram the diagram.
   */
  void delete(Diagram diagram);

  /**
   * Tells whether a diagram can be deleted.
   *
   * @return {@code true} if the project has several diagrams.
   */
  boolean canDelete();

}
