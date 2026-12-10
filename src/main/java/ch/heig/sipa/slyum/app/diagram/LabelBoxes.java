package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.render.LineStyle;
import ch.heig.sipa.slyum.render.Painter;
import ch.heig.sipa.slyum.render.uml.ClassDiagramFigures;
import ch.heig.sipa.slyum.render.uml.LinkFigure;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * The boxes of the labels of a selected link, as the text boxes of Slyum 5.x (issue 126 of GitLab): while a link is
 * selected, each of its labels (name, roles, cardinalities) is drawn on a grey translucent box, under the figures so
 * that its text stays readable, joined by a dashed line from its border to the point of the link it belongs to, and
 * each label without text that the user can fill (a name, a role) is shown as an empty box
 * ({@link LinkFigure#slots()}), which a double-click edits in place and a drag moves.
 *
 * <p>Stateless, safe for concurrent use; the drawing is confined to the thread of its painter.</p>
 */
final class LabelBoxes {

  /** The colour of the border of a box and of its line, the grey of Slyum 5.x. */
  private static final Rgb BORDER = Rgb.of(150, 150, 150);
  /** The colour of the inside of a box, the translucent grey of Slyum 5.x. */
  private static final Rgb FILL = BORDER.withAlpha(150);

  /**
   * Not instantiable.
   */
  private LabelBoxes() {
  }

  /**
   * Draws the boxes of the labels and slots of a selected link, with their lines, before the figures.
   *
   * @param painter the surface, at the scale of the zoom.
   * @param link the figure of the link.
   * @param width the width of the lines, in the units of the diagram (one pixel of the screen).
   */
  static void paint(final Painter painter, final LinkFigure link, final double width) {
    for (final LinkFigure.Label label : labelsOf(link)) {
      final Point anchor = link.anchorOf(label);
      painter.setStroke(BORDER, width, LineStyle.DASHED);
      painter.strokeLine(label.bounds().borderTowards(anchor), anchor);
      painter.setFill(FILL);
      painter.fillRectangle(label.bounds());
      painter.setStroke(BORDER, width, LineStyle.SOLID);
      painter.strokeRectangle(label.bounds());
    }
  }

  /**
   * Returns the labels and the slots of a link.
   *
   * @param link the figure of the link.
   *
   * @return its labels, then its slots.
   */
  private static List<LinkFigure.Label> labelsOf(final LinkFigure link) {
    return java.util.stream.Stream.concat(link.labels().stream(), link.slots().stream()).toList();
  }

  /**
   * Finds the slot of a selected link at a point: an empty label shown only while its link is selected.
   *
   * @param selection the selection of the view.
   * @param lineOf gives the figure of a selected link, or nothing.
   * @param point a point of the diagram.
   *
   * @return the hit of the slot, as a label of its link, or nothing.
   */
  static Optional<ClassDiagramFigures.Hit> slotAt(final List<Selected> selection,
                                                  final Function<Selected, Optional<LinkFigure>> lineOf,
                                                  final Point point) {
    for (final Selected selected : selection) {
      if (!selected.is(Selected.Kind.ELEMENT)) {
        continue;
      }
      final Optional<LinkFigure.Label> slot = lineOf.apply(selected).stream()
          .flatMap(link -> link.slots().stream()).filter(label -> label.bounds().contains(point)).findFirst();
      if (slot.isPresent()) {
        return Optional.of(new ClassDiagramFigures.LinkHit(selected.id(), slot));
      }
    }
    return Optional.empty();
  }

}
