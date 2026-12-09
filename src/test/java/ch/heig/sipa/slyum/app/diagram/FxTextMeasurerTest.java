package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.render.FontSpec;
import ch.heig.sipa.slyum.render.uml.DiagramStyle;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import java.io.ByteArrayInputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link FxTextMeasurer}: the faces of the font of the diagrams are loaded, so that the name of an abstract
 * class is drawn in bold italics; a missing face is reported.
 */
@ExtendWith(ApplicationExtension.class)
final class FxTextMeasurerTest {

  /** The size of the fonts of the tests. */
  private static final double SIZE = 12;

  /**
   * Starts the toolkit, needed by the fonts.
   *
   * @param stage the stage provided by TestFX.
   */
  @Start
  void start(final Stage stage) {
    stage.hide();
  }

  /**
   * Returns the JavaFX font of a font of the diagrams, after the bundled font is loaded.
   *
   * @param robot the TestFX robot.
   * @param bold {@code true} for a bold font.
   * @param italic {@code true} for an italic font.
   *
   * @return the JavaFX font.
   */
  private static Font font(final FxRobot robot, final boolean bold, final boolean italic) {
    final AtomicReference<Font> font = new AtomicReference<>();
    robot.interact(() -> {
      FxTextMeasurer.loadBundledFont();
      font.set(new FxTextMeasurer().font(new FontSpec(DiagramStyle.FONT_FAMILY, SIZE, bold, italic)));
    });
    return font.get();
  }

  /**
   * The four faces of the font are loaded; each font of a diagram gets its face, the italic one included.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("UML 1.4: the name of an abstract class is drawn in italics, with the faces of the bundled font")
  void testFaces(final FxRobot robot) {
    final AtomicBoolean loaded = new AtomicBoolean();
    robot.interact(() -> loaded.set(FxTextMeasurer.loadBundledFont()));
    assertAll(
        () -> assertTrue(loaded.get()),
        () -> assertEquals("Ubuntu", font(robot, false, false).getName()),
        () -> assertEquals("Ubuntu Bold", font(robot, true, false).getName()),
        () -> assertEquals("Ubuntu Italic", font(robot, false, true).getName()),
        () -> assertEquals("Ubuntu Bold Italic", font(robot, true, true).getName()));
  }

  /**
   * The fonts are created once per font of the diagrams.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("A font of the diagrams is created once")
  void testCache(final FxRobot robot) {
    final AtomicReference<Font> first = new AtomicReference<>();
    final AtomicReference<Font> second = new AtomicReference<>();
    robot.interact(() -> {
      final FxTextMeasurer measurer = new FxTextMeasurer();
      final FontSpec spec = new FontSpec(DiagramStyle.FONT_FAMILY, SIZE, true, true);
      first.set(measurer.font(spec));
      second.set(measurer.font(spec));
    });
    assertSame(first.get(), second.get());
  }

  /**
   * A face missing from the resources is not loaded.
   */
  @Test
  @DisplayName("A missing face of the font is reported")
  void testMissingFace() {
    assertFalse(FxTextMeasurer.loadFace("/ch/heig/sipa/slyum/render/fonts/Missing.ttf"));
  }

  /**
   * A content that is not a font is not loaded.
   */
  @Test
  @DisplayName("A face whose content is not a font is reported")
  void testNotAFont() {
    assertFalse(FxTextMeasurer.loadFace(new ByteArrayInputStream("not a font".getBytes(StandardCharsets.UTF_8))));
  }

  /**
   * A face whose stream fails is reported, even when the font itself was read.
   */
  @Test
  @DisplayName("A face that cannot be read is reported")
  void testUnreadableFace() {
    final InputStream face = Objects.requireNonNull(
        FxTextMeasurer.class.getResourceAsStream("/ch/heig/sipa/slyum/render/fonts/Ubuntu-R.ttf"));
    assertFalse(FxTextMeasurer.loadFace(new FilterInputStream(face) {
      @Override
      public void close() throws IOException {
        super.close();
        throw new IOException("closed");
      }
    }));
  }

}
