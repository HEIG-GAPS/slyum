package ch.heig.sipa.slyum.render.uml;

import ch.heig.sipa.slyum.geometry.Dimension;
import ch.heig.sipa.slyum.geometry.Doubles;
import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.model.project.Note;
import ch.heig.sipa.slyum.render.FontSpec;
import ch.heig.sipa.slyum.render.LineStyle;
import ch.heig.sipa.slyum.render.Painter;
import ch.heig.sipa.slyum.render.TextMeasurer;

import java.util.List;

/**
 * The figure of a note: a rectangle with its top right corner folded, holding its text on several lines
 * (§2.2 of AGENTS.md).
 *
 * <p><b>Algorithm</b> ({@link #layout}), as Slyum 5.x: the text keeps the lines broken by the user, and each of them is
 * wrapped at the width of the note, word by word; a word wider than the note is cut where it reaches the border. The
 * text is written with a simple subset of Markdown ({@link NoteText}): bold, italics, code and bullet lists, each
 * piece measured and drawn in its own font, on the screen as in the exports. The note grows in height so that every
 * line is shown: its height is the larger of the height chosen by the user and the height of its text. Resizing the
 * note in width wraps its text again. The width and the height are rounded up to a multiple of the step of the grid of
 * the diagram.</p>
 *
 * <p>Immutable, safe for concurrent use.</p>
 *
 * @param note the note.
 * @param bounds the bounds of the figure: those of the note, taller if its text needs it.
 * @param lines the lines of the text, wrapped at the width of the note.
 */
public record NoteFigure(Note note, Rectangle bounds, List<NoteText.Line> lines) {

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
   * Lays out a note: wraps its text at its width and grows its height to show every line, both rounded up to the grid.
   *
   * @param note the note.
   * @param style the style of the diagram, giving the font.
   * @param measurer the measure of the texts.
   * @param grid the step of the grid of the diagram, to which the width and the height are rounded up; zero for none.
   *
   * @return the figure.
   */
  public static NoteFigure layout(final Note note, final DiagramStyle style, final TextMeasurer measurer,
                                  final double grid) {
    final Rectangle bounds = note.bounds().resize(new Dimension(Doubles.ceil(note.bounds().width(), grid),
                                                                note.bounds().height()));
    final List<NoteText.Line> lines = NoteText.wrap(note.text(), style.font(), textWidth(bounds), measurer);
    final double textHeight = lines.size() * measurer.lineHeight(style.font());
    final double height = Doubles.ceil(Math.max(bounds.height(), (SIDES * MARGIN) + textHeight), grid);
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
   * Draws the note and its lines, each piece of text in its font, the items of a list after their bullet.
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
    for (final NoteText.Line line : lines) {
      final double baseline = top + measurer.ascent(style.font());
      if (line.bullet()) {
        painter.fillText(NoteText.BULLET, new Point(bounds.x() + MARGIN, baseline), style.font());
      }
      double left = bounds.x() + MARGIN + line.indent();
      for (final NoteText.Run run : line.runs()) {
        final FontSpec font = run.font(style.font());
        painter.fillText(run.text(), new Point(left, baseline), font);
        left += measurer.width(run.text(), font);
      }
      top += lineHeight;
    }
  }

}
