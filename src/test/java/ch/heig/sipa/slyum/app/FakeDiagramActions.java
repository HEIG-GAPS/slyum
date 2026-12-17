package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.model.project.Diagram;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Actions on the diagrams replaced for the tests of the tree: they record what the tree asks, and say whether a
 * diagram can be deleted as the test sets it.
 *
 * <p>Confined to the test and the JavaFX Application Thread; the records may be read from the test thread.</p>
 */
final class FakeDiagramActions implements DiagramActions {

  /** The diagrams to rename. */
  private final List<Diagram> renamed = new CopyOnWriteArrayList<>();
  /** The diagrams to duplicate. */
  private final List<Diagram> duplicated = new CopyOnWriteArrayList<>();
  /** The diagrams to delete. */
  private final List<Diagram> deleted = new CopyOnWriteArrayList<>();
  /** The number of diagrams to add. */
  private final AtomicInteger added = new AtomicInteger();
  /** {@code true} if a diagram can be deleted. */
  private volatile boolean deletable = true;

  /**
   * Records a diagram to add.
   */
  @Override
  public void newDiagram() {
    added.incrementAndGet();
  }

  /**
   * Records a diagram to rename.
   *
   * @param diagram the diagram.
   */
  @Override
  public void rename(final Diagram diagram) {
    renamed.add(diagram);
  }

  /**
   * Records a diagram to duplicate.
   *
   * @param diagram the diagram.
   */
  @Override
  public void duplicate(final Diagram diagram) {
    duplicated.add(diagram);
  }

  /**
   * Returns the diagrams to duplicate.
   *
   * @return the diagrams, in the order asked.
   */
  List<Diagram> duplicated() {
    return duplicated;
  }

  /**
   * Records a diagram to delete.
   *
   * @param diagram the diagram.
   */
  @Override
  public void delete(final Diagram diagram) {
    deleted.add(diagram);
  }

  /**
   * Tells whether a diagram can be deleted, as the test set it.
   *
   * @return {@code true} unless the test said otherwise.
   */
  @Override
  public boolean canDelete() {
    return deletable;
  }

  /**
   * Sets whether a diagram can be deleted.
   *
   * @param value {@code true} if a diagram can be deleted.
   */
  void setDeletable(final boolean value) {
    deletable = value;
  }

  /**
   * Returns the diagrams to rename.
   *
   * @return the diagrams, in the order asked.
   */
  List<Diagram> renamed() {
    return renamed;
  }

  /**
   * Returns the diagrams to delete.
   *
   * @return the diagrams, in the order asked.
   */
  List<Diagram> deleted() {
    return deleted;
  }

  /**
   * Returns the number of diagrams to add.
   *
   * @return the number asked.
   */
  int added() {
    return added.get();
  }

}
