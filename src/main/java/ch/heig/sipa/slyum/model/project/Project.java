package ch.heig.sipa.slyum.model.project;

import ch.heig.sipa.slyum.model.uml14.ClassDisplay;
import ch.heig.sipa.slyum.model.uml14.ClassModel;
import ch.heig.sipa.slyum.model.uml14.ModelListener;
import ch.heig.sipa.slyum.model.uml14.UmlElement;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * A project of Slyum: its name, its description, its model and its diagrams.
 *
 * <p>Today a project holds one class model of UML 1.4 ({@link ClassModel}) and the class diagrams showing it; the
 * other notations of the roadmap (AGENTS.md §1) will add their models. When an element is removed from the model,
 * every diagram stops showing it.</p>
 *
 * <p>Every change of the project, of its model or of a diagram is reported to the listeners of the project
 * ({@link #addListener}): the window marks the project as modified, the history records it.</p>
 *
 * <p>Not thread-safe: confined to the JavaFX Application Thread, or to the thread that reads or writes it.</p>
 */
public final class Project {


  /** The model of the class diagrams. */
  private final ClassModel model = new ClassModel();
  /** The diagrams, in order. */
  private final List<Diagram> diagrams = new ArrayList<>();
  /** The listeners, each one receiving the project after a change of the project, its model or its diagrams. */
  private final List<Consumer<Project>> listeners = new CopyOnWriteArrayList<>();
  /** Forwards the changes of a diagram. */
  private final Consumer<Diagram> diagramListener = diagram -> changed();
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
   * Creates an empty project, without diagram.
   *
   * @param name the name of the project.
   *
   * @throws NullPointerException if the name is {@code null}.
   */
  public Project(final String name) {
    this.name = Objects.requireNonNull(name, "name");
    model.addListener(new ModelListener() {

      /**
       * Reports an element added.
       *
       * @param element the element added.
       */
      @Override
      public void elementAdded(final UmlElement element) {
        changed();
      }

      /**
       * Hides an element removed from every diagram and reports it.
       *
       * @param element the element removed.
       */
      @Override
      public void elementRemoved(final UmlElement element) {
        diagrams.forEach(diagram -> diagram.hide(element.getId()));
        changed();
      }

      /**
       * Reports an element changed.
       *
       * @param element the element changed.
       */
      @Override
      public void elementChanged(final UmlElement element) {
        changed();
      }

    });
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
   * Returns the model of the class diagrams.
   *
   * @return the model.
   */
  public ClassModel getModel() {
    return model;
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
   * @param diagram the diagram, not in the project.
   *
   * @return the diagram itself.
   *
   * @throws IllegalArgumentException if the diagram is already in the project.
   */
  public Diagram addDiagram(final Diagram diagram) {
    if (diagrams.contains(diagram)) {
      throw new IllegalArgumentException("The diagram is already in the project.");
    }
    diagrams.add(diagram);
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
   * Reports a change to the listeners.
   */
  private void changed() {
    listeners.forEach(listener -> listener.accept(this));
  }

}
