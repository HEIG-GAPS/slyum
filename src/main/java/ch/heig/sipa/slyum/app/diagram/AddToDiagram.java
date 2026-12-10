package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.EdgeLayout;
import ch.heig.sipa.slyum.model.project.MultiLayout;
import ch.heig.sipa.slyum.model.project.NodeLayout;
import ch.heig.sipa.slyum.model.project.Note;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.uml.AssociationClass;
import ch.heig.sipa.slyum.model.uml.ClassModel;
import ch.heig.sipa.slyum.model.uml.Entity;
import ch.heig.sipa.slyum.model.uml.EntityDisplay;
import ch.heig.sipa.slyum.model.uml.Multi;
import ch.heig.sipa.slyum.model.uml.Relation;
import ch.heig.sipa.slyum.model.uml.UmlElement;

import java.util.List;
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
 * <p><b>Relation</b>: shown only when the diagram shows all its classifiers, with its association classes, which
 * appear with it (issue 126 of GitLab); a relation created is shown by every diagram that shows its classifiers
 * ({@link #spread}). A link is drawn straight, an n-ary diamond at the centre of its classifiers; its colour is the
 * one it has in another diagram, or that of a new link.</p>
 *
 * <p><b>Note</b> ({@link #addNote}): a note of the project shown by another diagram, with its lines (issue #116 of
 * GitHub).</p>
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
  /** The distance between an association class shown with its association and its classifiers. */
  public static final double CLASS_BELOW = 80;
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
   * Shows a relation whose classifiers are shown, with its association classes ({@link #showAssociationClasses}).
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
    showAssociationClasses(project, diagram, relation);
  }

  /**
   * Shows the association classes of a binary association shown by a diagram, which appear with it (issue 126 of
   * GitLab): a class not shown yet is added ({@link #add}) under the middle of the classifiers of the association,
   * with its own relations; the dashed line of a class shown is added.
   *
   * @param project the project.
   * @param diagram the diagram, which shows the association.
   * @param relation the association.
   */
  private static void showAssociationClasses(final Project project, final Diagram diagram, final Relation relation) {
    project.getModel().elementsOf(AssociationClass.class).stream()
           .filter(associationClass -> associationClass.getAssociation() == relation)
           .forEach(associationClass -> showAssociationClass(project, diagram, associationClass));
  }

  /**
   * Shows an association class whose association a diagram shows: the class, added under the middle of the
   * classifiers of the association when the diagram does not show it, otherwise its dashed line if it is missing.
   *
   * @param project the project.
   * @param diagram the diagram.
   * @param associationClass the association class.
   */
  private static void showAssociationClass(final Project project, final Diagram diagram,
                                           final AssociationClass associationClass) {
    final int id = associationClass.getId();
    if (diagram.node(id).isEmpty()) {
      add(project, diagram, associationClass, below(diagram, associationClass.getAssociation()), NEW_COLOR);
      return;
    }
    if (diagram.edge(id).isEmpty()) {
      diagram.putEdge(id, EdgeLayout.of(linkColor(project, id)));
    }
  }


  /**
   * Returns the place of an association class added with its association: under the middle of the top left corners
   * of the classifiers of the association, by {@value #CLASS_BELOW}.
   *
   * @param diagram the diagram, which shows the classifiers.
   * @param relation the association.
   *
   * @return the top left corner of the class.
   */
  private static Point below(final Diagram diagram, final Relation relation) {
    final List<Rectangle> ends = relation.getEntities().stream().map(entity -> diagram.node(entity.getId()))
                                         .flatMap(Optional::stream).map(NodeLayout::bounds).toList();
    final double x = ends.stream().mapToDouble(Rectangle::x).average().orElse(0);
    final double y = ends.stream().mapToDouble(Rectangle::y).average().orElse(0);
    return new Point(x, y + CLASS_BELOW);
  }

  /**
   * Shows a relation just created in every diagram of the project that shows all its classifiers (issue 126 of
   * GitLab), with its association classes; a diagram that shows the relation gets its association classes it does
   * not show.
   *
   * @param project the project.
   * @param relation the relation, of the model of the project.
   */
  public static void spread(final Project project, final Relation relation) {
    for (final Diagram diagram : project.getDiagrams()) {
      if (!endsShown(diagram, relation)) {
        continue;
      }
      if (diagram.shows(relation.getId())) {
        showAssociationClasses(project, diagram, relation);
      } else {
        show(project, diagram, relation);
      }
    }
  }

  /**
   * Shows a note of the project in a diagram that does not show it, as it is in the first diagram that shows it (size,
   * colour, lines): placed at a point, its lines straight; a line to an element the diagram does not show is drawn
   * once the element is shown (issue #116 of GitHub).
   *
   * @param project the project.
   * @param diagram the diagram.
   * @param id the identifier of the note.
   * @param location the top left corner of the note.
   *
   * @return {@link Result#ADDED}, or {@link Result#SHOWN} when the diagram shows the note already.
   *
   * @throws java.util.NoSuchElementException if no diagram shows the note.
   */
  static Result addNote(final Project project, final Diagram diagram, final int id, final Point location) {
    if (diagram.indexOfNote(id).isPresent()) {
      return Result.SHOWN;
    }
    final Note note = project.note(id).orElseThrow();
    diagram.addNote(note.withBounds(Rectangle.of(location, note.bounds().size())).withLinks(
        note.links().stream().map(link -> new Note.Link(link.elementId(), EdgeLayout.of(link.route().color())))
            .toList()));
    return Result.ADDED;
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
