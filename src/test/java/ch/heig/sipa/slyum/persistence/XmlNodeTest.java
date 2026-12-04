package ch.heig.sipa.slyum.persistence;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link XmlNode}: the tree read, its navigation, and the limits against hostile documents.
 */
final class XmlNodeTest {

  /** The limit of size of the tests, larger than the documents of the tests. */
  private static final long LIMIT = 1 << 16;
  /** A limit of size smaller than the document of the tests. */
  private static final long SMALL_LIMIT = 10;

  /**
   * Reads a document given as text.
   *
   * @param xml the document.
   * @param limit the largest number of bytes read.
   *
   * @return the root element.
   *
   * @throws IOException if the document is rejected.
   */
  private static XmlNode read(final String xml, final long limit) throws IOException {
    return XmlNode.read(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)), limit);
  }

  /**
   * Returns the error of a document rejected.
   *
   * @param xml the document.
   * @param limit the largest number of bytes read.
   *
   * @return the code of the error.
   */
  private static FormatError error(final String xml, final long limit) {
    return assertThrows(FileFormatException.class, () -> read(xml, limit)).getError();
  }

  /**
   * The elements keep their name, their attributes in order, their text stripped (CDATA included) and their
   * children.
   *
   * @throws IOException if the document cannot be read.
   */
  @Test
  @DisplayName("XML: an element keeps its name, attributes in order, stripped text and children")
  void testRead() throws IOException {
    final XmlNode root = read("""
        <?xml version="1.0"?>
        <!-- a comment -->
        <root b="2" a="1"> text <![CDATA[<raw>]]><child n="x"/><child n="y">inner</child><other/></root>
        """, LIMIT);
    assertAll(
        () -> assertEquals("root", root.name()),
        () -> assertEquals(List.of("b", "a"), List.copyOf(root.attributes().keySet())),
        () -> assertEquals("text <raw>", root.text()),
        () -> assertEquals("1", root.attribute("a").orElseThrow()),
        () -> assertTrue(root.attribute("c").isEmpty()),
        () -> assertEquals("x", root.child("child").orElseThrow().attribute("n").orElseThrow()),
        () -> assertTrue(root.child("missing").isEmpty()),
        () -> assertEquals(List.of("", "inner"), root.children("child").stream().map(XmlNode::text).toList()),
        () -> assertEquals(2 + 1, root.children().size()));
  }

  /**
   * The attributes and the children are copied.
   */
  @Test
  @DisplayName("XML: the attributes and the children of an element are copied and unmodifiable")
  void testCopy() {
    final XmlNode node = new XmlNode("node", Map.of("a", "1"), "", List.of());
    final Map<String, String> attributes = node.attributes();
    final List<XmlNode> children = node.children();
    assertAll(
        () -> assertThrows(UnsupportedOperationException.class, attributes::clear),
        () -> assertThrows(UnsupportedOperationException.class, children::clear));
  }

  /**
   * A document that is not well-formed XML is rejected.
   */
  @Test
  @DisplayName("XML: a document that is not well formed is rejected")
  void testNotWellFormed() {
    assertAll(
        () -> assertEquals(FormatError.NOT_WELL_FORMED, error("<root>", LIMIT)),
        () -> assertEquals(FormatError.NOT_WELL_FORMED, error("<?xml version=\"1.0\"?>", LIMIT)),
        () -> assertEquals(FormatError.NOT_WELL_FORMED, error("", LIMIT)));
  }

  /**
   * A document longer than the limit is rejected as too large.
   */
  @Test
  @DisplayName("Security: a document longer than the limit is rejected as too large")
  void testTooLong() {
    assertEquals(FormatError.TOO_LARGE, error("<root><child/><child/></root>", SMALL_LIMIT));
  }

  /**
   * A document deeper than the limit is rejected as too large; one at the limit is read.
   */
  @Test
  @DisplayName("Security: a document deeper than the limit is rejected as too large")
  void testTooDeep() {
    final String deepest = "<a>".repeat(XmlNode.MAX_DEPTH) + "</a>".repeat(XmlNode.MAX_DEPTH);
    final String deeper = "<a>".repeat(XmlNode.MAX_DEPTH + 1) + "</a>".repeat(XmlNode.MAX_DEPTH + 1);
    assertAll(
        () -> assertEquals("a", read(deepest, LIMIT).name()),
        () -> assertEquals(FormatError.TOO_LARGE, error(deeper, LIMIT)));
  }

  /**
   * A document of more elements than the limit is rejected as too large.
   */
  @Test
  @DisplayName("Security: a document of more elements than the limit is rejected as too large")
  void testTooMany() {
    final String xml = "<r>" + "<a/>".repeat(XmlNode.MAX_ELEMENTS) + "</r>";
    assertEquals(FormatError.TOO_LARGE, error(xml, ProjectFormat.MAX_ENTRY));
  }

  /**
   * The external entities and the DTDs are never read (XXE).
   */
  @Test
  @DisplayName("Security: the DTDs and external entities of a document are never read (XXE)")
  void testXxe() {
    final String xml = """
        <?xml version="1.0"?>
        <!DOCTYPE root [<!ENTITY secret SYSTEM "file:///etc/passwd">]>
        <root>&secret;</root>
        """;
    assertThrows(FileFormatException.class, () -> read(xml, LIMIT));
  }

}
