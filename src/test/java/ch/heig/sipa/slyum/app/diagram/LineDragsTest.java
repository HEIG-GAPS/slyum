package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.render.uml.ClassDiagramFigures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Tests of {@link LineDrags#startLabel}: a label is moved only when the press is on a label of a link. The press is
 * refused before the view is used, so that these cases need no view.
 */
final class LineDragsTest {

  /**
   * A press on a link outside its labels, or on another figure, does not start moving a label.
   */
  @Test
  @DisplayName("A label is moved only from a press on a label of a link")
  void testStartLabelOutsideLabels() {
    final LineDrags drags = new LineDrags(null);
    assertAll(
        () -> assertFalse(drags.startLabel(Point.ORIGIN, new ClassDiagramFigures.LinkHit(1, Optional.empty()))),
        () -> assertFalse(drags.startLabel(Point.ORIGIN, new ClassDiagramFigures.NoteHit(0))));
  }

}
