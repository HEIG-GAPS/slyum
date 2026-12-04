package ch.heig.sipa.slyum.model.uml14;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link EntityDisplay}.
 */
final class EntityDisplayTest {

  /** A display of a project that hides the compartments and the literals. */
  private static final ClassDisplay HIDDEN = new ClassDisplay(ViewEntity.NOTHING, ParametersView.NAME, false, true);

  /**
   * A classifier that uses the default shows its compartments as the project.
   */
  @Test
  @DisplayName("A classifier using the default shows its compartments as the project")
  void testDefault() {
    assertAll(
        () -> assertTrue(EntityDisplay.DEFAULT.showsAttributes(ClassDisplay.DEFAULT)),
        () -> assertTrue(EntityDisplay.DEFAULT.showsMethods(ClassDisplay.DEFAULT)),
        () -> assertTrue(EntityDisplay.DEFAULT.showsEnumValues(ClassDisplay.DEFAULT)),
        () -> assertFalse(EntityDisplay.DEFAULT.showsAttributes(HIDDEN)),
        () -> assertFalse(EntityDisplay.DEFAULT.showsMethods(HIDDEN)),
        () -> assertFalse(EntityDisplay.DEFAULT.showsEnumValues(HIDDEN)),
        () -> assertThrows(NullPointerException.class, () -> new EntityDisplay(true, true, true, null)));
  }

  /**
   * A classifier with its own display ignores the project.
   */
  @Test
  @DisplayName("A classifier with its own display ignores the display of the project")
  void testOwn() {
    final EntityDisplay shown = new EntityDisplay(false, true, true, EntityDisplay.EnumValues.VISIBLE);
    final EntityDisplay hidden = new EntityDisplay(false, false, false, EntityDisplay.EnumValues.HIDE);
    assertAll(
        () -> assertTrue(shown.showsAttributes(HIDDEN)),
        () -> assertTrue(shown.showsMethods(HIDDEN)),
        () -> assertTrue(shown.showsEnumValues(HIDDEN)),
        () -> assertFalse(hidden.showsAttributes(ClassDisplay.DEFAULT)),
        () -> assertFalse(hidden.showsMethods(ClassDisplay.DEFAULT)),
        () -> assertFalse(hidden.showsEnumValues(ClassDisplay.DEFAULT)));
  }

}
