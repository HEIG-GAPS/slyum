package ch.heig.sipa.slyum.render.uml14;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.model.project.Note;
import ch.heig.sipa.slyum.render.FontSpec;
import ch.heig.sipa.slyum.render.LineStyle;
import ch.heig.sipa.slyum.render.Painter;
import ch.heig.sipa.slyum.render.TextMeasurer;

import java.util.ArrayList;
import java.util.List;

/**
 * The figure of a note: a rectangle with its top right corner folded, holding its text on several lines
 * (§2.1 of AGENTS.md).
 *
 * <p><b>Algorithm</b> ({@link #layout}), as Slyum 5.x: the text keeps the lines broken by the user, and each of them is
 * wrapped at the width of the note, word by word; a word wider than the note is cut where it reaches the border. The
 * note grows in height so that every line is shown: its height is the larger of the height chosen by the user and the
 * height of its text. Resizing the note in width wraps its text again.</p>
 *
 * <p>Immutable, safe for concurrent use.</p>
 *
 * @param note the note.
 * @param bounds the bounds of the figure: those of the note, taller if its text needs it.
 * @param lines the lines of the text, wrapped at the width of the note.
 */
public record NoteFigure(Note note, Rectangle bounds, List<String> lines) {

  /** The size of the folded corner. */
  public static final double FOLD = 10;
  /** The inner margin of the text. */
  public static final double MARGIN = 5;
  /** The number of inner margins across the note: one on each side. */
  private static final int SIDES = 2;

  /**
   * Creates the figure of a note.
   *
   * @param note the note.
   * @param bounds the bounds of the figure.
   * @param lines the lines of the text, copied.
   */
  public NoteFigure {
    lines = List.copyOf(lines);
  }

  /**
   * Lays out a note: wraps its text at its width and grows its height to show every line.
   *
   * @param note the note.
   * @param style the style of the diagram, giving the font.
   * @param measurer the measure of the texts.
   *
   * @return the figure.
   */
  public static NoteFigure layout(final Note note, final DiagramStyle style, final TextMeasurer measurer) {
    final Rectangle bounds = note.bounds();
    final List<String> lines = wrap(note.text(), style.font(), textWidth(bounds), measurer);
    final double textHeight = lines.size() * measurer.lineHeight(style.font());
    final double height = Math.max(bounds.height(), (SIDES * MARGIN) + textHeight);
    return new NoteFigure(note, new Rectangle(bounds.x(), bounds.y(), bounds.width(), height), lines);
  }

  /**
   * Returns the width available to the text of a note: its width without the margins and the fold.
   *
   * @param bounds the bounds of the note.
   *
   * @return the width, never negative.
   */
  private static double textWidth(final Rectangle bounds) {
    return Math.max(0, bounds.width() - (SIDES * MARGIN) - FOLD);
  }

  /**
   * Wraps a text at a width: each line of the text is broken between its words where the next word would go past the
   * width, and a word wider than the width is cut.
   *
   * @param text the text, its lines separated by {@code \n}.
   * @param font the font.
   * @param width the width available.
   * @param measurer the measure of the texts.
   *
   * @return the lines, at least one.
   */
  static List<String> wrap(final String text, final FontSpec font, final double width, final TextMeasurer measurer) {
    final List<String> lines = new ArrayList<>();
    for (final String paragraph : text.split("\n", -1)) {
      String line = "";
      for (final String word : paragraph.split(" ", -1)) {
        final String candidate = line.isEmpty() ? word : (line + " " + word);
        if (measurer.width(candidate, font) <= width) {
          line = candidate;
          continue;
        }
        if (!line.isEmpty()) {
          lines.add(line);
        }
        line = cut(word, font, width, measurer, lines);
      }
      lines.add(line);
    }
    return lines;
  }

  /**
   * Cuts a word wider than a width into lines, each of at least one character.
   *
   * @param word the word.
   * @param font the font.
   * @param width the width available.
   * @param measurer the measure of the texts.
   * @param lines the lines, to which the full pieces of the word are added.
   *
   * @return the last piece of the word, which starts the next line.
   */
  private static String cut(final String word, final FontSpec font, final double width, final TextMeasurer measurer,
                            final List<String> lines) {
    String rest = word;
    while (measurer.width(rest, font) > width && rest.offsetByCodePoints(0, 1) < rest.length()) {
      int end = rest.offsetByCodePoints(0, 1);
      while (end < rest.length() && measurer.width(rest.substring(0, rest.offsetByCodePoints(end, 1)), font) <= width) {
        end = rest.offsetByCodePoints(end, 1);
      }
      lines.add(rest.substring(0, end));
      rest = rest.substring(end);
    }
    return rest;
  }

  /**
   * Returns the outline of the note, folded corner included.
   *
   * @return the corners of the outline, clockwise from the top left.
   */
  public List<Point> outline() {
    final double fold = Math.min(FOLD, Math.min(bounds.width(), bounds.height()));
    return List.of(bounds.location(), new Point(bounds.maxX() - fold, bounds.y()),
                   new Point(bounds.maxX(), bounds.y() + fold), new Point(bounds.maxX(), bounds.maxY()),
                   new Point(bounds.x(), bounds.maxY()));
  }

  /**
   * Draws the note and its lines.
   *
   * @param painter the surface.
   * @param style the style of the diagram.
   */
  public void paint(final Painter painter, final DiagramStyle style) {
    final List<Point> outline = outline();
    painter.setFill(note.color());
    painter.fillPolygon(outline);
    painter.setStroke(style.border(), Ends.LINE_WIDTH, LineStyle.SOLID);
    painter.strokePolygon(outline);
    final Point foldStart = outline.get(1);
    final Point foldEnd = outline.get(2);
    painter.strokePolyline(List.of(foldStart, new Point(foldStart.x(), foldEnd.y()), foldEnd));
    final TextMeasurer measurer = painter.measurer();
    final double lineHeight = measurer.lineHeight(style.font());
    painter.setFill(style.textOn(note.color()));
    double top = bounds.y() + MARGIN;
    for (final String line : lines) {
      painter.fillText(line, new Point(bounds.x() + MARGIN, top + measurer.ascent(style.font())), style.font());
      top += lineHeight;
    }
  }

}
