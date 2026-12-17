package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.app.diagram.DiagramView;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.EdgeLayout;
import ch.heig.sipa.slyum.model.project.MultiLayout;
import ch.heig.sipa.slyum.model.project.NodeLayout;
import ch.heig.sipa.slyum.model.project.Note;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.uml.ClassifierDisplay;
import ch.heig.sipa.slyum.persistence.Settings;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.framework.junit5.ApplicationExtension;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests of {@link UsedColors#of}: the colours of a project offered again, the most used first (issue 127 of GitLab).
 */
@ExtendWith(ApplicationExtension.class)
final class UsedColorsTest {

  /** A colour used twice, in two diagrams. */
  private static final Rgb TWICE = Rgb.parse("#112233");
  /** A colour used once, by a note. */
  private static final Rgb ONCE = Rgb.parse("#445566");
  /** A colour used once, by an n-ary association, met first. */
  private static final Rgb MULTI = Rgb.parse("#778899");
  /** A colour chosen last and used by no element. */
  private static final Rgb CHOSEN = Rgb.parse("#abcdef");
  /** The bounds of every element. */
  private static final Rectangle BOUNDS = new Rectangle(0, 0, 1, 1);

  /**
   * Returns a project whose elements have the colours of the tests and default ones.
   *
   * @return the project.
   */
  private static Project project() {
    final Project project = new Project("Shop");
    final Diagram main = project.addDiagram(new Diagram("Main"));
    final Diagram other = project.addDiagram(new Diagram("Other"));
    int id = 0;
    main.putNode(++id, new NodeLayout(BOUNDS, DiagramView.NEW_COLOR, ClassifierDisplay.DEFAULT));
    main.putNode(++id, new NodeLayout(BOUNDS, TWICE, ClassifierDisplay.DEFAULT));
    main.putEdge(++id, EdgeLayout.of(DiagramView.NEW_LINK_COLOR));
    main.putMulti(++id, new MultiLayout(BOUNDS, MULTI, Map.of()));
    main.addNote(new Note(++id, "a", BOUNDS, ONCE, List.of()));
    main.addNote(new Note(++id, "b", BOUNDS, DiagramView.NEW_NOTE_COLOR, List.of()));
    other.putEdge(id + 1, EdgeLayout.of(TWICE));
    return project;
  }

  /**
   * The colours used the most come first, whatever the diagram and the kind of element, then the colours chosen last,
   * each once; the default colours are not offered, and the number of colours is the one of the settings.
   */
  @Test
  @DisplayName("Colours: the most used of the project first, then the last chosen, without the default ones")
  void testOf() {
    final Settings settings = Settings.DEFAULT.withColor(CHOSEN).withColor(TWICE);
    final int limit = settings.drawing().recentColors();
    assertAll(
        () -> assertEquals(Stream.of(TWICE, MULTI, ONCE, CHOSEN).limit(limit).toList(),
                           UsedColors.of(project(), settings)),
        () -> assertEquals(List.of(TWICE, CHOSEN), UsedColors.of(new Project("Empty"), settings)),
        () -> assertEquals(List.of(), UsedColors.of(new Project("Empty"), Settings.DEFAULT)));
  }

}
