package ch.heig.sipa.slyum.model.project;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests of {@link ZOrder}.
 */
final class ZOrderTest {

  /**
   * The elements moved go up or down, keeping their order among themselves; the others keep theirs.
   *
   * @param order the change of order.
   * @param moved the elements moved, separated by spaces.
   * @param expected the order expected, separated by spaces.
   */
  @ParameterizedTest(name = "{0} of {1} gives {2}")
  @CsvSource({
      "FRONT, b d, a c e b d",
      "BACK, b d, b d a c e",
      "FORWARD, b d, a c b e d",
      "FORWARD, d e, a b c d e",
      "FORWARD, a b, c a b d e",
      "BACKWARD, b d, b a d c e",
      "BACKWARD, a b, a b c d e",
      "BACKWARD, d e, a b d e c",
      "FRONT, x, a b c d e"
  })
  @DisplayName("Order: the elements moved pass the others, keeping their own order")
  void testApply(final ZOrder order, final String moved, final String expected) {
    final List<String> elements = List.of("a", "b", "c", "d", "e");
    final Set<String> chosen = Arrays.stream(moved.split(" ")).collect(Collectors.toSet());
    assertEquals(List.of(expected.split(" ")), order.apply(elements, chosen));
  }

}
