package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.geometry.Dimension;
import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.EdgeLayout;
import ch.heig.sipa.slyum.model.project.NodeLayout;
import ch.heig.sipa.slyum.model.project.Note;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.project.ZOrder;
import ch.heig.sipa.slyum.model.uml.Property;
import ch.heig.sipa.slyum.model.uml.Reception;
import ch.heig.sipa.slyum.model.uml.UmlClass;
import ch.heig.sipa.slyum.model.uml.Binary;
import ch.heig.sipa.slyum.model.uml.Dependency;
import ch.heig.sipa.slyum.model.uml.Classifier;
import ch.heig.sipa.slyum.model.uml.Enumeration;
import ch.heig.sipa.slyum.model.uml.EnumerationLiteral;
import ch.heig.sipa.slyum.model.uml.Generalization;
import ch.heig.sipa.slyum.model.uml.Nesting;
import ch.heig.sipa.slyum.model.uml.Member;
import ch.heig.sipa.slyum.model.uml.Operation;
import ch.heig.sipa.slyum.model.uml.ModelException;
import ch.heig.sipa.slyum.model.uml.Multi;
import ch.heig.sipa.slyum.model.uml.Relationship;
import ch.heig.sipa.slyum.model.uml.SimpleClassifier;
import ch.heig.sipa.slyum.model.uml.Specialization;
import ch.heig.sipa.slyum.model.uml.ViewEntity;
import ch.heig.sipa.slyum.render.uml.ClassifierFigure;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * The actions of a {@link DiagramView} on its selection, run from the menus, the tool bar and the context menu: the
 * width, the compartments shown and the colour, hiding, duplicating and deleting, as Slyum 5.x; copy and paste; the
 * alignment ({@link Align}) and the order of drawing ({@link ZOrder}); the reversal of a relation; a note attached to
 * an element; the flags and the order of a member; the zoom on the selection; the overrides and implementations of a
 * generalization ({@link Overrides}).
 *
 * <p>Each action changes the project of the view, then records itself ({@link DiagramView#recordAction}), so that it
 * is one step of the history; a change refused by the model is explained ({@link DiagramView#refuse}) and records
 * nothing.</p>
 *
 * <p>Confined to the JavaFX Application Thread.</p>
 */
public final class SelectionActions {

  // *******************************************************************************************************************
  // Constants
  // *******************************************************************************************************************

  /** The distance between an element and a note attached to it. */
  private static final double NOTE_GAP = 100;
  /** The size of a new note, as the tool of the notes. */
  private static final Dimension NEW_NOTE = new Dimension(150, 60);
  /** The margin around the selection fitted in the viewport. */
  private static final double FIT_MARGIN = 8;

  // *******************************************************************************************************************
  // Attributes
  // *******************************************************************************************************************

  /** The view. */
  private final DiagramView view;
  /** The part of a diagram copied last, shared by the views of a window. */
  private DiagramClipboard clipboard = new DiagramClipboard();
  /** Chooses the overrides and implementations of a generalization; by default, nothing is chosen. */
  private Function<List<Overrides.Candidate>, Optional<List<Operation>>> overridesChooser =
      candidates -> Optional.empty();

  // *******************************************************************************************************************
  // Construction & Initialization
  // *******************************************************************************************************************

  /**
   * Creates the actions of a view.
   *
   * @param view the view.
   */
  SelectionActions(final DiagramView view) {
    this.view = view;
  }

  // *******************************************************************************************************************
  // Width, colour, removal
  // *******************************************************************************************************************

  /**
   * Adjusts the width of the selected classifiers to their content, as Slyum 5.x.
   */
  public void adjustWidth() {
    final Project project = view.project();
    final Diagram diagram = view.diagram();
    for (final Selected selected : view.elements()) {
      diagram.node(selected.id()).ifPresent(node -> project.getModel().find(selected.id(), Classifier.class)
          .ifPresent(entity -> diagram.putNode(
              selected.id(), node.withBounds(node.bounds().resize(new Dimension(
                  ClassifierFigure.preferredWidth(entity, node, project.getDisplay(), view.style(), view.measurer()),
                  node.bounds().height()))))));
    }
    view.recordAction("action.adjust.width");
  }

  /**
   * Shows other compartments of the selected classes and interfaces, as the menu "View" of Slyum 5.x (issue 126 of
   * GitLab); the other elements of the selection are left as they are.
   *
   * @param compartments the attributes and the operations shown, or {@code null} to follow the display of the
   *     project.
   */
  public void showCompartments(final ViewEntity compartments) {
    final Diagram diagram = view.diagram();
    for (final Selected selected : view.elements()) {
      if (view.project().getModel().find(selected.id()).orElse(null) instanceof SimpleClassifier) {
        diagram.node(selected.id()).ifPresent(node -> diagram.putNode(
            selected.id(), node.withDisplay(node.display().withCompartments(compartments))));
      }
    }
    view.recordAction("action.compartments");
  }

  /**
   * Opens the colour chooser and colours the selection, or gives it back its default colour.
   */
  public void chooseColor() {
    if (view.selection().isEmpty()) {
      return;
    }
    final Selected first = view.selection().getFirst();
    final Diagram diagram = view.diagram();
    final Rgb initial = switch (first.kind()) {
      case NOTE -> diagram.getNotes().get(first.note()).color();
      case LINE, NOTE_LINE -> view.routeOf(first).map(EdgeLayout::color).orElse(DiagramView.NEW_LINK_COLOR);
      case ELEMENT -> diagram.node(first.id()).map(NodeLayout::color)
                             .or(() -> diagram.edge(first.id()).map(EdgeLayout::color))
                             .orElse(view.preferences().classColor());
    };
    view.chooseColor(initial, chosen -> chosen.ifPresentOrElse(this::applyColor, this::resetColor));
  }

  /**
   * Colours the selection, if any.
   *
   * @param color the colour.
   */
  public void applyColor(final Rgb color) {
    if (view.selection().isEmpty()) {
      return;
    }
    recolor(color, color, color);
  }

  /**
   * Gives the selection back its default colour (issue #117): the colour of the new classifiers chosen in the
   * settings for a classifier.
   */
  public void resetColor() {
    recolor(view.preferences().classColor(), DiagramView.NEW_LINK_COLOR, DiagramView.NEW_NOTE_COLOR);
  }

  /**
   * Colours the selection and records it: a classifier (an association class without its dashed line, coloured only
   * when the line itself is selected), a link, the lines of an n-ary association, a note, a line alone.
   *
   * @param nodeColor the colour of a classifier.
   * @param linkColor the colour of a link, of a line or of an n-ary association.
   * @param noteColor the colour of a note.
   */
  private void recolor(final Rgb nodeColor, final Rgb linkColor, final Rgb noteColor) {
    final Diagram diagram = view.diagram();
    for (final Selected selected : List.copyOf(view.selection())) {
      switch (selected.kind()) {
        case NOTE -> diagram.setNote(selected.note(), diagram.getNotes().get(selected.note()).withColor(noteColor));
        case LINE, NOTE_LINE -> view.routeOf(selected).ifPresent(edge -> view.putRoute(selected,
                                                                                         edge.withColor(linkColor)));
        default -> recolorElement(diagram, selected.id(), nodeColor, linkColor);
      }
    }
    view.recordAction("action.color");
  }

  /**
   * Colours an element of the diagram: its classifier, its link or the lines of its n-ary association, whichever the
   * diagram shows; the dashed line of an association class, which shares the identifier of its class, keeps its
   * colour.
   *
   * @param diagram the diagram.
   * @param id the identifier of the element.
   * @param nodeColor the colour of a classifier.
   * @param linkColor the colour of a link or of an n-ary association.
   */
  private static void recolorElement(final Diagram diagram, final int id, final Rgb nodeColor,
                                     final Rgb linkColor) {
    final Optional<NodeLayout> node = diagram.node(id);
    if (node.isPresent()) {
      diagram.putNode(id, node.get().withColor(nodeColor));
      return;
    }
    diagram.edge(id).ifPresent(edge -> diagram.putEdge(id, edge.withColor(linkColor)));
    diagram.multi(id).ifPresent(multi -> diagram.putMulti(id, multi.withColor(linkColor)));
  }

  /**
   * Hides the selected elements and notes from this diagram, they stay in the model and in the other diagrams; a line
   * is not hidden alone.
   */
  public void hideSelection() {
    final List<Selected> selected = List.copyOf(view.selection());
    final List<Selected> elements = view.elements();
    view.selection().clear();
    selected.stream().filter(item -> item.is(Selected.Kind.NOTE)).map(Selected::note)
            .sorted(Comparator.reverseOrder()).forEach(view.diagram()::removeNote);
    elements.forEach(item -> view.diagram().hide(item.id()));
    view.recordAction("action.hide");
  }

  /**
   * Duplicates the selected classifiers ({@link Duplicate}), records it and selects the copies.
   */
  public void duplicateSelection() {
    final List<Integer> copies = Duplicate.duplicate(view.project(), view.diagram(),
                                                     view.elements().stream().map(Selected::id).toList());
    if (!copies.isEmpty()) {
      view.recordAction("action.duplicate");
      view.selection().setAll(copies.stream().map(Selected::element).toList());
    }
  }

  /**
   * Copies the selected classifiers and notes, with the relations shown between these classifiers
   * ({@link DiagramCopy#part}, issue 127 of GitLab); the previous copy is kept when none is selected.
   */
  public void copySelection() {
    final List<Note> shown = view.diagram().getNotes();
    final List<Note> notes = view.selection().stream().filter(item -> item.is(Selected.Kind.NOTE))
                                 .map(item -> shown.get(item.note())).toList();
    final Diagram part = DiagramCopy.part(view.project(), view.diagram(),
                                          view.elements().stream().map(Selected::id).toList(), notes);
    if (!part.getNodes().isEmpty() || !part.getNotes().isEmpty()) {
      clipboard.put(part);
    }
  }

  /**
   * Shows in the diagram the elements and the notes copied, the same ones, not copies of them
   * ({@link DiagramCopy#paste}), and selects them; it is recorded only if the diagram did not show them all already.
   */
  public void paste() {
    clipboard.get().ifPresent(part -> {
      final AtomicBoolean changed = new AtomicBoolean();
      final Consumer<Diagram> listener = diagram -> changed.set(true);
      view.diagram().addListener(listener);
      final List<Selected> pasted = DiagramCopy.paste(view.project(), part, view.diagram());
      view.diagram().removeListener(listener);
      if (changed.get()) {
        view.recordAction("action.paste");
      }
      view.selection().setAll(pasted);
    });
  }

  /**
   * Sets the clipboard of the diagrams, shared by the views of a window.
   *
   * @param newClipboard the clipboard.
   */
  public void setClipboard(final DiagramClipboard newClipboard) {
    clipboard = Objects.requireNonNull(newClipboard, "clipboard");
  }

  /**
   * Deletes the selected elements from the model, the selected notes and the selected lines of notes from the project
   * (and so from every diagram); the line of an association class is not deleted alone.
   */
  public void deleteSelection() {
    final Diagram diagram = view.diagram();
    final List<Selected> selected = List.copyOf(view.selection());
    final List<Selected> elements = view.elements();
    view.selection().clear();
    final Project project = view.project();
    final List<Note> notes = diagram.getNotes();
    final List<Map.Entry<Integer, Integer>> lines = selected.stream().filter(item -> item.is(Selected.Kind.NOTE_LINE))
        .map(item -> Map.entry(notes.get(item.note()).id(),
                               notes.get(item.note()).links().get(item.link()).elementId())).toList();
    lines.forEach(line -> project.detachNote(line.getKey(), line.getValue()));
    selected.stream().filter(item -> item.is(Selected.Kind.NOTE)).map(item -> notes.get(item.note()).id())
            .forEach(project::removeNote);
    elements.stream().map(item -> project.getModel().find(item.id())).flatMap(Optional::stream)
            .forEach(project.getModel()::remove);
    view.recordAction("action.delete");
  }

  // *******************************************************************************************************************
  // Arrangement
  // *******************************************************************************************************************

  /**
   * Aligns the selected classifiers and notes ({@link Align}), records it; their links follow them. Nothing happens
   * with fewer than two of them.
   *
   * @param align the side of the alignment.
   */
  public void align(final Align align) {
    final List<Selected> moved = new ArrayList<>();
    final Map<Integer, Rectangle> bounds = new LinkedHashMap<>();
    for (final Selected selected : view.selection()) {
      if (selected.is(Selected.Kind.NOTE)
          || (selected.is(Selected.Kind.ELEMENT) && view.diagram().node(selected.id()).isPresent())) {
        view.boundsOf(selected).ifPresent(rectangle -> {
          bounds.put(moved.size(), rectangle);
          moved.add(selected);
        });
      }
    }
    final Map<Integer, Rectangle> aligned = align.apply(bounds);
    if (aligned.isEmpty()) {
      return;
    }
    aligned.forEach((index, target) -> {
      final Rectangle source = bounds.get(index);
      view.moveOne(moved.get(index), target.x() - source.x(), target.y() - source.y());
    });
    view.recordAction("action.align");
  }

  /**
   * Changes the order of drawing of the selected classifiers ({@link ZOrder}), as "Move top", "Up", "Down" and "Move
   * bottom" of Slyum 5.x, and records it when it changes.
   *
   * @param order the change of order.
   */
  public void order(final ZOrder order) {
    final Set<Integer> ids = new LinkedHashSet<>();
    view.elements().forEach(selected -> ids.add(selected.id()));
    if (view.diagram().order(ids, order)) {
      view.recordAction("action.order");
    }
  }

  /**
   * Reverses the selected relation, as "Change orientation" of Slyum 5.x: the classifiers of its ends are exchanged
   * (a generalization, an inner class, a dependency, a binary association, the one of an association class; an
   * n-ary association has no direction),
   * its route turned around and its labels placed again; a refusal of the model (an interface inheriting from a
   * class) is explained.
   */
  public void reverseSelection() {
    final Optional<Relationship> relation = view.elements().stream()
                                            .map(selected -> EdgeMoves.relationOf(view.project().getModel(),
                                                                                  selected.id()))
                                            .flatMap(Optional::stream).findFirst();
    if (relation.isEmpty()) {
      return;
    }
    try {
      switch (relation.get()) {
        case Generalization generalization -> generalization.reverse();
        case Binary binary -> binary.reverse();
        case Dependency dependency -> dependency.reverse();
        case Nesting inner -> inner.reverse();
        case Multi _ -> {
          return;
        }
      }
    } catch (final ModelException e) {
      view.refuse(e);
      return;
    }
    final int id = relation.get().getId();
    final Diagram diagram = view.diagram();
    diagram.edge(id).ifPresent(edge -> diagram.putEdge(id, edge.withPoints(edge.points().reversed())
                                                                 .withLabels(null, List.of(), List.of())));
    view.recordAction("action.reverse");
  }

  /**
   * Adds a note attached to an element, as "New note" of Slyum 5.x: at the right of a classifier (or of the middle of
   * a link), linked to it, selected and opened for edition.
   *
   * @param id the identifier of the element.
   */
  public void addNoteTo(final int id) {
    final Selected element = Selected.element(id);
    final Rectangle near = EdgeMoves.placeOf(view, element).orElse(Rectangle.EMPTY);
    final Rectangle bounds = Rectangle.of(view.snap(new Point(near.maxX() + NOTE_GAP, near.y())), NEW_NOTE);
    final List<Note.Link> link = List.of(new Note.Link(id, EdgeLayout.of(DiagramView.NEW_LINK_COLOR)));
    final int index = view.diagram().addNote(new Note(view.project().nextId(), "", bounds,
                                                      DiagramView.NEW_NOTE_COLOR, link));
    view.recordAction("action.add.note");
    view.selection().setAll(Selected.note(index));
    view.edit(bounds.center());
  }

  /**
   * Zooms so that the selection fits in the viewport, at most 100 %, then centres the diagram on it; nothing happens
   * without selection.
   */
  public void zoomToSelection() {
    final List<Rectangle> bounds = new ArrayList<>();
    for (final Selected selected : view.selection()) {
      view.boundsOf(selected).ifPresent(bounds::add);
      view.lineOf(selected).ifPresent(link -> bounds.add(Rectangle.union(
          link.points().stream().map(point -> Rectangle.of(point, Dimension.EMPTY)).toList())));
    }
    if (bounds.isEmpty()) {
      return;
    }
    final Rectangle union = Rectangle.union(bounds).grow(FIT_MARGIN);
    final double fit = Math.min(view.getViewportBounds().getWidth() / union.width(),
                                view.getViewportBounds().getHeight() / union.height());
    view.zoomProperty().set(Math.clamp(fit, DiagramView.MIN_ZOOM, 1));
    view.layout();
    view.centerOn(union, false);
  }

  // *******************************************************************************************************************
  // Members and overrides
  // *******************************************************************************************************************

  /**
   * Changes a flag of a classifier or of a member from the context menu (abstract, static), records it; a refusal of
   * the model (an abstract operation in a concrete class) is explained.
   *
   * @param change the change.
   * @param actionKey the key of the name of the action.
   */
  void changeFlag(final Runnable change, final String actionKey) {
    try {
      change.run();
    } catch (final ModelException e) {
      view.refuse(e);
      return;
    }
    view.recordAction(actionKey);
  }

  /**
   * Moves a member of a classifier up or down among the members of its kind, records it.
   *
   * @param classifier the classifier.
   * @param member the attribute, the operation, the reception or the literal.
   * @param offset {@code -1} up, {@code 1} down.
   */
  void moveMember(final Classifier classifier, final Member member, final int offset) {
    switch (member) {
      case Property property -> ((SimpleClassifier) classifier).moveAttribute(property, offset);
      case Operation operation -> ((SimpleClassifier) classifier).moveOperation(operation, offset);
      case Reception reception -> ((UmlClass) classifier).moveReception(reception, offset);
      case EnumerationLiteral value -> ((Enumeration) classifier).moveLiteral(value, offset);
    }
    view.recordAction("action.move.member");
  }

  /**
   * Offers the overrides and implementations of a generalization ({@link Overrides}), as Slyum 5.x: the chooser set by
   * {@link #setOverridesChooser} picks the operations, which are added to (or removed from) the child, and the change
   * is recorded.
   *
   * @param generalization the generalization.
   */
  public void overrides(final Specialization generalization) {
    final List<Overrides.Candidate> candidates = Overrides.of(view.project().getModel(), generalization);
    overridesChooser.apply(candidates).ifPresent(chosen -> {
      if (Overrides.apply(generalization.getSpecific(), candidates, chosen)) {
        view.recordAction("action.overrides");
      }
    });
  }

  /**
   * Offers the overrides and implementations of the first generalization selected, if any.
   */
  public void overridesOfSelection() {
    view.elements().stream().map(selected -> view.project().getModel().find(selected.id()))
        .flatMap(Optional::stream).filter(Specialization.class::isInstance).map(Specialization.class::cast).findFirst()
        .ifPresent(this::overrides);
  }

  /**
   * Sets the chooser of the overrides and implementations: it shows the candidates and gives the operations chosen,
   * or nothing when the user cancels.
   *
   * @param chooser the chooser.
   */
  public void setOverridesChooser(final Function<List<Overrides.Candidate>, Optional<List<Operation>>> chooser) {
    overridesChooser = Objects.requireNonNull(chooser, "chooser");
  }

}
