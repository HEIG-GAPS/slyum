package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.uml.ClassModel;
import ch.heig.sipa.slyum.render.uml.ClassDiagramFigures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Tests of {@link MultiEnds}: only a click on a class chooses an end of a new n-ary association.
 */
final class MultiEndsTest {

  /**
   * A click on a figure that is not a classifier (a note, a link) chooses nothing.
   */
  @Test
  @DisplayName("N-ary association: a click on a figure other than a class chooses no end")
  void testOtherFigure() {
    final MultiEnds ends = new MultiEnds();
    final ClassModel model = new ClassModel();
    ends.toggle(new ClassDiagramFigures.NoteHit(0), model);
    ends.toggle(new ClassDiagramFigures.LinkHit(1, Optional.empty()), model);
    assertAll(
        () -> assertEquals(Optional.empty(), ends.create(model, new Diagram("D"), Rgb.BLACK)),
        () -> assertFalse(ends.clear()));
  }

}
