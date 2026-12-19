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
        () -> assertEquals("inout values : int [0..*] = 0 {seq}", full.toString()),
        () -> assertEquals("inout", ParameterDirectionKind.INOUT.keyword()),
        () -> assertEquals("out", ParameterDirectionKind.OUT.keyword()),
        () -> assertThrows(NullPointerException.class,
                           () -> new Parameter("a", INT, null, Multiplicity.ONE, "", Set.of())),
        () -> assertThrows(NullPointerException.class,
                           () -> new Parameter("a", INT, ParameterDirectionKind.IN, null, "", Set.of())),
        () -> assertThrows(NullPointerException.class,
                           () -> new Parameter("a", INT, ParameterDirectionKind.IN, Multiplicity.ONE, null, Set.of())));
  }

  /**
   * The text of a parameter shows every part of §9.4.4, the direction {@code in} and the default order and
   * uniqueness left out (D21 of the plan of the class diagram).
   */
  @Test
  @DisplayName("Parameter: [direction] name : type [multiplicity] = default {properties} is shown, in left out")
  void testToStringAll() {
    assertAll(
        () -> assertEquals("out items : int [1..*] {ordered, exception, stream}",
                           new Parameter("items", INT, ParameterDirectionKind.OUT, Multiplicity.ONE_OR_MORE, "",
                                         EnumSet.of(ParameterProperty.ORDERED, ParameterProperty.EXCEPTION,
                                                    ParameterProperty.STREAM)).toString()),
        () -> assertEquals("a : int = 1 {nonunique}",
                           new Parameter("a", INT, ParameterDirectionKind.IN, Multiplicity.ONE, "1",
                                         Set.of(ParameterProperty.NONUNIQUE)).toString()));
  }

  /**
   * The notation of §9.4.4 is read, and the text of a parameter read back gives the same parameter.
   */
  @Test
  @DisplayName("Parameter: the text [direction] name : type [multiplicity] = default {properties} is parsed")
  void testParse() {
    final Parameter parsed = Parameter.parse(" inout values : int [0..*] = 0 {sequence, exception, stream} ");
    assertAll(
        () -> assertEquals(ParameterDirectionKind.INOUT, parsed.direction()),
        () -> assertEquals("values", parsed.name()),
        () -> assertEquals(INT, parsed.type()),
        () -> assertEquals(Multiplicity.ZERO_OR_MORE, parsed.multiplicity()),
        () -> assertEquals("0", parsed.defaultValue()),
        () -> assertEquals(EnumSet.allOf(ParameterProperty.class), parsed.properties()),
        () -> assertEquals(parsed, Parameter.parse(parsed.toString())),
        () -> assertEquals(new Parameter("a", INT), Parameter.parse("a : int {unordered, unique}")),
        () -> assertEquals(new Parameter("a", INT), Parameter.parse("in a:int")),
        () -> assertEquals(ParameterDirectionKind.OUT, Parameter.parse("out\ta : int").direction()));
  }

  /**
   * A first word that is a direction is the name of the parameter when only its type follows.
   */
  @Test
  @DisplayName("Parameter: a parameter may be named in, out or inout")
  void testParseDirectionAsName() {
    assertAll(
        () -> assertEquals(new Parameter("in", INT), Parameter.parse("in : int")),
        () -> assertEquals(new Parameter("out", INT), Parameter.parse("out :int")),
        () -> assertEquals(new Parameter("x", INT, ParameterDirectionKind.OUT, Multiplicity.ONE, "", Set.of()),
                           Parameter.parse("out x : int")));
  }

  /**
   * A parameter without type, or with a property that is not one of §9.4.4, is rejected.
   */
  @Test
  @DisplayName("Parameter: a parameter without type or with an unknown property is rejected")
  void testParseInvalid() {
    assertAll(
        () -> assertEquals(ValidationError.INVALID_TYPE,
                           assertThrows(ModelException.class, () -> Parameter.parse("a")).getError()),
        () -> assertEquals(ValidationError.INVALID_TYPE,
                           assertThrows(ModelException.class, () -> Parameter.parse("out a")).getError()),
        () -> assertEquals(ValidationError.UNKNOWN_PROPERTY,
                           assertThrows(ModelException.class, () -> Parameter.parse("a : int {query}")).getError()),
        () -> assertEquals(ValidationError.INVALID_NAME,
                           assertThrows(ModelException.class, () -> Parameter.parse("out a b : int")).getError()));
  }

}
