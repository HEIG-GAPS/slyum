package ch.heig.sipa.slyum.model.uml;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link ClassifierDisplay}.
 */
final class ClassifierDisplayTest {

  /** A display of a project that hides the compartments and the literals. */
  private static final ClassDisplay HIDDEN = new ClassDisplay(ViewEntity.NOTHING, ParametersView.NAME, false, true);

  /**
   * A classifier that uses the default shows its compartments as the project.
   */
  @Test
  @DisplayName("A classifier using the default shows its compartments as the project")
  void testDefault() {
    assertAll(
        () -> assertTrue(ClassifierDisplay.DEFAULT.showsAttributes(ClassDisplay.DEFAULT)),
        () -> assertTrue(ClassifierDisplay.DEFAULT.showsMethods(ClassDisplay.DEFAULT)),
        () -> assertTrue(ClassifierDisplay.DEFAULT.showsEnumValues(ClassDisplay.DEFAULT)),
        () -> assertFalse(ClassifierDisplay.DEFAULT.showsAttributes(HIDDEN)),
        () -> assertFalse(ClassifierDisplay.DEFAULT.showsMethods(HIDDEN)),
        () -> assertFalse(ClassifierDisplay.DEFAULT.showsEnumValues(HIDDEN)),
        () -> assertThrows(NullPointerException.class, () -> new ClassifierDisplay(true, true, true, null)));
  }

  /**
   * A classifier with its own display ignores the project.
   */
  @Test
  @DisplayName("A classifier with its own display ignores the display of the project")
  void testOwn() {
    final ClassifierDisplay shown = new ClassifierDisplay(false, true, true, ClassifierDisplay.EnumValues.VISIBLE);
    final ClassifierDisplay hidden = new ClassifierDisplay(false, false, false, ClassifierDisplay.EnumValues.HIDE);
    assertAll(
        () -> assertTrue(shown.showsAttributes(HIDDEN)),
        () -> assertTrue(shown.showsMethods(HIDDEN)),
        () -> assertTrue(shown.showsEnumValues(HIDDEN)),
        () -> assertFalse(hidden.showsAttributes(ClassDisplay.DEFAULT)),
        () -> assertFalse(hidden.showsMethods(ClassDisplay.DEFAULT)),
        () -> assertFalse(hidden.showsEnumValues(ClassDisplay.DEFAULT)));
  }

  /**
   * The compartments chosen for a classifier are those of the project, or one of the choices of {@link ViewEntity};
   * choosing them keeps the display of the literals.
   */
  @Test
  @DisplayName("The compartments of a classifier follow the project or one of the four choices, literals kept")
  void testCompartments() {
    final ClassifierDisplay hidden = ClassifierDisplay.DEFAULT.withCompartments(ViewEntity.NOTHING);
    final ClassifierDisplay literals = new ClassifierDisplay(false, true, false, ClassifierDisplay.EnumValues.HIDE);
    assertAll(
        () -> assertEquals(Optional.empty(), ClassifierDisplay.DEFAULT.compartments()),
        () -> assertEquals(Optional.of(ViewEntity.NOTHING), hidden.compartments()),
        () -> assertFalse(hidden.showsAttributes(ClassDisplay.DEFAULT)),
        () -> assertEquals(ClassifierDisplay.DEFAULT, hidden.withCompartments(null)),
        () -> assertEquals(Optional.of(ViewEntity.ONLY_ATTRIBUTES), literals.compartments()),
        () -> assertEquals(ClassifierDisplay.EnumValues.HIDE, literals.withCompartments(ViewEntity.ALL).enumValues()),
        () -> assertEquals(Optional.of(ViewEntity.ALL), literals.withCompartments(ViewEntity.ALL).compartments()),
        () -> assertEquals(Optional.of(ViewEntity.ONLY_METHODS),
                           literals.withCompartments(ViewEntity.ONLY_METHODS).compartments()),
        () -> assertTrue(literals.withCompartments(null).useDefault()));
  }

}
