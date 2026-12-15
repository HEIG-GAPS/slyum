package ch.heig.sipa.slyum.model.project;

import ch.heig.sipa.slyum.model.uml.UmlModel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.stream.IntStream;

/**
 * A diagram of a project: a presentation of some elements of the model, with their places, their colours and the
 * routes of their links, and the notes of the diagram. Several diagrams may show the same element (the "views" of
 * Slyum 5.x).
 *
 * <p>A diagram has a {@link DiagramType} (its notation and its kind), fixed when it is created: a conversion to another
 * type, if requested, creates a new diagram (AGENTS.md §2).</p>
 *
 * <p>The layouts are immutable values ({@link NodeLayout}, {@link EdgeLayout}, {@link MultiLayout}, {@link Note})
 * replaced when they change; every change is reported to the listeners of the diagram.</p>
 *
 * <p>The nodes are the classifiers shown (by identifier of the classifier); the edges are the binary relations
 * shown (by identifier of the relation) and the dashed lines of the association classes (by identifier of the
 * association class); the n-ary associations have their own layouts (by identifier of the association). The notes are
 * the copies of the notes of the project that the diagram shows, each one once ({@link Note}).</p>
 *
 * <p>Not thread-safe: confined to the JavaFX Application Thread, or to the thread that reads or writes it.</p>
 */
public final class Diagram {

  /** The size of the grid of a new diagram, as in Slyum 5.x. */
  public static final int DEFAULT_GRID = 10;
  /** The name of the parameter holding a layout, in the messages of the null checks. */
  private static final String LAYOUT = "layout";

  /** The type, fixed when the diagram is created. */
  private final DiagramType type;
  /** The identifier of the model shown, among the models of the project, fixed when the diagram is created. */
  private final int modelId;
  /** The version, free text, possibly empty, shown in the title block of the exports. */
  private String version = "";
  /** The name. */
  private String name;
  /** {@code true} if the diagram is open in a tab. */
  private boolean open = true;
  /** The size of the grid, 0 for none. */
  private int gridSize = DEFAULT_GRID;
  /** The layouts of the nodes, by identifier of the classifier. */
  private final Map<Integer, NodeLayout> nodes = new LinkedHashMap<>();
  /**
   * The layouts of the links, by identifier of the relation or of the association class (the line of its
   * association), and the dashed lines of the association classes by {@link #classLineKey}.
   */
  private final Map<Integer, EdgeLayout> edges = new LinkedHashMap<>();
  /** The layouts of the n-ary associations, by identifier of the association. */
  private final Map<Integer, MultiLayout> multis = new LinkedHashMap<>();
  /** The notes, in order. */
  private final List<Note> notes = new ArrayList<>();
  /** The listeners, each one receiving the diagram after a change of its name, of a layout or of a note. */
  private final List<Consumer<Diagram>> listeners = new CopyOnWriteArrayList<>();

  /**
   * Creates an empty diagram of the default type, {@link DiagramType#DEFAULT}, showing the first model of the
   * project.
   *
   * @param name the name of the diagram.
   *
   * @throws NullPointerException if the name is {@code null}.
   */
  public Diagram(final String name) {
    this(name, DiagramType.DEFAULT);
  }

  /**
   * Creates an empty diagram of a type, showing the first model of the project ({@link UmlModel#DEFAULT_ID}).
   *
   * @param name the name of the diagram.
   * @param type the type of the diagram, fixed for its whole life.
   *
   * @throws NullPointerException if the name or the type is {@code null}.
   */
  public Diagram(final String name, final DiagramType type) {
    this(name, type, UmlModel.DEFAULT_ID);
  }

  /**
   * Creates an empty diagram of a type, showing a model of the project.
   *
   * @param name the name of the diagram.
   * @param type the type of the diagram, fixed for its whole life.
   * @param modelId the identifier of the model shown, among the models of the project, fixed for the whole life of
   *                the diagram.
   *
   * @throws NullPointerException if the name or the type is {@code null}.
   */
  public Diagram(final String name, final DiagramType type, final int modelId) {
    this.name = Objects.requireNonNull(name, "name");
    this.type = Objects.requireNonNull(type, "type");
    this.modelId = modelId;
  }

  /**
   * Returns the identifier of the model shown by the diagram ({@link Project#modelOf(Diagram)}).
   *
   * @return the identifier of the model, among the models of the project.
   */
  public int getModelId() {
    return modelId;
  }

  /**
   * Registers a listener of the changes: of the name, of a layout or of a note.
   *
   * @param listener the listener, which receives the diagram changed.
   */
  public void addListener(final Consumer<Diagram> listener) {
    listeners.add(Objects.requireNonNull(listener, "listener"));
  }

  /**
   * Unregisters a listener.
   *
   * @param listener the listener.
   */
  public void removeListener(final Consumer<Diagram> listener) {
    listeners.remove(listener);
  }

  /**
   * Returns the type.
   *
   * @return the type of the diagram: its notation and its kind.
   */
  public DiagramType getType() {
    return type;
  }

  /**
   * Returns the name.
   *
   * @return the name.
   */
  public String getName() {
    return name;
  }

  /**
   * Changes the name.
   *
   * @param newName the name.
   *
   * @throws NullPointerException if the name is {@code null}.
   */
  public void setName(final String newName) {
    name = Objects.requireNonNull(newName, "name");
    changed();
  }

  /**
   * Returns the version.
   *
   * @return the version, free text, empty if there is none.
   */
  public String getVersion() {
    return version;
  }

  /**
   * Changes the version.
   *
   * @param newVersion the version, free text (e.g. "1.2"), empty for none.
   *
   * @throws NullPointerException if the version is {@code null}.
   */
  public void setVersion(final String newVersion) {
    version = Objects.requireNonNull(newVersion, "version");
    changed();
  }

  /**
   * Tells whether the diagram is open in a tab.
   *
   * @return {@code true} if it is open.
   */
  public boolean isOpen() {
    return open;
  }

  /**
   * Changes whether the diagram is open in a tab.
   *
   * @param newOpen {@code true} if it is open.
   */
  public void setOpen(final boolean newOpen) {
    open = newOpen;
    changed();
  }

  /**
   * Returns the size of the grid.
   *
   * @return the step of the grid, 0 for none.
   */
  public int getGridSize() {
    return gridSize;
  }

  /**
   * Changes the size of the grid.
   *
   * @param newGridSize the step of the grid, 0 for none.
   *
   * @throws IllegalArgumentException if the size is negative.
   */
  public void setGridSize(final int newGridSize) {
    if (newGridSize < 0) {
      throw new IllegalArgumentException("The size of a grid cannot be negative.");
    }
    gridSize = newGridSize;
    changed();
  }

  /**
   * Returns the layouts of the nodes.
   *
   * @return the layouts by identifier of the classifier, in the order they were added, unmodifiable.
   */
  public Map<Integer, NodeLayout> getNodes() {
    return copy(nodes);
  }

  /**
   * Returns the layout of a node.
   *
   * @param id the identifier of the classifier.
   *
   * @return the layout, or nothing if the classifier is not shown.
   */
  public Optional<NodeLayout> node(final int id) {
    return Optional.ofNullable(nodes.get(id));
  }

  /**
   * Shows a node, or replaces its layout.
   *
   * @param id the identifier of the classifier.
   * @param layout the layout.
   *
   * @throws NullPointerException if the layout is {@code null}.
   */
  public void putNode(final int id, final NodeLayout layout) {
    nodes.put(id, Objects.requireNonNull(layout, LAYOUT));
    changed();
  }

  /**
   * Changes the order in which the classifiers are drawn: the one drawn last is on top of the others.
   *
   * @param ids the identifiers of the classifiers moved; those not shown by the diagram are ignored.
   * @param order the change of order.
   *
   * @return {@code true} if the order changed, the listeners then told.
   */
  public boolean order(final Set<Integer> ids, final ZOrder order) {
    final List<Integer> before = List.copyOf(nodes.keySet());
    final List<Integer> after = order.apply(before, ids);
    if (after.equals(before)) {
      return false;
    }
    final Map<Integer, NodeLayout> copy = new LinkedHashMap<>(nodes);
    nodes.clear();
    after.forEach(id -> nodes.put(id, copy.get(id)));
    changed();
    return true;
  }

  /**
   * Returns the layouts of the links.
   *
   * @return the layouts by identifier of the relation or of the association class, in the order they were added,
   *         unmodifiable.
   */
  public Map<Integer, EdgeLayout> getEdges() {
    return copy(edges);
  }

  /**
   * Returns the layout of a link.
   *
   * @param id the identifier of the relation or of the association class.
   *
   * @return the layout, or nothing if the link is not shown.
   */
  public Optional<EdgeLayout> edge(final int id) {
    return Optional.ofNullable(edges.get(id));
  }

  /**
   * Shows a link, or replaces its layout.
   *
   * @param id the identifier of the relation or of the association class.
   * @param layout the layout.
   *
   * @throws NullPointerException if the layout is {@code null}.
   */
  public void putEdge(final int id, final EdgeLayout layout) {
    edges.put(id, Objects.requireNonNull(layout, LAYOUT));
    changed();
  }

  /**
   * Returns the layouts of the n-ary associations.
   *
   * @return the layouts by identifier of the association, in the order they were added, unmodifiable.
   */
  public Map<Integer, MultiLayout> getMultis() {
    return copy(multis);
  }

  /**
   * Returns the layout of an n-ary association.
   *
   * @param id the identifier of the association.
   *
   * @return the layout, or nothing if the association is not shown.
   */
  public Optional<MultiLayout> multi(final int id) {
    return Optional.ofNullable(multis.get(id));
  }

  /**
   * Shows an n-ary association, or replaces its layout.
   *
   * @param id the identifier of the association.
   * @param layout the layout.
   *
   * @throws NullPointerException if the layout is {@code null}.
   */
  public void putMulti(final int id, final MultiLayout layout) {
    multis.put(id, Objects.requireNonNull(layout, LAYOUT));
    changed();
  }

  /**
   * Returns the key of the dashed line of an association class among the links of a diagram: the opposite of its
   * identifier, the identifier itself being the key of the line of its association, so that the diagram keeps the two
   * lines of the one element apart (decided by the maintainer on 2026-12-11).
   *
   * @param id the identifier of the association class.
   *
   * @return the key of its dashed line, negative.
   */
  public static int classLineKey(final int id) {
    return -id;
  }

  /**
   * Hides an element of the model: its node, its link or its n-ary association, and the dashed line of an
   * association class. The lines of the notes attached to it are kept, not drawn, so that they appear again with the
   * element (issue #116 of GitHub).
   *
   * @param id the identifier of the element.
   *
   * @return {@code true} if the diagram showed the element.
   */
  public boolean hide(final int id) {
    final boolean node = nodes.remove(id) != null;
    final boolean line = edges.remove(id) != null;
    final boolean classLine = edges.remove(classLineKey(id)) != null;
    final boolean edge = line || classLine;
    final boolean multi = multis.remove(id) != null;
    final boolean shown = node || edge || multi;
    if (shown) {
      changed();
    }
    return shown;
  }

  /**
   * Removes the lines of the notes attached to an element, removed from the model.
   *
   * @param id the identifier of the element.
   *
   * @return {@code true} if a note was attached to it.
   */
  public boolean detach(final int id) {
    boolean linked = false;
    for (int index = 0; index < notes.size(); index++) {
      final Note note = notes.get(index);
      if (note.isAttachedTo(id)) {
        notes.set(index, note.withLinks(note.links().stream().filter(link -> link.elementId() != id).toList()));
        linked = true;
      }
    }
    if (linked) {
      changed();
    }
    return linked;
  }

  /**
   * Tells whether the diagram shows an element of the model.
   *
   * @param id the identifier of the element.
   *
   * @return {@code true} if it is a node, a link or an n-ary association of the diagram.
   */
  public boolean shows(final int id) {
    return nodes.containsKey(id) || edges.containsKey(id) || multis.containsKey(id);
  }

  /**
   * Returns the notes.
   *
   * @return the notes, in order, unmodifiable.
   */
  public List<Note> getNotes() {
    return List.copyOf(notes);
  }

  /**
   * Returns the position of a note.
   *
   * @param id the identifier of the note.
   *
   * @return its position among the notes, or nothing if the diagram does not show it.
   */
  public OptionalInt indexOfNote(final int id) {
    return IntStream.range(0, notes.size()).filter(index -> notes.get(index).id() == id).findFirst();
  }

  /**
   * Adds a note at the end.
   *
   * @param note the note, not shown by the diagram yet.
   *
   * @return the position of the note.
   *
   * @throws NullPointerException if the note is {@code null}.
   * @throws IllegalArgumentException if the diagram shows a note of the same identifier.
   */
  public int addNote(final Note note) {
    Objects.requireNonNull(note, "note");
    if (indexOfNote(note.id()).isPresent()) {
      throw new IllegalArgumentException("The diagram shows this note already.");
    }
    notes.add(note);
    changed();
    return notes.size() - 1;
  }

  /**
   * Replaces a note by another state of the same note.
   *
   * @param index the position of the note.
   * @param note the new note, of the same identifier.
   *
   * @throws IndexOutOfBoundsException if there is no note at this position.
   * @throws NullPointerException if the note is {@code null}.
   * @throws IllegalArgumentException if the identifier of the note changes.
   */
  public void setNote(final int index, final Note note) {
    Objects.requireNonNull(note, "note");
    if (notes.get(index).id() != note.id()) {
      throw new IllegalArgumentException("A note keeps its identifier.");
    }
    notes.set(index, note);
    changed();
  }

  /**
   * Removes a note.
   *
   * @param index the position of the note.
   *
   * @return the note removed.
   *
   * @throws IndexOutOfBoundsException if there is no note at this position.
   */
  public Note removeNote(final int index) {
    final Note removed = notes.remove(index);
    changed();
    return removed;
  }

  /**
   * Returns an unmodifiable copy of a map that keeps its order.
   *
   * @param map the map.
   * @param <V> the type of the values.
   *
   * @return the copy.
   */
  private static <V> Map<Integer, V> copy(final Map<Integer, V> map) {
    return Collections.unmodifiableMap(new LinkedHashMap<>(map));
  }

  /**
   * Reports a change to the listeners.
   */
  private void changed() {
    listeners.forEach(listener -> listener.accept(this));
  }

}
