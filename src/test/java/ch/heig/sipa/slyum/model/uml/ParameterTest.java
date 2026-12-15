package ch.heig.sipa.slyum.model.uml;

import java.util.EnumSet;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests of {@link Parameter}.
 */
final class ParameterTest {

  /** The type of the parameters of the tests. */
  private static final Type INT = new Type("int");

  /**
   * A parameter has a valid name and a type.
   */
  @Test
  @DisplayName("Parameter: a parameter has a valid name and a type")
  void testConstructor() {
    final ModelException exception = assertThrows(ModelException.class, () -> new Parameter("a b", INT));
    assertAll(
        () -> assertEquals(ValidationError.INVALID_NAME, exception.getError()),
        () -> assertThrows(NullPointerException.class, () -> new Parameter("count", null)),
        () -> assertEquals(INT, new Parameter("count", INT).type()));
  }

  /**
   * A parameter is shown as {@code name : type}.
   */
  @Test
  @DisplayName("Parameter: a parameter is shown as name : type")
  void testToString() {
    assertEquals("count : int", new Parameter("count", INT).toString());
  }

  /**
   * A parameter is {@code in}, of multiplicity one, without default value nor property by default; every part of the
   * notation of §9.4.4 is held, the properties copied.
   */
  @Test
  @DisplayName("Parameter: a parameter has a direction, a multiplicity, a default value and properties")
  void testFullParameter() {
    final Set<ParameterProperty> asked = EnumSet.of(ParameterProperty.ORDERED, ParameterProperty.NONUNIQUE);
    final Parameter plain = new Parameter("count", INT);
    final Parameter full = new Parameter("values", INT, ParameterDirectionKind.INOUT, Multiplicity.ZERO_OR_MORE, "0",
                                         asked);
    asked.add(ParameterProperty.STREAM);
    assertAll(
        () -> assertEquals(ParameterDirectionKind.IN, plain.direction()),
        () -> assertEquals(Multiplicity.ONE, plain.multiplicity()),
        () -> assertEquals("", plain.defaultValue()),
        () -> assertEquals(Set.of(), plain.properties()),
        () -> assertEquals(ParameterDirectionKind.INOUT, full.direction()),
        () -> assertTrue(full.has(ParameterProperty.ORDERED)),
        () -> assertFalse(full.has(ParameterProperty.STREAM)),
        () -> assertFalse(full.has(ParameterProperty.EXCEPTION)),
        () -> assertEquals("values : int", full.toString()),
        () -> assertEquals("inout", ParameterDirectionKind.INOUT.keyword()),
        () -> assertEquals("out", ParameterDirectionKind.OUT.keyword()),
        () -> assertThrows(NullPointerException.class,
                           () -> new Parameter("a", INT, null, Multiplicity.ONE, "", Set.of())),
        () -> assertThrows(NullPointerException.class,
                           () -> new Parameter("a", INT, ParameterDirectionKind.IN, null, "", Set.of())),
        () -> assertThrows(NullPointerException.class,
                           () -> new Parameter("a", INT, ParameterDirectionKind.IN, Multiplicity.ONE, null, Set.of())));
  }

}
