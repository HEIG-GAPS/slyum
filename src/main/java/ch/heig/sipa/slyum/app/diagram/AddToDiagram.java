package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.EdgeLayout;
import ch.heig.sipa.slyum.model.project.MultiLayout;
import ch.heig.sipa.slyum.model.project.NodeLayout;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.uml14.AssociationClass;
import ch.heig.sipa.slyum.model.uml14.ClassModel;
import ch.heig.sipa.slyum.model.uml14.Entity;
import ch.heig.sipa.slyum.model.uml14.EntityDisplay;
import ch.heig.sipa.slyum.model.uml14.Multi;
import ch.heig.sipa.slyum.model.uml14.Relation;
import ch.heig.sipa.slyum.model.uml14.UmlElement;

import java.util.Map;
import java.util.Optional;

/**
 * Adds an element of the model that a diagram does not show to that diagram, as "Add to current view" and the drop of
 * an entity from the tree in Slyum 5.x ({@code GraphicView.addEntityWithRelations}).
 *
 * <p><b>Classifier</b>: placed with its top left corner at the point given, with the size, the colour and the display
 * it has in another diagram of the project, or those of a new classifier; then every relation of the classifier whose
 * classifiers are all shown is shown too (an n-ary association once all its classifiers are), with the dashed line of
 * an association class whose association and class are both shown.</p>
 *
 * <p><b>Relation</b>: shown only when the diagram shows all its classifiers, with the line of its association class
 * when the class is shown. A link is drawn straight, an n-ary diamond at the centre of its classifiers; its colour is
 * the one it has in another diagram, or that of a new link.</p>
 *
 * <p>Stateless; the diagram is not thread-safe, so a call is confined to its thread.</p>
 */
public final class AddToDiagram {

  // *******************************************************************************************************************
  // Constants
  // *******************************************************************************************************************

  /** The width of a new classifier, as Slyum 5.x. */
  public static final double NEW_WIDTH = 150;
  /** The default colour of a new classifier, as Slyum 5.x (cream). */
  public static final Rgb NEW_COLOR = ViewPreferences.DEFAULT.classColor();
  /** The default colour of a new link, as Slyum 5.x. */
  public static final Rgb NEW_LINK_COLOR = Rgb.parse("#404040");

  /**
   * The outcome of an addition.
   */
  public enum Result {

    /** The element is added to the diagram. */
    ADDED,

    /** The diagram shows the element already: nothing changed. */
    SHOWN,

    /** The diagram does not show every classifier of the relation: nothing changed. */
    MISSING_ENDS

  }

  // *******************************************************************************************************************
  // Construction & Initialization
  // *******************************************************************************************************************

  /**
   * Not instantiable.
   */
  private AddToDiagram() {
  }

  // *******************************************************************************************************************
  // Addition
  // *******************************************************************************************************************

  /**
   * Adds an element of the model to a diagram.
   *
   * @param project the project of the diagram.
   * @param diagram the diagram.
   * @param element a classifier or a relation of the model of the project.
   * @param location the top left corner of a classifier.
   * @param color the colour of a classifier that no other diagram shows.
   *
   * @return {@link Result#ADDED}, or why nothing changed.
   */
  static Result add(final Project project, final Diagram diagram, final UmlElement element, final Point location,
                    final Rgb color) {
    if (diagram.node(element.getId()).isPresent() || (element instanceof Relation && diagram.shows(element.getId()))) {
      return Result.SHOWN;
    }
    if (element instanceof Entity entity) {
      final NodeLayout node = otherDiagram(project, other -> other.node(entity.getId()))
          .orElse(new NodeLayout(Rectangle.EMPTY, color, EntityDisplay.DEFAULT));
      final double width = node.bounds().width() > 0 ? node.bounds().width() : NEW_WIDTH;
      diagram.putNode(entity.getId(), node.withBounds(new Rectangle(location.x(), location.y(), width,
                                                                    node.bounds().height())));
      final ClassModel model = project.getModel();
      model.relationsOf(entity).stream().filter(relation -> !diagram.shows(relation.getId()))
           .filter(relation -> endsShown(diagram, relation)).forEach(relation -> show(project, diagram, relation));
      if (entity instanceof AssociationClass associationClass
          && diagram.edge(associationClass.getAssociation().getId()).isPresent()) {
        diagram.putEdge(entity.getId(), EdgeLayout.of(linkColor(project, entity.getId())));
      }
      return Result.ADDED;
    }
    final Relation relation = (Relation) element;
    if (!endsShown(diagram, relation)) {
      return Result.MISSING_ENDS;
    }
    show(project, diagram, relation);
    return Result.ADDED;
  }

  /**
   * Shows a relation whose classifiers are shown, and the line of its association class when the class is shown.
   *
   * @param project the project.
   * @param diagram the diagram.
   * @param relation the relation.
   */
  private static void show(final Project project, final Diagram diagram, final Relation relation) {
    final Rgb color = linkColor(project, relation.getId());
    if (relation instanceof Multi) {
      diagram.putMulti(relation.getId(), new MultiLayout(Rectangle.EMPTY, color, Map.of()));
      return;
    }
    diagram.putEdge(relation.getId(), EdgeLayout.of(color));
    project.getModel().elementsOf(AssociationClass.class).stream()
           .filter(associationClass -> associationClass.getAssociation() == relation)
           .filter(associationClass -> diagram.node(associationClass.getId()).isPresent())
           .forEach(associationClass -> diagram.putEdge(associationClass.getId(),
                                                        EdgeLayout.of(linkColor(project, associationClass.getId()))));
  }

  /**
   * Tells whether a diagram shows every classifier of a relation.
   *
   * @param diagram the diagram.
   * @param relation the relation.
   *
   * @return {@code true} if each of its classifiers is a node of the diagram.
   */
  private static boolean endsShown(final Diagram diagram, final Relation relation) {
    return relation.getEntities().stream().allMatch(entity -> diagram.node(entity.getId()).isPresent());
  }

  /**
   * Returns the colour of a link or of an n-ary association in another diagram, or that of a new link.
   *
   * @param project the project.
   * @param id the identifier of the relation or of the association class.
   *
   * @return the colour.
   */
  private static Rgb linkColor(final Project project, final int id) {
    return otherDiagram(project, other -> other.edge(id).map(EdgeLayout::color)
                                                 .or(() -> other.multi(id).map(MultiLayout::color)))
        .orElse(NEW_LINK_COLOR);
  }

  /**
   * Returns the first layout found in the diagrams of the project.
   *
   * @param project the project.
   * @param layout gives the layout of a diagram, if any.
   * @param <T> the type of the layout.
   *
   * @return the layout of the first diagram that has one, or nothing.
   */
  private static <T> Optional<T> otherDiagram(final Project project,
                                              final java.util.function.Function<Diagram, Optional<T>> layout) {
    return project.getDiagrams().stream().map(layout).flatMap(Optional::stream).findFirst();
  }

}
