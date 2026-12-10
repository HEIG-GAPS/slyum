package ch.heig.sipa.slyum.render.export;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests of {@link ExportName}: the name proposed for the file of an export (issue 126 of GitLab).
 */
final class ExportNameTest {

  /**
   * The name joins the name of the project, the name of the diagram and its version, then the extension.
   */
  @Test
  @DisplayName("Export: the file is named after the project, the diagram and its version")
  void testParts() {
    assertAll(
        () -> assertEquals("Library - Domain - 1.2.png", ExportName.of("Library", "Domain", "1.2", "png")),
        () -> assertEquals("Library - Domain.pdf", ExportName.of("Library", "Domain", "", "pdf")),
        () -> assertEquals("Library - 2.svg", ExportName.of("Library", "Library", "2", "svg")),
        () -> assertEquals("Domain.eps", ExportName.of("", "Domain", " ", "eps")),
        () -> assertEquals("diagram.jpg", ExportName.of("", "", "", "jpg")));
  }

  /**
   * The characters forbidden in a file name and the control characters become one space; the dots and spaces at the
   * ends of a part are removed.
   */
  @Test
  @DisplayName("Export: the characters forbidden in a file name are replaced, the ends of the parts trimmed")
  void testClean() {
    assertAll(
        () -> assertEquals("a b c d", ExportName.clean("a/b\\:c\t\u0001 d")),
        () -> assertEquals("v1.0", ExportName.clean(" ..v1.0.. ")),
        () -> assertEquals("", ExportName.clean("?*.")),
        () -> assertEquals("A - B - x y.png", ExportName.of("A", "B", "x<>y", "png")));
  }

}
