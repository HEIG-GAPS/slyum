package ch.heig.sipa.slyum.persistence;

import ch.heig.sipa.slyum.model.project.Project;
import org.xml.sax.SAXException;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileTime;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import javax.xml.XMLConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;

/**
 * The project format of Slyum 6 (AGENTS.md §5): a ZIP archive holding {@value #PROJECT_ENTRY}, an XML document of the
 * namespace {@value #NAMESPACE} described by {@code project.xsd}, at the format version {@value #FORMAT_VERSION}.
 *
 * <p><b>Saving</b> ({@link #save(Project, Path)}): the project is written into a temporary file of the same folder,
 * then moved over the target (atomically when the file system allows it), so that a failure never damages the file
 * saved before.</p>
 *
 * <p><b>Opening</b> ({@link #open(Path)}): the archive must hold the entry {@value #PROJECT_ENTRY} only, of at most
 * {@value #MAX_ENTRY} bytes uncompressed (no other name, so no path traversal); its document is validated against the
 * schema, with the external entities, DTDs and schemas disabled (XXE), then read. A document of a newer format version
 * is rejected ({@link FormatError#UNSUPPORTED_VERSION}).</p>
 *
 * <p>Stateless, safe for concurrent use.</p>
 */
@SuppressWarnings("java:S1162")
public final class ProjectFormat {

  /** The extension of the project files, fixed by the maintainer (2026-11-30). */
  public static final String EXTENSION = "slyum";
  /** The current format version. */
  public static final int FORMAT_VERSION = 1;
  /** The namespace of {@value #PROJECT_ENTRY}. */
  public static final String NAMESPACE = "urn:ch.heig.sipa.slyum:project";
  /** The name of the main entry of the archive. */
  public static final String PROJECT_ENTRY = "project.xml";
  /** The number of years between 1970 and 1980, the first year of the DOS time of ZIP. */
  private static final int DOS_EPOCH_OFFSET = 10;
  /** The largest uncompressed entry accepted, in bytes (64 MiB). */
  public static final long MAX_ENTRY = 64L << 20;
  /** The form of a format version read as an {@code int}: at most nine decimal digits. */
  private static final Pattern VERSION = Pattern.compile("\\d{1,9}");
  /** The date of the entry, fixed so that a project is always written as the same bytes (0, the start of 1980 in
   *  the DOS time of ZIP). */
  private static final FileTime ENTRY_TIME = FileTime.fromMillis(LocalDateTime.of(LocalDate.EPOCH.plusYears(
      DOS_EPOCH_OFFSET), LocalTime.MIDNIGHT).toInstant(ZoneOffset.UTC).toEpochMilli());
  /** The resource of the schema. */
  private static final String SCHEMA = "project.xsd";

  /**
   * Prevents the instantiation of this utility class.
   */
  private ProjectFormat() {
  }

  /**
   * Saves a project into a file, atomically.
   *
   * @param project the project.
   * @param file the file, created or replaced.
   *
   * @throws IOException if the file cannot be written; the previous file, if any, is then unchanged.
   */
  public static void save(final Project project, final Path file) throws IOException {
    final Path folder = file.toAbsolutePath().getParent();
    final Path temporary = Files.createTempFile(folder, ".slyum-", ".tmp");
    try {
      try (OutputStream out = Files.newOutputStream(temporary)) {
        write(project, out);
      }
      move(temporary, file);
    } finally {
      Files.deleteIfExists(temporary);
    }
  }

  /**
   * Moves a file over another one, atomically when the file system allows it.
   *
   * @param source the file moved.
   * @param target the file replaced.
   *
   * @throws IOException if the file cannot be moved.
   */
  private static void move(final Path source, final Path target) throws IOException {
    try {
      Files.move(source, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    } catch (AtomicMoveNotSupportedException _) {
      Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
    }
  }

  /**
   * Writes a project as an archive.
   *
   * @param project the project.
   * @param out the stream receiving the archive; it is not closed.
   *
   * @throws IOException if the archive cannot be written.
   */
  public static void write(final Project project, final OutputStream out) throws IOException {
    final ZipOutputStream zip = new ZipOutputStream(out);
    final ZipEntry entry = new ZipEntry(PROJECT_ENTRY);
    entry.setLastModifiedTime(ENTRY_TIME);
    zip.putNextEntry(entry);
    try {
      ProjectWriter.write(project, zip);
    } catch (final XMLStreamException e) {
      throw new IOException("The project cannot be written.", e);
    }
    zip.closeEntry();
    zip.finish();
  }

  /**
   * Opens a project file.
   *
   * @param file the file.
   *
   * @return the project.
   *
   * @throws FileFormatException if the file is not a project of Slyum, is too large, or of a newer format version.
   * @throws IOException if the file cannot be read.
   */
  public static Project open(final Path file) throws IOException {
    try (InputStream in = Files.newInputStream(file)) {
      return read(in);
    }
  }

  /**
   * Reads a project from an archive.
   *
   * @param in the archive; it is not closed.
   *
   * @return the project.
   *
   * @throws FileFormatException if the archive is not a project of Slyum, is too large, or of a newer format version.
   * @throws IOException if the archive cannot be read.
   */
  public static Project read(final InputStream in) throws IOException {
    final byte[] document = entry(in);
    validate(document);
    return ProjectReader.read(XmlNode.read(new ByteArrayInputStream(document), MAX_ENTRY));
  }

  /**
   * Reads the single entry of the archive.
   *
   * @param in the archive.
   *
   * @return the uncompressed content of {@value #PROJECT_ENTRY}.
   *
   * @throws FileFormatException with {@link FormatError#NOT_WELL_FORMED} if the archive is damaged, or
   *                             {@link FormatError#NOT_A_PROJECT} if it holds another entry or no project (a stream
   *                             that is not an archive holds no entry), or
   *                             {@link FormatError#TOO_LARGE} if the entry is too large.
   * @throws IOException if the archive cannot be read.
   */
  private static byte[] entry(final InputStream in) throws IOException {
    final ZipInputStream zip = new ZipInputStream(in);
    byte[] document = null;
    try {
      for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
        if (!PROJECT_ENTRY.equals(entry.getName()) || document != null) {
          throw new FileFormatException(FormatError.NOT_A_PROJECT);
        }
        document = readBounded(zip);
      }
    } catch (final ZipException e) {
      throw new FileFormatException(FormatError.NOT_WELL_FORMED, e);
    }
    if (document == null) {
      throw new FileFormatException(FormatError.NOT_A_PROJECT);
    }
    return document;
  }

  /**
   * Reads the current entry of an archive, at most {@value #MAX_ENTRY} bytes.
   *
   * @param zip the archive, positioned at the entry.
   *
   * @return the content of the entry.
   *
   * @throws FileFormatException with {@link FormatError#TOO_LARGE} if the entry is larger than the limit.
   * @throws IOException if the entry cannot be read.
   */
  private static byte[] readBounded(final InputStream zip) throws IOException {
    final ByteArrayOutputStream content = new ByteArrayOutputStream();
    zip.transferTo(new BoundedOutputStream(content));
    return content.toByteArray();
  }

  /**
   * Validates a document against the schema of the format.
   *
   * @param document the document.
   *
   * @throws FileFormatException with {@link FormatError#UNSUPPORTED_VERSION} if the document declares a newer format
   *                             version, or {@link FormatError#NOT_A_PROJECT} if it is not valid.
   * @throws IOException if the schema cannot be read.
   */
  private static void validate(final byte[] document) throws IOException {
    final Validator validator = schema().newValidator();
    try {
      validator.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
      validator.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
      validator.validate(new StreamSource(new ByteArrayInputStream(document)));
    } catch (final SAXException e) {
      if (declaresNewerVersion(document)) {
        throw new FileFormatException(FormatError.UNSUPPORTED_VERSION, e);
      }
      throw new FileFormatException(FormatError.NOT_A_PROJECT, e);
    }
  }

  /**
   * Tells whether a document that is not valid declares a newer format version: its schema may have changed.
   *
   * @param document the document.
   *
   * @return {@code true} if its root is a project of a format version above the current one.
   */
  private static boolean declaresNewerVersion(final byte[] document) {
    try {
      final XmlNode root = XmlNode.read(new ByteArrayInputStream(document), MAX_ENTRY);
      return "project".equals(root.name())
             && root.attribute("formatVersion").map(String::strip).filter(text -> VERSION.matcher(text).matches())
                    .map(Integer::parseInt).filter(version -> version > FORMAT_VERSION).isPresent();
    } catch (IOException _) {
      return false;
    }
  }

  /**
   * Returns the schema of the format, with the external resources disabled.
   *
   * @return the schema.
   *
   * @throws IOException if the schema cannot be read.
   */
  private static Schema schema() throws IOException {
    final SchemaFactory factory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
    try {
      factory.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
      factory.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
      final URL resource = Objects.requireNonNull(ProjectFormat.class.getResource(SCHEMA), SCHEMA);
      return factory.newSchema(resource);
    } catch (final SAXException e) {
      throw new IOException("The schema of the format cannot be read.", e);
    }
  }

  /**
   * A stream that keeps the bytes written, and fails as soon as more than {@value #MAX_ENTRY} bytes are written.
   */
  private static final class BoundedOutputStream extends OutputStream {

    /** The stream receiving the bytes kept. */
    private final OutputStream out;
    /** The number of bytes written. */
    private long written;

    /**
     * Wraps a stream.
     *
     * @param out the stream receiving the bytes kept.
     */
    BoundedOutputStream(final OutputStream out) {
      this.out = out;
    }

    /**
     * Writes a byte, unless the limit is exceeded.
     *
     * @param value the byte.
     *
     * @throws IOException if the stream fails.
     */
    @Override
    public void write(final int value) throws IOException {
      write(new byte[] {(byte) value}, 0, 1);
    }

    /**
     * Writes bytes, unless the limit is exceeded.
     *
     * @param buffer the bytes.
     * @param offset the first byte written.
     * @param length the number of bytes written.
     *
     * @throws IOException if the stream fails, or the limit is exceeded.
     */
    @Override
    public void write(final byte[] buffer, final int offset, final int length) throws IOException {
      written += length;
      if (written > MAX_ENTRY) {
        throw new FileFormatException(FormatError.TOO_LARGE);
      }
      out.write(buffer, offset, length);
    }

  }

}
