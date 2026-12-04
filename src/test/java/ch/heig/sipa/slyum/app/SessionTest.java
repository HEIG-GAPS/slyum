package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.uml14.ClassEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link Session}: the history of a project as snapshots of the project format, its file and its modified
 * state; no JavaFX needed.
 */
final class SessionTest {

  /** The name of the action of the tests. */
  private static final String ADD = "Add class";

  /**
   * Returns a project with one diagram.
   *
   * @return the project.
   */
  private static Project project() {
    final Project project = new Project("Library");
    project.addDiagram(new Diagram("Main"));
    return project;
  }

  /**
   * A change is recorded once, undone and redone by a new project; recording without change keeps the history.
   */
  @Test
  @DisplayName("History: a change is undone and redone; recording nothing changed keeps the history")
  void testHistory() {
    final Project project = project();
    final Session session = new Session(project, null, null);
    final List<Project> replaced = new ArrayList<>();
    final AtomicInteger states = new AtomicInteger();
    session.onReplaced(replaced::add);
    session.onState(states::incrementAndGet);
    session.recordAction(ADD);
    final boolean unchanged = session.history().canUndo();
    project.getModel().add(new ClassEntity(project.getModel().nextId(), "Book"));
    session.recordAction(ADD);
    session.undo();
    final int undone = session.project().getModel().getEntities().size();
    session.redo();
    session.redo();
    assertAll(
        () -> assertFalse(unchanged),
        () -> assertEquals(0, undone),
        () -> assertEquals(1, session.project().getModel().getEntities().size()),
        () -> assertNotSame(project, session.project()),
        () -> assertEquals(2, replaced.size()),
        () -> assertEquals(2 + 2, states.get()),
        () -> assertTrue(session.isModified()),
        () -> assertNull(session.file()),
        () -> assertThrows(NullPointerException.class, () -> new Session(null, null, null)));
  }

  /**
   * A project saved is no longer modified and has its file; a project converted from Slyum 5.x is modified until it
   * is saved in the project format.
   */
  @Test
  @DisplayName("AGENTS.md §1: a converted project is modified until it is saved in the project format")
  void testSaved() {
    final Path legacy = Path.of("Old.sly");
    final Session converted = new Session(project(), null, legacy);
    final boolean modified = converted.isModified();
    converted.saved(Path.of("Old.slyum"));
    assertAll(
        () -> assertTrue(modified),
        () -> assertFalse(converted.isModified()),
        () -> assertEquals(Path.of("Old.slyum"), converted.file()),
        () -> assertEquals(legacy, converted.legacy()),
        () -> assertFalse(new Session(project(), Path.of("New.slyum"), null).isModified()));
  }

}
