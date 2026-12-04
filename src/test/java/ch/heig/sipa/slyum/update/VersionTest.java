package ch.heig.sipa.slyum.update;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link Version}: reading, order, version of the application.
 */
final class VersionTest {

  /**
   * A version is read with or without the prefix of a tag, with its qualifier.
   */
  @Test
  @DisplayName("A version is read from pom.xml, a tag or a qualified version")
  void testParse() {
    assertAll(
        () -> assertEquals(new Version(1, 2, 0, ""), Version.parse("1.2.0")),
        () -> assertEquals(new Version(1, 2, 0, ""), Version.parse("v1.2.0")),
        () -> assertEquals(new Version(1, 2, 0, ""), Version.parse("slyum-1.2.0")),
        () -> assertEquals(new Version(1, 0, 0, "SNAPSHOT"), Version.parse("1.0.0-SNAPSHOT")),
        () -> assertEquals(new Version(1, 0, 0, "beta.2"), Version.parse("slyum-1.0.0-beta.2")),
        () -> assertEquals(new Version(1, 0, 0, "x-y.z"), Version.parse("1.0.0-x-y.z")),
        () -> assertEquals("10.20.30-rc.1", Version.parse("10.20.30-rc.1").toString()),
        () -> assertEquals("10.20.30", Version.parse("10.20.30").toString()));
  }

  /**
   * A qualifier {@code alpha.N}, {@code beta.N} or {@code rc.N} makes a pre-release, any other qualifier a
   * development version; a version without qualifier is a release.
   */
  @Test
  @DisplayName("Version: alpha, beta and rc are pre-releases, any other qualifier a development version")
  void testKind() {
    assertAll(
        () -> assertTrue(Version.parse("1.0.0-alpha.1").prerelease()),
        () -> assertTrue(Version.parse("1.0.0-beta.10").prerelease()),
        () -> assertTrue(Version.parse("1.0.0-rc.2").prerelease()),
        () -> assertFalse(Version.parse("1.0.0-rc.2").development()),
        () -> assertTrue(Version.parse("1.0.0-SNAPSHOT").development()),
        () -> assertFalse(Version.parse("1.0.0-SNAPSHOT").prerelease()),
        () -> assertTrue(Version.parse("1.0.0-alpha").development()),
        () -> assertFalse(Version.parse("1.0.0").prerelease()),
        () -> assertFalse(Version.parse("1.0.0").development()),
        () -> assertThrows(NullPointerException.class, () -> new Version(1, 0, 0, null)));
  }

  /**
   * A text that is not a version is rejected, and so is a negative number.
   *
   * @param text the text.
   */
  @ParameterizedTest
  @ValueSource(strings = {"", "1.2", "1.2.3.4", "x1.2.3", "1.2.3-", "1.2.3 ", "1.2.a", "1.2.3_beta", "1.2.3-é",
                          "1.2.3-beta 1", "1.2.1234567890", "1234567890.0.0"})
  @DisplayName("A text that is not a version is rejected")
  void testInvalid(final String text) {
    assertThrows(IllegalArgumentException.class, () -> Version.parse(text));
  }

  /**
   * No number of a version is negative.
   */
  @Test
  @DisplayName("A negative version number is rejected")
  void testNegative() {
    assertAll(
        () -> assertThrows(IllegalArgumentException.class, () -> new Version(-1, 0, 0, "")),
        () -> assertThrows(IllegalArgumentException.class, () -> new Version(0, -1, 0, "")),
        () -> assertThrows(IllegalArgumentException.class, () -> new Version(0, 0, -1, "")));
  }

  /**
   * The versions are ordered by major, minor and patch number; then a development version, the alpha, beta and
   * release candidate pre-releases by their number, and the release.
   */
  @Test
  @DisplayName("The versions are ordered by their numbers, then development, alpha, beta, rc and release")
  void testOrder() {
    final List<Version> ordered = Stream.of("1.0.0-SNAPSHOT", "1.0.0", "1.0.1", "1.1.0-SNAPSHOT", "1.1.0-alpha.1",
                                            "1.1.0-alpha.2", "1.1.0-alpha.10", "1.1.0-beta.1", "1.1.0-rc.1", "1.1.0",
                                            "2.0.0")
                                        .map(Version::parse).toList();
    assertAll(
        () -> assertEquals(ordered, ordered.reversed().stream().sorted().toList()),
        () -> assertTrue(Version.parse("1.0.10").isNewerThan(Version.parse("1.0.9"))),
        () -> assertFalse(Version.parse("1.0.0").isNewerThan(Version.parse("1.0.0"))),
        () -> assertFalse(Version.parse("1.0.0-SNAPSHOT").isNewerThan(Version.parse("1.0.0"))));
  }

  /**
   * The version of the application is the one of {@code pom.xml}, written into the resources by Maven.
   */
  @Test
  @DisplayName("The version of the application comes from pom.xml")
  void testCurrent() {
    final Version current = Version.current();
    assertEquals(current, Version.parse(current.toString()));
  }

}
