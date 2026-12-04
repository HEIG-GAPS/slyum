package ch.heig.sipa.slyum.app;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

/**
 * Tests of {@link SmokeTest}, run through the {@link Launcher} as the release workflow runs it. The smoke test starts
 * the JavaFX toolkit, which can be started only once per JVM: Surefire runs each test class in its own JVM.
 */
final class SmokeTestTest {

  /**
   * The launcher runs the whole smoke test of the packaged application and returns.
   */
  @Test
  @DisplayName("The smoke test passes through the launcher")
  void testSmoke() {
    assertDoesNotThrow(() -> Launcher.main(new String[] {SmokeTest.ARGUMENT}));
  }

}
