package ch.heig.sipa.slyum.model.project;

import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.uml.AssociationClass;
import ch.heig.sipa.slyum.model.uml.Binary;
import ch.heig.sipa.slyum.model.uml.ClassDisplay;
import ch.heig.sipa.slyum.model.uml.Identifiers;
import ch.heig.sipa.slyum.model.uml.ModelListener;
import ch.heig.sipa.slyum.model.uml.UmlClass;
import ch.heig.sipa.slyum.model.uml.UmlModel;

import java.util.ArrayList;
import java.util.List;
import java.util.NavigableMap;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.ObjIntConsumer;

/**
 * A project of Slyum: its name, its description, its models and its diagrams.
 *
 * <p><b>Models</b>: a project holds one or several models of UML 2.5.1 ({@link UmlModel}), each known by its
 * identifier among the models of the project; each diagram shows one of them ({@link #modelOf(Diagram)}). A new
 * project holds one model, the one the application edits ({@link #getModel()}); the other notations of the roadmap
 * (AGENTS.md §1) will add their models. When an element is removed from a model, every diagram stops showing it.</p>
 *
 * <p><b>Identifiers</b>: the elements of every model and the notes share one space of identifiers, unique in the
 * project ({@link #nextId()}), so that a diagram or a note refers to an element without naming its model.</p>
 *
 * <p>The notes belong to the project too (issue #116 of GitHub): each diagram that shows a note holds a copy of it
 * ({@link Note}), and the project keeps the text and the attachments of the copies of a note equal
 * ({@link #setNoteText}, {@link #attachNote}, {@link #detachNote}). The project keeps the last copy of each note
 * (decided by the maintainer on 2026-12-11): a note hidden from every diagram stays in the project and in its tree,
 * until it is removed ({@link #removeNote}), to be shown again in a diagram.</p>
 *
 * <p>Every change of the project, of its model or of a diagram is reported to the listeners of the project
 * ({@link #addListener}): the window marks the project as modified, the history records it.</p>
 *
 * <p>Not thread-safe: confined to the JavaFX Application Thread, or to the thread that reads or writes it.</p>
 */
public final class Project {


  /** The models, in order, at least one; the first one is the model the application edits. */
  private final List<UmlModel> models = new ArrayList<>();
  /** The largest identifier given so far by {@link #nextId()}. */
  private int lastId;
  /** The space of identifiers shared by the models and the notes. */
  private final Identifiers identifiers = new Identifiers() {

    /**
     * Returns a new identifier, unused by the elements and the notes of the project.
     *
     * @return the identifier.
     */
    @Override
    public int next() {
      return nextId();
    }

    /**
     * Tells whether an element of a model or a note has an identifier.
     *
     * @param id the identifier.
     *
     * @return {@code true} if it is used.
     */
    @Override
    public boolean isUsed(final int id) {
      return models.stream().anyMatch(model -> model.find(id).isPresent()) || note(id).isPresent();
    }

  };
  /** Forwards the changes of a model to the diagrams and to the listeners of the project. */
  private final ModelListener modelListener = new ModelForwarder(this::changed, this::forget);
  /** The diagrams, in order. */
  private final List<Diagram> diagrams = new ArrayList<>();
  /** The listeners, each one receiving the project after a change of the project, its model or its diagrams. */
  private final List<Consumer<Project>> listeners = new CopyOnWriteArrayList<>();
  /** Forwards the changes of a diagram. */
  private final Consumer<Diagram> diagramListener = diagram -> {
    remember(diagram);
    changed();
  };
  /** The diagram selected when the project was last closed, or {@code null}. */
  private Diagram selectedDiagram;
  /** The notes of the project, by identifier: the last copy of each one, whether a diagram shows it or not. */
  private final NavigableMap<Integer, Note> notes = new TreeMap<>();
  /** The name. */
  private String name;
  /** The description, possibly empty, shown in the title block of the exported diagrams. */
  private String description = "";
  /** The authors, free text, possibly empty, shown in the title block of the exported diagrams. */
  private String authors = "";
  /** Whether the exported and printed diagrams have a title block; {@code true} for a new project. */
  private boolean titleBlock = true;
  /** The display of the class diagrams by default. */
  private ClassDisplay display = ClassDisplay.DEFAULT;

  /**
   * Creates an empty project, with one empty model ({@link UmlModel#DEFAULT_ID}) and without diagram.
   *
   * @param name the name of the project.
   *
   * @throws NullPointerException if the name is {@code null}.
   */
  public Project(final String name) {
    this(name, new UmlModel());
  }

  /**
   * Creates a project with its first model, the one the application edits, and without diagram, as a file gives it.
   *
   * @param name the name of the project.
   * @param model the first model, which uses the identifiers of the project from now on.
   *
   * @throws NullPointerException if the name or the model is {@code null}.
   */
  public Project(final String name, final UmlModel model) {
    this.name = Objects.requireNonNull(name, "name");
    attach(Objects.requireNonNull(model, "model"));
  }

  /**
   * Registers a listener of the changes of the project, of its model or of one of its diagrams.
   *
   * @param listener the listener, which receives the project changed.
   */
  public void addListener(final Consumer<Project> listener) {
    listeners.add(Objects.requireNonNull(listener, "listener"));
  }

  /**
   * Unregisters a listener.
   *
   * @param listener the listener.
   */
  public void removeListener(final Consumer<Project> listener) {
    listeners.remove(listener);
  }

  /**
   * Returns the model the application edits: the first model of the project.
   *
   * @return the first model.
   */
  public UmlModel getModel() {
    return models.getFirst();
  }

  /**
   * Returns the models.
   *
   * @return the models, in order, the first one being {@link #getModel()}, unmodifiable.
   */
  public List<UmlModel> getModels() {
    return List.copyOf(models);
  }

  /**
   * Adds a model at the end.
   *
   * @param model the model, not in the project, with an identifier that no model of the project has, and with
   *              elements whose identifiers no element nor note of the project has.
   *
   * @return the model itself.
   *
   * @throws IllegalArgumentException if the model is in the project, if a model has its identifier, or if one of its
   *     elements has the identifier of an element or of a note of the project.
   */
  public UmlModel addModel(final UmlModel model) {
    if (models.stream().anyMatch(other -> other == model || other.getId() == model.getId())) {
      throw new IllegalArgumentException("The model or its identifier is already in the project.");
    }
    if (model.getElements().stream().anyMatch(element -> identifiers.isUsed(element.getId()))) {
      throw new IllegalArgumentException("An identifier of the model is already used in the project.");
    }
    attach(model);
    changed();
    return model;
  }

  /**
   * Removes a model that no diagram shows.
   *
   * @param model the model.
   *
   * @return {@code true} if the model belonged to the project and is removed.
   *
   * @throws IllegalStateException if the model is the last one of the project, or if a diagram shows it.
   */
  public boolean removeModel(final UmlModel model) {
    if (!models.contains(model)) {
      return false;
    }
    if (models.size() == 1 || diagrams.stream().anyMatch(diagram -> diagram.getModelId() == model.getId())) {
      throw new IllegalStateException("The last model of a project, or a model shown by a diagram, is kept.");
    }
    models.remove(model);
    model.removeListener(modelListener);
    changed();
    return true;
  }

  /**
   * Returns the model shown by a diagram.
   *
   * @param diagram the diagram.
   *
   * @return the model whose identifier is the one of the diagram.
   *
   * @throws IllegalArgumentException if no model of the project has the identifier of the model of the diagram.
   */
  public UmlModel modelOf(final Diagram diagram) {
    return models.stream().filter(model -> model.getId() == diagram.getModelId()).findFirst()
                 .orElseThrow(() -> new IllegalArgumentException("The project has no model of this diagram."));
  }

  /**
   * Returns a new identifier, unused by the elements of the models and by the notes of the project.
   *
   * @return one more than the greatest identifier given or used so far.
   */
  public int nextId() {
    final int used = Math.max(models.stream().mapToInt(UmlModel::maxId).max().orElse(0),
                              notes.isEmpty() ? 0 : notes.lastKey());
    lastId = Math.max(lastId, used) + 1;
    return lastId;
  }

  /**
   * Adds a model to the list and makes it use the identifiers and report its changes to the project.
   *
   * @param model the model.
   */
  private void attach(final UmlModel model) {
    models.add(model);
    model.useIdentifiers(identifiers);
    model.addListener(modelListener);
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
   * Returns the description.
   *
   * @return the description, empty if there is none.
   */
  public String getDescription() {
    return description;
  }

  /**
   * Changes the description.
   *
   * @param newDescription the description, empty for none.
   *
   * @throws NullPointerException if the description is {@code null}.
   */
  public void setDescription(final String newDescription) {
    description = Objects.requireNonNull(newDescription, "description");
    changed();
  }

  /**
   * Returns the authors.
   *
   * @return the authors, free text, empty if there is none.
   */
  public String getAuthors() {
    return authors;
  }

  /**
   * Changes the authors.
   *
   * @param newAuthors the authors, free text, empty for none.
   *
   * @throws NullPointerException if the authors are {@code null}.
   */
  public void setAuthors(final String newAuthors) {
    authors = Objects.requireNonNull(newAuthors, "authors");
    changed();
  }

  /**
   * Tells whether the exported and printed diagrams have a title block.
   *
   * @return {@code true} if they have one; {@code true} for a new project.
   */
  public boolean hasTitleBlock() {
    return titleBlock;
  }

  /**
   * Shows or hides the title block of the exported and printed diagrams.
   *
   * @param shown {@code true} to show it.
   */
  public void setTitleBlock(final boolean shown) {
    titleBlock = shown;
    changed();
  }

  /**
   * Returns the display of the class diagrams by default.
   *
   * @return the display.
   */
  public ClassDisplay getDisplay() {
    return display;
  }

  /**
   * Changes the display of the class diagrams by default.
   *
   * @param newDisplay the display.
   *
   * @throws NullPointerException if the display is {@code null}.
   */
  public void setDisplay(final ClassDisplay newDisplay) {
    display = Objects.requireNonNull(newDisplay, "display");
    changed();
  }

  /**
   * Returns the diagrams.
   *
   * @return the diagrams, in order, unmodifiable.
   */
  public List<Diagram> getDiagrams() {
    return List.copyOf(diagrams);
  }

  /**
   * Adds a diagram at the end.
   *
   * @param diagram the diagram, not in the project, showing a model of the project.
   *
   * @return the diagram itself.
   *
   * @throws IllegalArgumentException if the diagram is already in the project, or if the project has no model of
   *     its identifier of model.
   */
  public Diagram addDiagram(final Diagram diagram) {
    if (diagrams.contains(diagram)) {
      throw new IllegalArgumentException("The diagram is already in the project.");
    }
    modelOf(diagram);
    diagrams.add(diagram);
    remember(diagram);
    diagram.addListener(diagramListener);
    changed();
    return diagram;
  }

  /**
   * Removes a diagram; the elements of the model stay in the project.
   *
   * @param diagram the diagram.
   *
   * @return {@code true} if the diagram was in the project.
   */
  public boolean removeDiagram(final Diagram diagram) {
    if (!diagrams.remove(diagram)) {
      return false;
    }
    diagram.removeListener(diagramListener);
    if (selectedDiagram == diagram) {
      selectedDiagram = null;
    }
    changed();
    return true;
  }

  /**
   * Moves a diagram to another position.
   *
   * @param diagram the diagram.
   * @param index the new position, from 0 to the number of diagrams minus one.
   *
   * @throws IllegalArgumentException if the diagram is not in the project.
   * @throws IndexOutOfBoundsException if the position is outside the list.
   */
  public void moveDiagram(final Diagram diagram, final int index) {
    Objects.checkIndex(index, diagrams.size());
    if (!diagrams.remove(diagram)) {
      throw new IllegalArgumentException("The diagram is not in the project.");
    }
    diagrams.add(index, diagram);
    changed();
  }

  /**
   * Returns the diagram selected when the project was last closed, to open the project on it again (decided by the
   * maintainer on 2026-12-11).
   *
   * @return the diagram, or nothing.
   */
  public Optional<Diagram> getSelectedDiagram() {
    return Optional.ofNullable(selectedDiagram);
  }

  /**
   * Remembers the diagram selected. It is not a change of the project: the listeners are not told, the history does
   * not record it.
   *
   * @param diagram a diagram of the project, or {@code null} for none.
   *
   * @throws IllegalArgumentException if the diagram is not in the project.
   */
  public void setSelectedDiagram(final Diagram diagram) {
    if (diagram != null && !diagrams.contains(diagram)) {
      throw new IllegalArgumentException("The diagram is not in the project.");
    }
    selectedDiagram = diagram;
  }

  /**
   * Makes a class the association class of a binary association of the first model ({@link UmlModel#attach}): in
   * every diagram, the line of the association becomes the line of the association class, under its identifier, and
   * the notes attached to the association are attached to it, before the association leaves the model.
   *
   * @param entity the class.
   * @param association the binary association.
   *
   * @return the association class.
   *
   * @throws ch.heig.sipa.slyum.model.uml.ModelException as {@link UmlModel#attach}; the project is then unchanged.
   */
  public AssociationClass attach(final UmlClass entity, final Binary association) {
    final UmlModel model = getModel();
    model.check(entity, association);
    final int line = association.getId();
    final int id = entity.getId();
    for (final Diagram diagram : diagrams) {
      diagram.edge(line).ifPresent(edge -> diagram.putEdge(id, edge));
      for (int index = 0; index < diagram.getNotes().size(); index++) {
        final Note note = diagram.getNotes().get(index);
        if (note.isAttachedTo(line)) {
          diagram.setNote(index, relinked(note, line, id));
        }
      }
    }
    notes.replaceAll((key, note) -> relinked(note, line, id));
    return model.attach(entity, association);
  }

  /**
   * Moves the lines of a note from an element to another one, keeping their routes.
   *
   * @param note the note.
   * @param from the identifier of the element left.
   * @param to the identifier of the element linked instead.
   *
   * @return the note.
   */
  private static Note relinked(final Note note, final int from, final int to) {
    return note.withLinks(note.links().stream().map(link -> link.elementId() == from ? new Note.Link(to, link.route())
                                                                                      : link).toList());
  }

  // *******************************************************************************************************************
  // Notes
  // *******************************************************************************************************************

  /**
   * Returns the notes of the project (decided by the maintainer on 2026-12-11): each note shown by a diagram, and
   * each note that no diagram shows any longer, hidden from them, until it is removed from the project.
   *
   * @return the last copy of each note, by increasing identifier, unmodifiable.
   */
  public List<Note> getNotes() {
    return List.copyOf(notes.values());
  }

  /**
   * Returns a note of the project.
   *
   * @param id the identifier of the note.
   *
   * @return its last copy, or nothing if the project has no such note.
   */
  public Optional<Note> note(final int id) {
    return Optional.ofNullable(notes.get(id));
  }

  /**
   * Adds a note to the project without showing it in a diagram, as a file gives a note that no diagram shows.
   *
   * @param note the note, whose bounds and colour are those it takes when a diagram shows it again.
   *
   * @throws NullPointerException if the note is {@code null}.
   */
  public void addNote(final Note note) {
    notes.put(note.id(), note);
    changed();
  }

  /**
   * Keeps the copies of the notes of a diagram as the notes of the project.
   *
   * @param diagram the diagram, added or changed.
   */
  private void remember(final Diagram diagram) {
    diagram.getNotes().forEach(note -> notes.put(note.id(), note));
  }

  /**
   * Changes the text of a note in every diagram that shows it.
   *
   * @param id the identifier of the note.
   * @param text the new text.
   *
   * @throws NullPointerException if the text is {@code null}.
   */
  public void setNoteText(final int id, final String text) {
    Objects.requireNonNull(text, "text");
    notes.computeIfPresent(id, (key, note) -> note.withText(text));
    eachCopy(id, (diagram, index) -> diagram.setNote(index, diagram.getNotes().get(index).withText(text)));
  }

  /**
   * Attaches a note to an element in every diagram that shows the note: each copy gets a straight line to the
   * element, drawn by the diagrams that show the element too; a copy already attached keeps its line.
   *
   * @param id the identifier of the note.
   * @param elementId the identifier of the element.
   * @param color the colour of the new lines.
   */
  public void attachNote(final int id, final int elementId, final Rgb color) {
    notes.computeIfPresent(id, (key, note) -> attached(note, elementId, color));
    eachCopy(id, (diagram, index) -> {
      final Note note = diagram.getNotes().get(index);
      if (!note.isAttachedTo(elementId)) {
        diagram.setNote(index, attached(note, elementId, color));
      }
    });
  }

  /**
   * Detaches a note from an element in every diagram that shows the note.
   *
   * @param id the identifier of the note.
   * @param elementId the identifier of the element.
   */
  public void detachNote(final int id, final int elementId) {
    notes.computeIfPresent(id, (key, note) -> note.withLinks(note.links().stream()
        .filter(link -> link.elementId() != elementId).toList()));
    eachCopy(id, (diagram, index) -> {
      final Note note = diagram.getNotes().get(index);
      diagram.setNote(index, note.withLinks(note.links().stream().filter(link -> link.elementId() != elementId)
                                                .toList()));
    });
  }

  /**
   * Removes a note from the project and from every diagram that shows it; hiding it from a diagram
   * ({@link Diagram#removeNote}) keeps it in the project.
   *
   * @param id the identifier of the note.
   */
  public void removeNote(final int id) {
    eachCopy(id, Diagram::removeNote);
    if (notes.remove(id) != null) {
      changed();
    }
  }

  /**
   * Returns a note attached to an element, with a straight line, unless it is attached already.
   *
   * @param note the note.
   * @param elementId the identifier of the element.
   * @param color the colour of the new line.
   *
   * @return the note attached.
   */
  private static Note attached(final Note note, final int elementId, final Rgb color) {
    if (note.isAttachedTo(elementId)) {
      return note;
    }
    final List<Note.Link> links = new ArrayList<>(note.links());
    links.add(new Note.Link(elementId, EdgeLayout.of(color)));
    return note.withLinks(links);
  }

  /**
   * Runs an action on the copy of a note in each diagram that shows it.
   *
   * @param id the identifier of the note.
   * @param action receives a diagram and the position of the note in it.
   */
  private void eachCopy(final int id, final ObjIntConsumer<Diagram> action) {
    diagrams.forEach(diagram -> diagram.indexOfNote(id).ifPresent(index -> action.accept(diagram, index)));
  }

  /**
   * Reports a change to the listeners.
   */
  private void changed() {
    listeners.forEach(listener -> listener.accept(this));
  }

  /**
   * Forgets an element removed from a model: every diagram stops showing it and the lines of the notes attached to
   * it are removed, in the diagrams and in the notes of the project; the change is reported.
   *
   * @param id the identifier of the element removed.
   */
  private void forget(final int id) {
    diagrams.forEach(diagram -> {
      diagram.hide(id);
      diagram.detach(id);
    });
    notes.replaceAll((key, note) -> note.withLinks(note.links().stream().filter(link -> link.elementId() != id)
                                                       .toList()));
    changed();
  }

}
