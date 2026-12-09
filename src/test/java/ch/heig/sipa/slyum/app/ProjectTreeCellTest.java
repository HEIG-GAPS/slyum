package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.app.diagram.DiagramView;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.uml.AggregationKind;
import ch.heig.sipa.slyum.model.uml.Binary;
import ch.heig.sipa.slyum.model.uml.ClassEntity;
import ch.heig.sipa.slyum.model.uml.ClassModel;
import ch.heig.sipa.slyum.model.uml.UmlElement;
import javafx.scene.Scene;
import javafx.scene.control.MenuItem;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import org.testfx.util.WaitForAsyncUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Tests of {@link ProjectTreeCell}: the texts of the values of the tree, the context menus that act on the value shown
 * when they are fired, and the drag of an element of the model into a diagram.
 */
@ExtendWith(ApplicationExtension.class)
final class ProjectTreeCellTest {

  /** The size of the window. */
  private static final double SIZE = 200;
  /** A step of a drag of the mouse, in pixels. */
  private static final double DRAG = 20;

  /** The diagrams to rename. */
  private final List<Diagram> renamed = new ArrayList<>();
  /** The elements added to the current diagram. */
  private final List<UmlElement> added = new ArrayList<>();
  /** The drags not consumed by the cell, received by its parent. */
  private final AtomicInteger bubbled = new AtomicInteger();
  /** The cell, shown in the window. */
  private ProjectTreeCell cell;

  /**
   * Shows a cell alone in a window.
   *
   * @param stage the stage provided by TestFX.
   */
  @Start
  void start(final Stage stage) {
    final Messages messages = new Messages(Languages.ENGLISH);
    final ProjectTree tree = new ProjectTree(messages, diagram -> { }, renamed::add, element -> { }, added::add);
    cell = new ProjectTreeCell(tree, messages, renamed::add, added::add);
    cell.updateTreeView(tree);
    final StackPane parent = new StackPane(cell);
    parent.addEventHandler(MouseEvent.DRAG_DETECTED, event -> bubbled.incrementAndGet());
    stage.setScene(new Scene(parent, SIZE, SIZE));
    stage.show();
  }

  /**
   * Returns a class of a new model.
   *
   * @return the class.
   */
  private static ClassEntity entity() {
    final ClassModel model = new ClassModel();
    return new ClassEntity(model.nextId(), "A");
  }

  /**
   * A context menu fired once its cell shows another value does nothing: a diagram is renamed and an element added
   * only while the cell shows them.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Tree: a context menu acts only on the value its cell still shows")
  void testMenusFollowItem(final FxRobot robot) {
    final Diagram diagram = new Diagram("Main");
    final ClassEntity entity = entity();
    final AtomicReference<MenuItem> rename = new AtomicReference<>();
    final AtomicReference<MenuItem> add = new AtomicReference<>();
    robot.interact(() -> {
      cell.updateItem(diagram, false);
      rename.set(cell.getContextMenu().getItems().getFirst());
      cell.updateItem(entity, false);
      add.set(cell.getContextMenu().getItems().getFirst());
      rename.get().fire();
      add.get().fire();
      cell.updateItem(diagram, false);
      add.get().fire();
      rename.get().fire();
    });
    assertAll(() -> assertEquals(List.of(diagram), renamed),
              () -> assertEquals(List.of(entity), added));
  }

  /**
   * A cell without value shows no text; an unnamed relation is named by its kind.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Tree: a cell without value shows no text; an unnamed relation is named by its kind")
  void testTexts(final FxRobot robot) {
    final ClassModel model = new ClassModel();
    final ClassEntity a = new ClassEntity(model.nextId(), "A");
    final Binary relation = new Binary(model.nextId(), AggregationKind.NONE, a, a);
    final AtomicReference<String> unnamed = new AtomicReference<>();
    robot.interact(() -> {
      cell.updateItem(relation, false);
      unnamed.set(cell.getText());
      cell.updateItem(null, false);
    });
    assertAll(() -> assertEquals("Unnamed relation", unnamed.get()),
              () -> assertNull(cell.getText()),
              () -> assertNull(cell.getContextMenu()));
  }

  /**
   * An element of the model is dragged from its cell, its identifier as the content of the drag
   * ({@link DiagramView#ELEMENT}); a diagram is not dragged.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Tree: a classifier is dragged with its identifier in decimal as the content of the drag; not a diagram")
  void testDrag(final FxRobot robot) {
    final ClassEntity entity = entity();
    final AtomicReference<Object> dragged = new AtomicReference<>();
    robot.interact(() -> {
      cell.updateItem(new Diagram("Main"), false);
      drag();
      cell.updateItem(entity, false);
      cell.getParent().setOnDragOver(event -> {
        dragged.set(event.getDragboard().getContent(DiagramView.ELEMENT));
        event.acceptTransferModes(TransferMode.COPY);
      });
    });
    robot.drag(cell, MouseButton.PRIMARY).moveBy(DRAG, DRAG).moveBy(DRAG, DRAG).drop();
    WaitForAsyncUtils.waitForFxEvents();
    assertAll(() -> assertEquals(1, bubbled.get()),
              () -> assertEquals(String.valueOf(entity.getId()), dragged.get()));
  }

  /**
   * Starts a drag on the cell; the event reaches its parent unless the cell consumes it.
   */
  private void drag() {
    cell.fireEvent(new MouseEvent(MouseEvent.DRAG_DETECTED, 1, 1, 1, 1, MouseButton.PRIMARY, 1, false, false, false,
                                  false, true, false, false, false, false, false, null));
  }

}
