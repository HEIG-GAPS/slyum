package ch.heig.sipa.slyum.model.uml;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests of {@link Multiplicity}.
 */
final class MultiplicityTest {

  /** A bound used by the tests. */
  private static final int THREE = 3;
  /** Another bound used by the tests. */
  private static final int FIVE = 5;
  /** The largest bound of nine digits. */
  private static final int NINE_DIGITS = 999_999_999;

  /**
   * The lower bound cannot exceed the upper bound.
   */
  @Test
  @DisplayName("Multiplicity: the lower bound cannot exceed the upper bound")
  void testLowerNotAboveUpper() {
    final ModelException exception = assertThrows(ModelException.class, () -> new Multiplicity(2, 1));
    assertAll(
        () -> assertEquals(ValidationError.INVALID_MULTIPLICITY, exception.getError()),
        () -> assertEquals(2, new Multiplicity(2, 2).upper()));
  }

  /**
   * The lower bound is not negative.
   */
  @Test
  @DisplayName("Multiplicity: the lower bound is not negative")
  void testLowerNotNegative() {
    assertThrows(ModelException.class, () -> new Multiplicity(-1, 1));
  }

  /**
   * The multiplicities are read in the form {@code lower..upper}, {@code *} meaning unlimited.
   */
  @Test
  @DisplayName("Multiplicity: the form lower..upper is parsed, * being an unlimited upper bound")
  void testParse() {
    assertAll(
        () -> assertEquals(Multiplicity.ONE, Multiplicity.parse("1")),
        () -> assertEquals(Multiplicity.ZERO_OR_MORE, Multiplicity.parse("*")),
        () -> assertEquals(Multiplicity.ONE_OR_MORE, Multiplicity.parse(" 1 .. * ")),
        () -> assertEquals(new Multiplicity(THREE, FIVE), Multiplicity.parse("3..5")),
        () -> assertEquals(Multiplicity.OPTIONAL, Multiplicity.parse("0..1")));
  }

  /**
   * A text that is not a multiplicity, or an unlimited lower bound, is rejected.
   */
  @Test
  @DisplayName("Multiplicity: a malformed text or an unlimited lower bound is rejected")
  void testParseInvalid() {
    assertAll(
        () -> assertThrows(ModelException.class, () -> Multiplicity.parse("")),
        () -> assertThrows(ModelException.class, () -> Multiplicity.parse("a..b")),
        () -> assertThrows(ModelException.class, () -> Multiplicity.parse("1..")),
        () -> assertThrows(ModelException.class, () -> Multiplicity.parse("*..1")),
        () -> assertThrows(ModelException.class, () -> Multiplicity.parse("*..*")),
        () -> assertThrows(ModelException.class, () -> Multiplicity.parse("5..3")));
  }

  /**
   * A bound has one to nine ASCII digits, surrounded by ASCII white spaces only, and the text holds at most one range.
   */
  @Test
  @DisplayName("Multiplicity: a bound has one to nine ASCII digits, surrounded by ASCII white spaces")
  void testParseBounds() {
    assertAll(
        () -> assertEquals(new Multiplicity(NINE_DIGITS, NINE_DIGITS), Multiplicity.parse("999999999")),
        () -> assertEquals(new Multiplicity(1, FIVE), Multiplicity.parse("\t1\n..\u000B5\f\r")),
        () -> assertThrows(ModelException.class, () -> Multiplicity.parse("1000000000")),
        () -> assertThrows(ModelException.class, () -> Multiplicity.parse("\u00A01")),
        () -> assertThrows(ModelException.class, () -> Multiplicity.parse("\u0661")),
        () -> assertThrows(ModelException.class, () -> Multiplicity.parse("1..2..3")),
        () -> assertThrows(ModelException.class, () -> Multiplicity.parse("1...2")),
        () -> assertThrows(ModelException.class, () -> Multiplicity.parse("1 2")),
        () -> assertThrows(ModelException.class, () -> Multiplicity.parse("..1")));
  }

  /**
   * The text shows a single bound when both are equal, and {@code *} for an unlimited bound.
   */
  @Test
  @DisplayName("Multiplicity: the text is lower..upper, a single bound when equal, * when unlimited")
  void testToString() {
    assertAll(
        () -> assertEquals("1", Multiplicity.ONE.toString()),
        () -> assertEquals("0..1", Multiplicity.OPTIONAL.toString()),
        () -> assertEquals("0..*", Multiplicity.ZERO_OR_MORE.toString()),
        () -> assertEquals("*", new Multiplicity(Multiplicity.MANY, Multiplicity.MANY).toString()),
        () -> assertEquals("3..5", new Multiplicity(THREE, FIVE).toString()));
  }

  /**
   * The usual multiplicities offered by the fields of the cardinalities are, in order, 1, 0..1, 0..* and 1..*
   * (issue 126 of GitLab).
   */
  @Test
  @DisplayName("Multiplicity: the usual values offered are 1, 0..1, 0..* and 1..*")
  void testCommon() {
    assertEquals(java.util.List.of("1", "0..1", "0..*", "1..*"),
                 Multiplicity.COMMON.stream().map(Multiplicity::toString).toList());
  }

}
