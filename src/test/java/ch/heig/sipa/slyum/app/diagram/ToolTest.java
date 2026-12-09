package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.model.uml.ClassEntity;
import ch.heig.sipa.slyum.model.uml.EnumEntity;
import ch.heig.sipa.slyum.model.uml.ModelException;
import ch.heig.sipa.slyum.model.uml.ValidationError;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests of {@link Tool#relation}: the generalization drawn by the tool joins only classifiers that can inherit.
 */
final class ToolTest {

  /** The identifier of the relation of the tests. */
  private static final int ID = 3;

  /**
   * An enumeration can neither inherit nor be inherited, at either end of the drag.
   */
  @Test
  @DisplayName("UML 1.4: an enumeration is never an end of a generalization drawn by the tool")
  void testInheritanceOfEnumeration() {
    final ClassEntity type = new ClassEntity(1, "Shape");
    final EnumEntity colour = new EnumEntity(2, "Colour");
    final ModelException child = assertThrows(ModelException.class, () -> Tool.INHERITANCE.relation(ID, colour, type));
    final ModelException parent = assertThrows(ModelException.class, () -> Tool.INHERITANCE.relation(ID, type, colour));
    assertAll(
        () -> assertEquals(ValidationError.INTERFACE_INHERITS_CLASS, child.getError()),
        () -> assertEquals(ValidationError.INTERFACE_INHERITS_CLASS, parent.getError()));
  }

}
