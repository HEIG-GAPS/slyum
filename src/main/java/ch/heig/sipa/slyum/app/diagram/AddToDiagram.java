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
import ch.heig.sipa.slyum.model.uml.UmlModel;
import ch.heig.sipa.slyum.model.uml.Classifier;
import ch.heig.sipa.slyum.model.uml.ClassifierDisplay;
import ch.heig.sipa.slyum.model.uml.Multi;
import ch.heig.sipa.slyum.model.uml.Relationship;
import ch.heig.sipa.slyum.model.uml.Element;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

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
  static Result add(final Project project, final Diagram diagram, final Element element, final Point location,
                    final Rgb color) {
    if (diagram.node(element.getId()).isPresent()
        || (element instanceof Relationship && isShown(diagram, element))) {
      return Result.SHOWN;
    }
    if (element instanceof Classifier classifier) {
      final NodeLayout node = otherDiagram(project, other -> other.node(classifier.getId()))
          .orElse(new NodeLayout(Rectangle.EMPTY, color, ClassifierDisplay.DEFAULT));
      final double width = node.bounds().width() > 0 ? node.bounds().width() : NEW_WIDTH;
      diagram.putNode(classifier.getId(), node.withBounds(new Rectangle(location.x(), location.y(), width,
                                                                    node.bounds().height())));
      final UmlModel model = project.getModel();
      model.relationshipsOf(classifier).stream().filter(relation -> !diagram.shows(relation.getId()))
           .filter(relation -> endsShown(diagram, relation)).forEach(relation -> show(project, diagram, relation));
      model.elementsOf(AssociationClass.class).stream()
           .filter(associationClass -> associationClass.getAssociation().involves(classifier))
           .forEach(associationClass -> showClass(project, diagram, associationClass));
      showAssociationClasses(project, diagram);
      return Result.ADDED;
    }
    final Relationship relationship = (Relationship) element;
    if (!endsShown(diagram, relationship)) {
      return Result.MISSING_ENDS;
    }
    show(project, diagram, relationship);
    return Result.ADDED;
  }

  /**
   * Shows the relations between classifiers just pasted into a diagram and those it showed before, as when they are
   * added one by one; a relation between two elements pasted is left as it was where they were copied, possibly hidden.
   *
   * @param project the project.
   * @param diagram the diagram.
   * @param placed the identifiers of the classifiers just placed.
   * @param pasted the identifiers of all the classifiers pasted, those that the diagram showed before included.
   */
  static void join(final Project project, final Diagram diagram, final Set<Integer> placed,
                   final Set<Integer> pasted) {
    final Predicate<Relationship> joins = relation -> {
      final List<Integer> ends = relation.getClassifiers().stream().map(Classifier::getId).toList();
      return ends.stream().anyMatch(placed::contains) && !pasted.containsAll(ends);
    };
    final UmlModel model = project.getModel();
    model.getRelationships().stream().filter(joins).filter(relation -> !diagram.shows(relation.getId()))
         .filter(relation -> endsShown(diagram, relation)).forEach(relation -> show(project, diagram, relation));
    model.elementsOf(AssociationClass.class).stream()
         .filter(associationClass -> joins.test(associationClass.getAssociation()))
         .forEach(associationClass -> showClass(project, diagram, associationClass));
    showAssociationClasses(project, diagram);
  }

  /**
   * Shows a relation whose classifiers are shown, with its association classes ({@link #showAssociationClasses}).
   *
   * @param project the project.
   * @param diagram the diagram.
   * @param relationship the relation.
   */
  private static void show(final Project project, final Diagram diagram, final Relationship relationship) {
    final Rgb color = linkColor(project, relationship.getId());
    if (relationship instanceof Multi) {
      diagram.putMulti(relationship.getId(), new MultiLayout(Rectangle.EMPTY, color, Map.of()));
      return;
    }
    diagram.putEdge(relationship.getId(), EdgeLayout.of(color));
  }

  /**
   * Shows the lines of the association classes of a diagram whose class and both ends of whose association it shows:
   * the line of the association, under the identifier of the class, and its dashed line
   * ({@link Diagram#classLineKey}).
   *
   * @param project the project.
   * @param diagram the diagram.
   */
  private static void showAssociationClasses(final Project project, final Diagram diagram) {
    for (final AssociationClass associationClass : project.getModel().elementsOf(AssociationClass.class)) {
      final int id = associationClass.getId();
      if (diagram.node(id).isPresent() && endsShown(diagram, associationClass.getAssociation())) {
        if (diagram.edge(id).isEmpty()) {
          diagram.putEdge(id, EdgeLayout.of(linkColor(project, id)));
        }
        if (diagram.edge(Diagram.classLineKey(id)).isEmpty()) {
          diagram.putEdge(Diagram.classLineKey(id), EdgeLayout.of(linkColor(project, id)));
        }
      }
    }
  }

  /**
   * Returns the place of an association class added with its association: under the middle of the top left corners
   * of the classifiers of the association, by {@value #CLASS_BELOW}.
   *
   * @param diagram the diagram, which shows the classifiers.
   * @param relationship the association.
   *
   * @return the top left corner of the class.
   */
  private static Point below(final Diagram diagram, final Relationship relationship) {
    final List<Rectangle> ends = relationship.getClassifiers().stream().map(entity -> diagram.node(entity.getId()))
                                         .flatMap(Optional::stream).map(NodeLayout::bounds).toList();
    final double x = ends.stream().mapToDouble(Rectangle::x).average().orElse(0);
    final double y = ends.stream().mapToDouble(Rectangle::y).average().orElse(0);
    return new Point(x, y + CLASS_BELOW);
  }

  /**
   * Shows a relation just created in every diagram of the project that shows all its classifiers (issue 126 of
   * GitLab).
   *
   * @param project the project.
   * @param relationship the relation, of the model of the project.
   */
  public static void spread(final Project project, final Relationship relationship) {
    project.getDiagrams().forEach(diagram -> spread(project, diagram, relationship));
  }

  /**
   * Shows an element just created by a tool of the links in every diagram that shows its classifiers: an association
   * class ({@link #spread(Project, AssociationClass)}) or a relation ({@link #spread(Project, Relationship)}).
   *
   * @param project the project.
   * @param element the association class or the relation, of the model of the project.
   */
  public static void spread(final Project project, final Element element) {
    if (element instanceof AssociationClass associationClass) {
      spread(project, associationClass);
    } else {
      spread(project, (Relationship) element);
    }
  }

  /**
   * Shows an association class or a relation in a diagram, if it shows its classifiers.
   *
   * @param project the project.
   * @param diagram the diagram, of the project.
   * @param element the association class or the relation, of the model of the project.
   */
  static void spread(final Project project, final Diagram diagram, final Element element) {
    if (element instanceof AssociationClass associationClass) {
      showClass(project, diagram, associationClass);
      return;
    }
    final Relationship relationship = (Relationship) element;
    if (endsShown(diagram, relationship) && !diagram.shows(relationship.getId())) {
      show(project, diagram, relationship);
    }
  }

  /**
   * Shows an association class just created, or made of a class and a binary association ({@code Project.attach}),
   * in every diagram that shows both ends of its association ({@link #showClass}).
   *
   * @param project the project.
   * @param associationClass the association class.
   */
  public static void spread(final Project project, final AssociationClass associationClass) {
    project.getDiagrams().forEach(diagram -> showClass(project, diagram, associationClass));
  }

  /**
   * Shows an association class in a diagram that shows both ends of its association, as an association with its
   * association class in Slyum 5.x (issue 126 of GitLab): its class, placed below its association when the diagram
   * does not show it, its association and its dashed line.
   *
   * @param project the project.
   * @param diagram the diagram.
   * @param associationClass the association class.
   */
  private static void showClass(final Project project, final Diagram diagram,
                                final AssociationClass associationClass) {
    if (!endsShown(diagram, associationClass.getAssociation())) {
      return;
    }
    if (diagram.node(associationClass.getId()).isEmpty()) {
      add(project, diagram, associationClass, below(diagram, associationClass.getAssociation()), NEW_COLOR);
    }
    showAssociationClasses(project, diagram);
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
   * Tells whether a diagram draws an element: a link keeps its place in a diagram whose classifiers are hidden, to
   * find its route again with them, but is not drawn there meanwhile.
   *
   * @param diagram the diagram.
   * @param element a classifier or a relation of the model.
   *
   * @return {@code true} for a classifier or an n-ary association of the diagram, or for a link of the diagram whose
   *     classifiers are shown too.
   */
  public static boolean isShown(final Diagram diagram, final Element element) {
    return switch (element) {
      case Classifier classifier -> diagram.node(classifier.getId()).isPresent();
      case Multi multi -> diagram.multi(multi.getId()).isPresent();
      case Relationship relationship -> diagram.edge(relationship.getId()).isPresent()
                                        && endsShown(diagram, relationship);
      default -> false;
    };
  }

  /**
   * Tells whether a diagram shows every classifier of a relation.
   *
   * @param diagram the diagram.
   * @param relationship the relation.
   *
   * @return {@code true} if each of its classifiers is a node of the diagram.
   */
  static boolean endsShown(final Diagram diagram, final Relationship relationship) {
    return relationship.getClassifiers().stream().allMatch(entity -> diagram.node(entity.getId()).isPresent());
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
