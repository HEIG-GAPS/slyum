package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.EdgeLayout;
import ch.heig.sipa.slyum.model.project.MultiLayout;
import ch.heig.sipa.slyum.model.project.NodeLayout;
import ch.heig.sipa.slyum.model.project.Note;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.uml.AssociationClass;
import ch.heig.sipa.slyum.model.uml.Classifier;
import ch.heig.sipa.slyum.model.uml.Relationship;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Shows in a diagram what another one shows, or a part of it (issue 127 of GitLab): the <b>same elements</b> of the
 * model and the same notes of the project, with the places, the colours, the displays and the routes they have there.
 * Nothing is added to the model, hence nor to the tree of the project (decided by the maintainer, 2026-12-15); the
 * layout of each diagram then evolves on its own.
 *
 * <p>A part of a diagram is a {@link Diagram} out of the project ({@link #part}), which holds the layouts only.</p>
 *
 * <p>Stateless; the projects are not thread-safe, so a call is confined to their thread.</p>
 */
public final class DiagramCopy {

  // *******************************************************************************************************************
  // Construction & Initialization
  // *******************************************************************************************************************

  /**
   * Not instantiable.
   */
  private DiagramCopy() {
  }

  // *******************************************************************************************************************
  // Copy
  // *******************************************************************************************************************

  /**
   * Shows in an empty diagram everything that another diagram of the project shows, at the same place.
   *
   * @param source the diagram copied.
   * @param target the empty diagram.
   */
  public static void all(final Diagram source, final Diagram target) {
    source.getNodes().forEach(target::putNode);
    source.getEdges().forEach(target::putEdge);
    source.getMultis().forEach(target::putMulti);
    source.getNotes().forEach(target::addNote);
  }

  /**
   * Returns a part of a diagram: classifiers, the relations it shows between them, and notes.
   *
   * @param project the project of the diagram.
   * @param source the diagram.
   * @param ids the identifiers of the elements chosen, those that are not a classifier shown being ignored.
   * @param notes the notes chosen, of the diagram.
   *
   * @return the layouts of the part, empty if nothing can be copied.
   */
  static Diagram part(final Project project, final Diagram source, final Collection<Integer> ids,
                      final List<Note> notes) {
    final Diagram part = new Diagram(source.getName(), source.getType(), source.getModelId());
    source.getNodes().forEach((id, node) -> {
      if (ids.contains(id)) {
        part.putNode(id, node);
      }
    });
    source.getEdges().forEach((key, edge) -> {
      if (hasEnds(project, part, key)) {
        part.putEdge(key, edge);
      }
    });
    source.getMultis().forEach((id, multi) -> {
      if (hasEnds(project, part, id)) {
        part.putMulti(id, multi);
      }
    });
    notes.forEach(part::addNote);
    return part;
  }

  /**
   * Tells whether a diagram shows everything a line joins.
   *
   * @param project the project.
   * @param diagram the diagram.
   * @param key the key of the line: the identifier of a relation or of an association class, or the key of the dashed
   *     line of an association class ({@link Diagram#classLineKey}).
   *
   * @return {@code true} if the element exists and the diagram shows its classifiers, the association class included.
   */
  private static boolean hasEnds(final Project project, final Diagram diagram, final int key) {
    return ends(project, Math.abs(key)).filter(diagram.getNodes().keySet()::containsAll).isPresent();
  }

  /**
   * Returns what the lines of an element join.
   *
   * @param project the project.
   * @param id the identifier of a relation or of an association class.
   *
   * @return the identifiers of its classifiers, the association class included, or nothing if there is no such
   *     element any more.
   */
  private static Optional<Set<Integer>> ends(final Project project, final int id) {
    return project.getModel().find(id).flatMap(element -> switch (element) {
      case Relationship relation -> Optional.of(relation.getClassifiers().stream());
      case AssociationClass linked -> Optional.of(Stream.concat(Stream.of(linked),
                                                                linked.getAssociation().getClassifiers().stream()));
      default -> Optional.<Stream<Classifier>>empty();
    }).map(classifiers -> classifiers.map(Classifier::getId).collect(Collectors.toSet()));
  }

  // *******************************************************************************************************************
  // Paste
  // *******************************************************************************************************************

  /**
   * Shows a part of a diagram in a diagram of the same project.
   *
   * <p><b>Algorithm</b>: what the diagram shows already stays as it is; the other classifiers and notes are placed as
   * in the part, all shifted down and right by steps of the grid until none hides an element placed there. The
   * relations of the part follow, with their route when all their ends are placed with it, otherwise straight; then
   * the relations of the classifiers placed to those that the diagram showed before, as when a classifier is added
   * from the tree ({@link AddToDiagram}). What was deleted from the project since the copy is ignored.</p>
   *
   * @param project the project.
   * @param part the part.
   * @param target the diagram.
   *
   * @return what the diagram shows of the part, to be selected: the classifiers, the relations, the notes.
   */
  static List<Selected> paste(final Project project, final Diagram part, final Diagram target) {
    final Map<Integer, NodeLayout> placed = new LinkedHashMap<>(part.getNodes());
    placed.keySet().removeIf(id -> target.node(id).isPresent()
                                   || project.getModel().find(id, Classifier.class).isEmpty());
    final List<Note> notes = part.getNotes().stream().filter(note -> target.indexOfNote(note.id()).isEmpty())
                                 .filter(note -> project.note(note.id()).isPresent()).toList();
    final double offset = offset(target, Stream.concat(placed.values().stream().map(NodeLayout::bounds),
                                                       notes.stream().map(Note::bounds)).toList());
    placed.forEach((id, node) -> target.putNode(id, node.withBounds(node.bounds().translate(offset, offset))));
    pasteLines(project, part, target, placed.keySet(), offset);
    for (final Note note : notes) {
      target.addNote(pasted(project.note(note.id()).orElseThrow(), note, placed.keySet(), offset));
    }
    AddToDiagram.join(project, target, placed.keySet(), part.getNodes().keySet());
    return shown(part, target);
  }

  /**
   * Shows the relations of a part that a diagram does not show yet and whose ends it shows.
   *
   * @param project the project.
   * @param part the part.
   * @param target the diagram, the classifiers of the part placed.
   * @param placed the identifiers of the classifiers placed with the part.
   * @param offset the offset of the part.
   */
  private static void pasteLines(final Project project, final Diagram part, final Diagram target,
                                 final Set<Integer> placed, final double offset) {
    part.getEdges().forEach((key, edge) -> {
      if (target.edge(key).isEmpty() && hasEnds(project, target, key)) {
        target.putEdge(key, placed.containsAll(ends(project, Math.abs(key)).orElseThrow())
                            ? edge.translate(offset, offset) : EdgeLayout.of(edge.color()));
      }
    });
    part.getMultis().forEach((id, multi) -> {
      if (target.multi(id).isEmpty() && hasEnds(project, target, id)) {
        target.putMulti(id, placed.containsAll(ends(project, id).orElseThrow())
                            ? translate(multi, offset) : new MultiLayout(Rectangle.EMPTY, multi.color(), Map.of()));
      }
    });
  }

  /**
   * Moves an n-ary association.
   *
   * @param multi its layout.
   * @param offset the offset, down and right.
   *
   * @return its layout moved, with its lines.
   */
  private static MultiLayout translate(final MultiLayout multi, final double offset) {
    final Map<Integer, EdgeLayout> lines = new LinkedHashMap<>();
    multi.lines().forEach((end, line) -> lines.put(end, line.translate(offset, offset)));
    return multi.withBounds(multi.bounds().translate(offset, offset)).withLines(lines);
  }

  /**
   * Returns a note as it is pasted: its text and its attachments of now, the same in every diagram, its place of the
   * part, and the routes of the part towards the elements placed with it, the other ones straight.
   *
   * @param current the note of the project.
   * @param copied the note of the part.
   * @param placed the identifiers of the classifiers placed with the part.
   * @param offset the offset of the part.
   *
   * @return the note to add to the diagram.
   */
  private static Note pasted(final Note current, final Note copied, final Set<Integer> placed, final double offset) {
    final Map<Integer, EdgeLayout> routes = new LinkedHashMap<>();
    copied.links().stream().filter(link -> placed.contains(link.elementId()))
          .forEach(link -> routes.put(link.elementId(), link.route().translate(offset, offset)));
    return new Note(current.id(), current.text(), copied.bounds().translate(offset, offset), copied.color(),
                    current.links().stream().map(link -> new Note.Link(
                        link.elementId(), routes.getOrDefault(link.elementId(),
                                                              EdgeLayout.of(link.route().color())))).toList());
  }

  /**
   * Returns the offset at which no element placed hides another one.
   *
   * @param target the diagram.
   * @param bounds the bounds of the elements to place.
   *
   * @return 0 when their places are free, otherwise the first multiple of the grid (the default one without grid) at
   *     which none has the top left corner of an element of the diagram.
   */
  private static double offset(final Diagram target, final List<Rectangle> bounds) {
    final double step = target.getGridSize() > 0 ? target.getGridSize() : Diagram.DEFAULT_GRID;
    final Set<Point> taken = new HashSet<>();
    target.getNodes().values().forEach(node -> taken.add(node.bounds().location()));
    target.getNotes().forEach(note -> taken.add(note.bounds().location()));
    double offset = 0;
    while (hides(bounds, offset, taken)) {
      offset += step;
    }
    return offset;
  }

  /**
   * Tells whether an element placed at an offset would hide another one.
   *
   * @param bounds the bounds of the elements to place.
   * @param offset the offset.
   * @param taken the top left corners of the elements of the diagram.
   *
   * @return {@code true} if one of them would have the corner of an element of the diagram.
   */
  private static boolean hides(final List<Rectangle> bounds, final double offset, final Set<Point> taken) {
    return bounds.stream().map(Rectangle::location).map(corner -> corner.translate(offset, offset))
                 .anyMatch(taken::contains);
  }

  /**
   * Returns what a diagram shows of a part.
   *
   * @param part the part.
   * @param target the diagram.
   *
   * @return the selections of its classifiers, of its relations and of its notes.
   */
  private static List<Selected> shown(final Diagram part, final Diagram target) {
    final Set<Integer> ids = new LinkedHashSet<>(part.getNodes().keySet());
    part.getEdges().keySet().stream().filter(key -> key > 0).forEach(ids::add);
    ids.addAll(part.getMultis().keySet());
    final List<Selected> selected = new ArrayList<>(ids.stream().filter(target::shows).map(Selected::element)
                                                       .toList());
    part.getNotes().forEach(note -> target.indexOfNote(note.id()).ifPresent(
        index -> selected.add(Selected.note(index))));
    return List.copyOf(selected);
  }

}
