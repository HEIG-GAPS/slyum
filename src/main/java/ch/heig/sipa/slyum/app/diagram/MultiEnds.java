package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.MultiLayout;
import ch.heig.sipa.slyum.model.uml14.ClassEntity;
import ch.heig.sipa.slyum.model.uml14.ClassModel;
import ch.heig.sipa.slyum.model.uml14.Entity;
import ch.heig.sipa.slyum.model.uml14.Multi;
import ch.heig.sipa.slyum.render.LineStyle;
import ch.heig.sipa.slyum.render.uml14.ClassDiagramFigures;
import ch.heig.sipa.slyum.render.uml14.EntityFigure;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * The classes chosen by the tool {@link Tool#MULTI} for a new n-ary association, as the {@code MultiFactory} of
 * Slyum 5.x: a click on a class chooses it, a second click leaves it out; once at least {@value Multi#MIN_ENDS}
 * classes are chosen, the association is created with its diamond at their centre.
 *
 * <p>Only the classes are joined, as Slyum 5.x: not the interfaces, the enumerations nor the association classes.</p>
 *
 * <p>Confined to the JavaFX Application Thread, as its view.</p>
 */
final class MultiEnds {

  // *******************************************************************************************************************
  // Constants
  // *******************************************************************************************************************

  /** The factor of the width of the frames giving the width of the dashed lines to the centre. */
  private static final double HALF = 0.5;

  // *******************************************************************************************************************
  // Attributes
  // *******************************************************************************************************************

  /** The identifiers of the classes chosen, in the order of the clicks. */
  private final List<Integer> ends = new ArrayList<>();

  // *******************************************************************************************************************
  // Construction & Initialization
  // *******************************************************************************************************************

  /**
   * Creates the choice, without any class chosen.
   */
  MultiEnds() {
    // No class chosen yet.
  }

  // *******************************************************************************************************************
  // Choice
  // *******************************************************************************************************************

  /**
   * Chooses the class clicked, or leaves it out when it is chosen already; any other figure is ignored.
   *
   * @param hit the figure clicked.
   * @param model the model of the diagram.
   */
  void toggle(final ClassDiagramFigures.Hit hit, final ClassModel model) {
    if (!(hit instanceof ClassDiagramFigures.EntityHit entity)) {
      return;
    }
    final boolean joinable = model.find(entity.id()).filter(element -> element.getClass() == ClassEntity.class)
                                  .isPresent();
    if (joinable && !ends.remove(Integer.valueOf(entity.id()))) {
      ends.add(entity.id());
    }
  }

  /**
   * Leaves out every class chosen.
   *
   * @return {@code true} if a class was chosen.
   */
  boolean clear() {
    final boolean chosen = !ends.isEmpty();
    ends.clear();
    return chosen;
  }

  /**
   * Returns the classes chosen.
   *
   * @return their identifiers, in the order of the clicks, unmodifiable.
   */
  List<Integer> ends() {
    return List.copyOf(ends);
  }

  // *******************************************************************************************************************
  // Creation
  // *******************************************************************************************************************

  /**
   * Creates the n-ary association of the classes chosen, its diamond placed at their centre by the figures, then
   * leaves them out.
   *
   * @param model the model, which receives the association.
   * @param diagram the diagram, which shows it.
   * @param color the colour of its lines.
   *
   * @return the association; nothing when fewer than {@value Multi#MIN_ENDS} classes are chosen, which stay chosen.
   */
  Optional<Multi> create(final ClassModel model, final Diagram diagram, final Rgb color) {
    if (ends.size() < Multi.MIN_ENDS) {
      return Optional.empty();
    }
    final List<Entity> entities = ends.stream().map(id -> model.find(id).orElseThrow()).map(Entity.class::cast)
                                      .toList();
    final Multi multi = new Multi(model.nextId(), entities);
    model.add(multi);
    diagram.putMulti(multi.getId(), new MultiLayout(Rectangle.EMPTY, color, Map.of()));
    ends.clear();
    return Optional.of(multi);
  }

  // *******************************************************************************************************************
  // Drawing
  // *******************************************************************************************************************

  /**
   * Draws the classes chosen: a frame around each of them, and a dashed line from each of them to their centre, where
   * the diamond will be.
   *
   * @param painter the surface, in the coordinates of the diagram.
   * @param figures the figures of the diagram.
   * @param color the colour, the accent of the system.
   * @param width the width of the frames, in the coordinates of the diagram.
   */
  void paint(final FxPainter painter, final ClassDiagramFigures figures, final Rgb color, final double width) {
    final List<Rectangle> chosen = ends.stream().map(id -> figures.entities().get(id)).filter(Objects::nonNull)
                                       .map(EntityFigure::bounds).toList();
    if (chosen.isEmpty()) {
      return;
    }
    painter.setStroke(color, width, LineStyle.SOLID);
    chosen.forEach(bounds -> painter.strokeRectangle(bounds.grow(width)));
    if (chosen.size() > 1) {
      final Point centre = Rectangle.union(chosen).center();
      painter.setStroke(color, width * HALF, LineStyle.DASHED);
      chosen.forEach(bounds -> painter.strokeLine(bounds.center(), centre));
    }
  }

}
