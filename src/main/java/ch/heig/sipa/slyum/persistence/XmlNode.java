package ch.heig.sipa.slyum.persistence;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.xml.XMLConstants;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;

/**
 * An element of a small XML document read in memory: its name, its attributes, its text and its children.
 *
 * <p><b>Reading</b> ({@link #read(InputStream, long)}): the document is read by StAX, with the DTDs and the external
 * entities disabled (XXE, AGENTS.md §5), from at most a given number of bytes; the depth of the elements and their
 * number are capped too, so that a hostile file cannot exhaust the memory. The encoding is the one declared by the
 * document (the files of Slyum 5.x are in ISO-8859-15).</p>
 *
 * <p>Immutable once read, safe for concurrent use.</p>
 *
 * @param name the local name of the element.
 * @param attributes the attributes, by local name, in the order of the document.
 * @param text the text directly inside the element, without its children, stripped.
 * @param children the child elements, in order.
 */
@SuppressWarnings("java:S1162")
public record XmlNode(String name, Map<String, String> attributes, String text, List<XmlNode> children) {

  /** The deepest element accepted. */
  static final int MAX_DEPTH = 64;
  /** The largest number of elements accepted. */
  static final int MAX_ELEMENTS = 1_000_000;

  /**
   * Copies the attributes and the children.
   *
   * @param name the local name.
   * @param attributes the attributes.
   * @param text the text.
   * @param children the children.
   */
  public XmlNode {
    attributes = Collections.unmodifiableMap(new LinkedHashMap<>(attributes));
    children = List.copyOf(children);
  }

  /**
   * Reads a document.
   *
   * @param in the document; it is not closed.
   * @param maxBytes the largest number of bytes read.
   *
   * @return the root element.
   *
   * @throws FileFormatException with {@link FormatError#TOO_LARGE} if the document is longer than the limit or too
   *                             deep or too large, or {@link FormatError#NOT_WELL_FORMED} if it is not well-formed XML.
   * @throws IOException if the document cannot be read.
   */
  public static XmlNode read(final InputStream in, final long maxBytes) throws IOException {
    final LimitedInputStream limited = new LimitedInputStream(in, maxBytes);
    final XMLInputFactory factory = XMLInputFactory.newFactory();
    factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
    factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
    factory.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
    try {
      final XMLStreamReader reader = factory.createXMLStreamReader(limited);
      try {
        return parse(reader);
      } finally {
        reader.close();
      }
    } catch (final XMLStreamException e) {
      if (limited.exceeded()) {
        throw new FileFormatException(FormatError.TOO_LARGE, e);
      }
      throw new FileFormatException(FormatError.NOT_WELL_FORMED, e);
    }
  }

  /**
   * Builds the tree of the elements read by a reader positioned at the start of the document.
   *
   * @param reader the reader.
   *
   * @return the root element.
   *
   * @throws XMLStreamException if the document is not well formed.
   * @throws FileFormatException with {@link FormatError#TOO_LARGE} if the document is too deep or has too many
   *                             elements (a document without root element is rejected by the parser itself; the
   *                             JDK reader reports CDATA sections and text as characters, never outside the root).
   */
  private static XmlNode parse(final XMLStreamReader reader) throws XMLStreamException, FileFormatException {
    final Deque<Builder> stack = new ArrayDeque<>();
    XmlNode root = null;
    int count = 0;
    while (reader.hasNext()) {
      switch (reader.next()) {
        case XMLStreamConstants.START_ELEMENT -> count = start(reader, stack, count);
        case XMLStreamConstants.CHARACTERS -> stack.peek().text.append(reader.getText());
        case XMLStreamConstants.END_ELEMENT -> root = end(stack, root);
        default -> {
          // The other events (comments, processing instructions, end of document) carry no content.
        }
      }
    }
    return root;
  }

  /**
   * Starts an element: checks the limits of the document, then pushes the element on the stack.
   *
   * @param reader the reader, on the start of the element.
   * @param stack the elements being read, the innermost on the top.
   * @param count the number of elements started before this one.
   *
   * @return the number of elements started, this one included.
   *
   * @throws FileFormatException with {@link FormatError#TOO_LARGE} if the document holds too many elements or is too
   *                             deep.
   */
  private static int start(final XMLStreamReader reader, final Deque<Builder> stack, final int count)
      throws FileFormatException {
    final int started = count + 1;
    if (started > MAX_ELEMENTS || stack.size() >= MAX_DEPTH) {
      throw new FileFormatException(FormatError.TOO_LARGE);
    }
    stack.push(new Builder(reader));
    return started;
  }

  /**
   * Finishes the element on the top of the stack and adds it to its parent.
   *
   * @param stack the elements being read, the innermost on the top; not empty.
   * @param root the root element read so far, {@code null} until the root is finished.
   *
   * @return the element finished if it is the root, {@code root} otherwise.
   */
  private static XmlNode end(final Deque<Builder> stack, final XmlNode root) {
    final XmlNode node = stack.pop().build();
    if (stack.isEmpty()) {
      return node;
    }
    stack.peek().children.add(node);
    return root;
  }

  /**
   * Returns an attribute.
   *
   * @param attribute the local name of the attribute.
   *
   * @return its value, or nothing if the element has no such attribute.
   */
  public Optional<String> attribute(final String attribute) {
    return Optional.ofNullable(attributes.get(attribute));
  }

  /**
   * Returns the first child of a name.
   *
   * @param child the local name of the child.
   *
   * @return the child, or nothing if there is none.
   */
  public Optional<XmlNode> child(final String child) {
    return children.stream().filter(node -> node.name.equals(child)).findFirst();
  }

  /**
   * Returns the children of a name.
   *
   * @param child the local name of the children.
   *
   * @return the children, in order.
   */
  public List<XmlNode> children(final String child) {
    return children.stream().filter(node -> node.name.equals(child)).toList();
  }

  /**
   * The element being read: its name, its attributes, and what is read inside it.
   */
  private static final class Builder {

    /** The local name. */
    private final String name;
    /** The attributes. */
    private final Map<String, String> attributes = new LinkedHashMap<>();
    /** The text read so far. */
    private final StringBuilder text = new StringBuilder();
    /** The children read so far. */
    private final List<XmlNode> children = new ArrayList<>();

    /**
     * Starts an element at the position of a reader.
     *
     * @param reader the reader, at a start element.
     */
    Builder(final XMLStreamReader reader) {
      name = reader.getLocalName();
      for (int index = 0; index < reader.getAttributeCount(); index++) {
        attributes.put(reader.getAttributeLocalName(index), reader.getAttributeValue(index));
      }
    }

    /**
     * Finishes the element.
     *
     * @return the element.
     */
    XmlNode build() {
      return new XmlNode(name, attributes, text.toString().strip(), children);
    }

  }

}
