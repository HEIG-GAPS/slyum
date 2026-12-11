package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.render.FontSpec;
import ch.heig.sipa.slyum.render.TextMeasurer;
import javafx.scene.text.Font;
import javafx.scene.text.FontPosture;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Measures the texts of the diagrams with JavaFX, for the screen and the exports (AGENTS.md §3).
 *
 * <p>The font of the diagrams (Ubuntu, {@code ch/heig/sipa/slyum/render/fonts/}) is loaded once, with its four
 * faces ({@link #loadBundledFont()}): regular, bold, italic and bold italic. JavaFX does not slant nor embolden a
 * font, so that a face that is not loaded is drawn regular: the name of an abstract class, in bold italics, needs
 * the bold italic face (AGENTS.md §2.2). A family that is not installed falls back to the font of the system. The
 * fonts are cached by {@link FontSpec}.</p>
 *
 * <p>Confined to the JavaFX Application Thread, as the {@link Text} node it measures with.</p>
 */
public final class FxTextMeasurer implements TextMeasurer {

  /** The resources of the faces of the font of the diagrams: regular, bold, italic and bold italic. */
  private static final List<String> FONT_RESOURCES = List.of("/ch/heig/sipa/slyum/render/fonts/Ubuntu-R.ttf",
                                                             "/ch/heig/sipa/slyum/render/fonts/Ubuntu-B.ttf",
                                                             "/ch/heig/sipa/slyum/render/fonts/Ubuntu-RI.ttf",
                                                             "/ch/heig/sipa/slyum/render/fonts/Ubuntu-BI.ttf");
  /** The size at which the bundled font is loaded (any size registers the family). */
  private static final double LOAD_SIZE = 12;

  /** The node measuring the texts. */
  private final Text probe = new Text();
  /** The fonts already created. */
  private final Map<FontSpec, Font> fonts = new HashMap<>();

  /**
   * Creates a measurer, with no font created yet.
   */
  public FxTextMeasurer() {
    // Nothing to initialize: the fonts are created on demand.
  }

  /**
   * Loads the faces of the font bundled with the application, so that its family can be used by name, in bold and in
   * italics too.
   *
   * @return {@code true} if every face is loaded.
   */
  public static boolean loadBundledFont() {
    return FONT_RESOURCES.stream().map(FxTextMeasurer::loadFace).reduce(true, Boolean::logicalAnd);
  }

  /**
   * Loads a face of a font from the resources of the module; every face is tried, even after a failure.
   *
   * @param resource the absolute name of the resource of the face.
   *
   * @return {@code true} if the face is loaded, {@code false} if it is missing or cannot be read.
   */
  static boolean loadFace(final String resource) {
    return loadFace(FxTextMeasurer.class.getResourceAsStream(resource));
  }

  /**
   * Loads a face of a font from a stream, then closes the stream.
   *
   * @param stream the content of the face, or {@code null} if the face is missing.
   *
   * @return {@code true} if the face is loaded, {@code false} if it is missing, is not a font or cannot be read.
   */
  static boolean loadFace(final InputStream stream) {
    try (InputStream in = stream) {
      return in != null && Font.loadFont(in, LOAD_SIZE) != null;
    } catch (IOException _) {
      return false;
    }
  }

  /**
   * Returns the JavaFX font of a font of a diagram.
   *
   * @param font the font of the diagram.
   *
   * @return the JavaFX font.
   */
  public Font font(final FontSpec font) {
    return fonts.computeIfAbsent(font, spec -> Font.font(spec.family(),
                                                         spec.bold() ? FontWeight.BOLD : FontWeight.NORMAL,
                                                         spec.italic() ? FontPosture.ITALIC : FontPosture.REGULAR,
                                                         spec.size()));
  }

  /**
   * Returns the width of a text.
   *
   * @param text the text.
   * @param font the font.
   *
   * @return the width of its layout.
   */
  @Override
  public double width(final String text, final FontSpec font) {
    probe.setFont(font(font));
    probe.setText(text);
    return probe.getLayoutBounds().getWidth();
  }

  /**
   * Returns the ascent of a font.
   *
   * @param font the font.
   *
   * @return the distance from the top of a line to its baseline.
   */
  @Override
  public double ascent(final FontSpec font) {
    probe.setFont(font(font));
    probe.setText("Hg");
    return probe.getBaselineOffset();
  }

  /**
   * Returns the height of a line of a font.
   *
   * @param font the font.
   *
   * @return the height of a line.
   */
  @Override
  public double lineHeight(final FontSpec font) {
    probe.setFont(font(font));
    probe.setText("Hg");
    return probe.getLayoutBounds().getHeight();
  }

}
