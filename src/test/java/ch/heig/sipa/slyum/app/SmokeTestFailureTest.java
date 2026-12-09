package ch.heig.sipa.slyum.app;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests of the failure of {@link SmokeTest}: a file whose diagram has no classifier draws nothing, which fails the
 * smoke test. The smoke test starts the JavaFX toolkit, which can be started only once per JVM: this case cannot share
 * the class of {@link SmokeTestTest}, Surefire running each test class in its own JVM.
 */
final class SmokeTestFailureTest {

  /** A fictitious file of Slyum 5.x whose class diagram is empty. */
  private static final String EMPTY = """
      <?xml version="1.0" encoding="UTF-8"?>
      <classDiagram name="Empty">
        <diagramElements/>
        <umlView name="View" grid="10"/>
      </classDiagram>
      """;

  /**
   * A diagram without classifier draws nothing: the smoke test fails.
   */
  @Test
  @DisplayName("The smoke test fails when the diagram drawn is empty")
  void testEmptyDiagram() {
    assertThrows(IllegalStateException.class, () -> SmokeTest.run(EMPTY));
  }

}
