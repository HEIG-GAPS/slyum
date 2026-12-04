package ch.heig.sipa.slyum.render.export;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.render.FontSpec;
import ch.heig.sipa.slyum.render.LineStyle;
import ch.heig.sipa.slyum.render.Painter;
import ch.heig.sipa.slyum.render.TextMeasurer;
import ch.heig.sipa.slyum.render.uml14.ClassDiagramFigures;
import ch.heig.sipa.slyum.render.uml14.DiagramStyle;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * The page of an export: the drawing surrounded by a margin and, when the export has one, a title block at the bottom
 * right, as on a technical drawing, with a frame around the page.
 *
 * <p><b>Algorithm</b>: the page is the bounds of the figures grown by the margin. The title block is a table of two
 * columns, the labels of its fields in bold on the left, their values on the right; a value is broken into lines at its
 * line breaks and between its words to fit at most {@value #VALUE_MAX_WIDTH} units, a word longer than a line being
 * cut. The block is added below the bottom margin, so that it never covers the diagram, against the bottom right
 * corner of the frame; the page is at least as wide as the block, and at least one unit wide and high.</p>
 *
 * <p>The coordinates are those of the diagram; {@link #paint(Painter, ClassDiagramFigures, DiagramStyle)} moves the
 * top left corner of the page to the origin.</p>
 *
 * <p>Immutable, safe for concurrent use.</p>
 */
final class ExportLayout {

  /** The width of the lines of the frame and of the title block. */
  private static final double BORDER_WIDTH = 1;
  /** The inner margin of a cell of the title block. */
  public static final double PADDING = 4;
  /** The smallest width of the column of the values of the title block. */
  public static final double VALUE_MIN_WIDTH = 120;
  /** The largest width of the column of the values of the title block. */
  public static final double VALUE_MAX_WIDTH = 220;
  /** The colour of the labels of the title block. */
  private static final Rgb LABEL_TEXT = Rgb.of(0x32, 0x32, 0x32);
  /** The number of inner margins of a cell along one direction: one on each side. */
  private static final double SIDES = 2;
  /** The factor of the half of a width. */
  private static final double HALF = 0.5;
  /** A line break: the separator of the paragraphs of a value. */
  private static final Pattern LINE_BREAK = Pattern.compile("\\R");
  /** A run of white space, as {@link String#strip()} understands it: the separator of the words of a paragraph. */
  private static final Pattern SPACES = Pattern.compile("\\p{javaWhitespace}+");

  /** The page, in the coordinates of the diagram. */
  private final Rectangle page;
  /** The title block, empty when the export has none. */
  private final Rectangle block;
  /** The rows of the title block, in order, empty when the export has none. */
  private final List<Row> rows;
  /** The width of the column of the labels. */
  private final double labelWidth;
  /** The font of the labels. */
  private final FontSpec labelFont;
  /** The font of the values. */
  private final FontSpec valueFont;
  /** The height of a line of text. */
  private final double lineHeight;
  /** The distance from the top of a line of text to its baseline. */
  private final double ascent;
  /** {@code true} to fill the page with the background of the diagram. */
  private final boolean background;

  /**
   * A row of the title block.
   *
   * @param label the label of the field.
   * @param lines the lines of its value, at least one.
   */
  record Row(String label, List<String> lines) {
  }

  /**
   * Lays a page out.
   *
   * @param figures the figures of the diagram.
   * @param style the style of the diagram.
   * @param measurer the measure of the texts.
   * @param options the options of the export.
   */
  ExportLayout(final ClassDiagramFigures figures, final DiagramStyle style, final TextMeasurer measurer,
               final DiagramExport.Options options) {
    final Rectangle diagram = figures.bounds();
    final double margin = options.margin();
    valueFont = style.font();
    labelFont = style.font().withBold(true);
    lineHeight = measurer.lineHeight(valueFont);
    ascent = measurer.ascent(valueFont);
    background = options.background();
    final List<DiagramExport.Field> fields = options.titleBlock().fields();
    labelWidth = fields.stream().mapToDouble(field -> measurer.width(field.label(), labelFont)).max().orElse(0);
    final double widest = fields.stream().flatMap(field -> field.value().lines())
                                .mapToDouble(line -> measurer.width(line.strip(), valueFont)).max().orElse(0);
    final double valueWidth = Math.clamp(widest, VALUE_MIN_WIDTH, VALUE_MAX_WIDTH);
    rows = fields.stream().map(field -> new Row(field.label(), wrap(field.value(), valueFont, measurer, valueWidth)))
                 .toList();
    final double blockWidth = rows.isEmpty() ? 0 : (labelWidth + valueWidth + SIDES * SIDES * PADDING);
    final double blockHeight = rows.stream().mapToDouble(this::height).sum();
    final double width = Math.max(Math.max(diagram.width() + SIDES * margin, blockWidth), 1);
    final double height = Math.max(diagram.height() + SIDES * margin + blockHeight, 1);
    page = new Rectangle(diagram.x() - margin, diagram.y() - margin, width, height);
    block = new Rectangle(page.maxX() - blockWidth, page.maxY() - blockHeight, blockWidth, blockHeight);
  }

  /**
   * Returns the height of a row of the title block.
   *
   * @param row the row.
   *
   * @return the height of its lines, with the inner margins.
   */
  private double height(final Row row) {
    return row.lines().size() * lineHeight + SIDES * PADDING;
  }

  /**
   * Returns the page.
   *
   * @return the page, in the coordinates of the diagram.
   */
  Rectangle page() {
    return page;
  }

  /**
   * Returns the title block.
   *
   * @return the block, in the coordinates of the diagram, empty when the export has none.
   */
  Rectangle block() {
    return block;
  }

  /**
   * Returns the rows of the title block.
   *
   * @return the rows, in order, empty when the export has none.
   */
  List<Row> rows() {
    return List.copyOf(rows);
  }

  /**
   * Draws the page: its background, the figures, then the frame and the title block, the top left corner of the page
   * at the origin of the surface.
   *
   * @param painter the surface.
   * @param figures the figures of the diagram, the ones laid out.
   * @param style the style of the diagram.
   */
  void paint(final Painter painter, final ClassDiagramFigures figures, final DiagramStyle style) {
    painter.save();
    painter.translate(-page.x(), -page.y());
    if (background) {
      painter.setFill(style.background());
      painter.fillRectangle(page);
    }
    figures.paint(painter);
    if (!rows.isEmpty()) {
      paintBlock(painter, style);
    }
    painter.restore();
  }

  /**
   * Draws the frame of the page and the title block: its outline, the line between the labels and the values, the
   * lines between the rows, and the texts.
   *
   * @param painter the surface.
   * @param style the style of the diagram.
   */
  private void paintBlock(final Painter painter, final DiagramStyle style) {
    painter.setStroke(style.border(), BORDER_WIDTH, LineStyle.SOLID);
    painter.strokeRectangle(page.grow(-BORDER_WIDTH * HALF));
    painter.strokeRectangle(block);
    final double split = block.x() + labelWidth + SIDES * PADDING;
    painter.strokeLine(new Point(split, block.y()), new Point(split, block.maxY()));
    double top = block.y();
    for (final Row row : rows) {
      if (top > block.y()) {
        painter.strokeLine(new Point(block.x(), top), new Point(block.maxX(), top));
      }
      painter.setFill(LABEL_TEXT);
      painter.fillText(row.label(), new Point(block.x() + PADDING, top + PADDING + ascent), labelFont);
      painter.setFill(style.text());
      double baseline = top + PADDING + ascent;
      for (final String line : row.lines()) {
        painter.fillText(line, new Point(split + PADDING, baseline), valueFont);
        baseline += lineHeight;
      }
      top += height(row);
    }
  }

  /**
   * Breaks a text into lines that fit a width: at its line breaks, then between its words, a word wider than a line
   * being cut between its characters.
   *
   * @param text the text.
   * @param font the font.
   * @param measurer the measure of the texts.
   * @param width the width of a line.
   *
   * @return the lines, an empty line for each empty paragraph.
   */
  static List<String> wrap(final String text, final FontSpec font, final TextMeasurer measurer, final double width) {
    final List<String> lines = new ArrayList<>();
    for (final String paragraph : LINE_BREAK.split(text, -1)) {
      String line = "";
      for (final String word : SPACES.split(paragraph.strip())) {
        final String candidate = line.isEmpty() ? word : (line + ' ' + word);
        if (measurer.width(candidate, font) <= width) {
          line = candidate;
          continue;
        }
        if (!line.isEmpty()) {
          lines.add(line);
        }
        line = cut(word, font, measurer, width, lines);
      }
      lines.add(line);
    }
    return lines;
  }

  /**
   * Cuts a word wider than a line: each line takes the longest beginning that fits, one character at least.
   *
   * @param word the word.
   * @param font the font.
   * @param measurer the measure of the texts.
   * @param width the width of a line.
   * @param lines the lines, to which the full lines are added.
   *
   * @return the end of the word, which fits a line or is a single character.
   */
  private static String cut(final String word, final FontSpec font, final TextMeasurer measurer, final double width,
                            final List<String> lines) {
    String rest = word;
    while (rest.length() > 1 && measurer.width(rest, font) > width) {
      int end = rest.length() - 1;
      while (end > 1 && measurer.width(rest.substring(0, end), font) > width) {
        end--;
      }
      lines.add(rest.substring(0, end));
      rest = rest.substring(end);
    }
    return rest;
  }

}
