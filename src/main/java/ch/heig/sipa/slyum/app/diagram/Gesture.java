package ch.heig.sipa.slyum.app.diagram;

/**
 * The gesture of the mouse in progress in a {@link DiagramView}, from the press of the button to its release.
 *
 * <p>Immutable, safe for concurrent use.</p>
 */
enum Gesture {

  /** No gesture. */
  NONE,

  /** Moving the selection. */
  MOVE,

  /** Resizing a classifier or a note. */
  RESIZE,

  /** Drawing a rubber band. */
  RUBBER,

  /** Drawing a link from an element. */
  LINK,

  /**
   * Moving a point of the route of a selected link: a bend or an end, dropped on another classifier to attach the
   * relation to it.
   */
  BEND,

  /** Moving a segment of the route of a link, as Slyum 5.x (issue 126 of GitLab). */
  SEGMENT,

  /** Moving a label of a link: its name, a role or a multiplicity. */
  LABEL

}
