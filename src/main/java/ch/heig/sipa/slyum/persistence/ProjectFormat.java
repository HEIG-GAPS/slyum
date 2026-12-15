package ch.heig.sipa.slyum.persistence;

import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.persistence.legacy.Notice;
import org.xml.sax.SAXException;

import java.io.ByteArrayInputStream;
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
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import javax.xml.XMLConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.transform.stream.StreamSource;
import javax.xml.transform.Source;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;

/**
 * The project format of Slyum 6 (AGENTS.md §5): a ZIP archive holding {@value #PROJECT_ENTRY}, an XML document of the
 * namespace {@value #NAMESPACE} described by {@code project.xsd}, its UML models in the namespace
 * {@value #UML_NAMESPACE} described by {@code uml.xsd}, at the format version {@value #FORMAT_VERSION}
 * (doc/uml-class-diagram-plan.md, §2).
 *
 * <p><b>Saving</b> ({@link #save(Project, Path)}): the project is written into a temporary file of the same folder,
 * then moved over the target (atomically when the file system allows it), so that a failure never damages the file
 * saved before.</p>
 *
 * <p><b>Opening</b> ({@link #open(Path)}): the archive must hold the entry {@value #PROJECT_ENTRY} only, of at most
 * {@value #MAX_ENTRY} bytes uncompressed (no other name, so no path traversal); its document is validated against the
 * schema of its version, with the external entities, DTDs and schemas disabled (XXE), then read: a document of the
 * current version by {@link ProjectReader}, a document of the versions 1 and 2, written by the alphas, by
 * {@link LegacyProjectReader} against {@code project-2.xsd}. A document of a newer format version is rejected
 * ({@link FormatError#UNSUPPORTED_VERSION}).</p>
 *
 * <p>Stateless, safe for concurrent use.</p>
 */
@SuppressWarnings("java:S1162")
public final class ProjectFormat {

  /** The extension of the project files, fixed by the maintainer (2026-11-30). */
  public static final String EXTENSION = "slyum";
  /**
   * The current format version: 3 since the model of UML 2.5.1 and the several models of a project (beta.2); 2 since
   * the notes are shared by the diagrams (issue #116 of GitHub), each one with its identifier; 1 written by
   * 6.0.0-alpha.1 to alpha.3.
   */
  public static final int FORMAT_VERSION = 3;
  /** The last format version read by {@link LegacyProjectReader}, written by the alphas. */
  public static final int LEGACY_VERSION = 2;
  /** The format version from which every note has an identifier. */
  public static final int NOTE_IDS = 2;
  /** The namespace of {@value #PROJECT_ENTRY}. */
  public static final String NAMESPACE = "urn:ch.heig.sipa.slyum:project";
  /** The namespace of the UML models. */
  public static final String UML_NAMESPACE = "urn:ch.heig.sipa.slyum:uml";
  /** The name of the main entry of the archive. */
  public static final String PROJECT_ENTRY = "project.xml";
  /** The number of years between 1970 and 1980, the first year of the DOS time of ZIP. */
  private static final int DOS_EPOCH_OFFSET = 10;
  /** The largest uncompressed entry accepted, in bytes (64 MiB). */
  public static final long MAX_ENTRY = 64L << 20;
  /** The form of a format version read as an {@code int}: at most nine decimal digits. */
  private static final Pattern VERSION = Pattern.compile("\\d{1,9}");
  /** The form of a format version: a number, possibly with a sign and leading zeros. */
  private static final Pattern NUMBER = Pattern.compile("\\+?\\d+");
  /** The sign and the leading zeros of a format version. */
  private static final Pattern LEADING = Pattern.compile("^\\+?0*");

  /**
   * A project read, with its format version and the changes made to convert it from an older version.
   *
   * @param project the project.
   * @param formatVersion the format version of the file, {@link #FORMAT_VERSION} or an older one.
   * @param notices the changes of the conversion of an older version, in order; none for the current version.
   */
  public record Loaded(Project project, int formatVersion, List<Notice> notices) {

    /**
     * Checks the values and copies the notices.
     *
     * @param project the project.
     * @param formatVersion the format version.
     * @param notices the changes.
     *
     * @throws NullPointerException if the project or the notices are {@code null}.
     */
    public Loaded {
      Objects.requireNonNull(project, "project");
      notices = List.copyOf(notices);
    }

    /**
     * Tells whether the file is of an older format version, converted when it was read: saving it writes the current
     * version, which the versions of Slyum that wrote it cannot open.
     *
     * @return {@code true} for a format version older than {@link #FORMAT_VERSION}.
     */
    public boolean converted() {
      return formatVersion < FORMAT_VERSION;
    }

  }

  /** The date of the entry, fixed so that a project is always written as the same bytes (0, the start of 1980 in
   *  the DOS time of ZIP). */
  private static final FileTime ENTRY_TIME = FileTime.fromMillis(LocalDateTime.of(LocalDate.EPOCH.plusYears(
      DOS_EPOCH_OFFSET), LocalTime.MIDNIGHT).toInstant(ZoneOffset.UTC).toEpochMilli());
  /** The resources of the schemas of the current version, the imported one first. */
  private static final List<String> SCHEMAS = List.of("uml.xsd", "project.xsd");
  /** The resource of the schema of the versions 1 and 2. */
  private static final List<String> LEGACY_SCHEMA = List.of("project-2.xsd");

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
  static void move(final Path source, final Path target) throws IOException {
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
    return load(file).project();
  }

  /**
   * Opens a project file, with its format version and the changes made to convert it.
   *
   * @param file the file.
   *
   * @return the project, its format version and the corrections of its conversion.
   *
   * @throws FileFormatException if the file is not a project of Slyum, is too large, or of a newer format version.
   * @throws IOException if the file cannot be read.
   */
  public static Loaded load(final Path file) throws IOException {
    try (InputStream in = Files.newInputStream(file)) {
      return load(in);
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
    return load(in).project();
  }

  /**
   * Reads a project from an archive, with its format version and the changes made to convert it: a document of the
   * format version 1 or 2 is converted to UML 2.5.1 ({@link LegacyProjectReader}), its changes listed.
   *
   * @param in the archive; it is not closed.
   *
   * @return the project, its format version and the corrections of its conversion, none for the current version.
   *
   * @throws FileFormatException if the archive is not a project of Slyum, is too large, or of a newer format version.
   * @throws IOException if the archive cannot be read.
   */
  public static Loaded load(final InputStream in) throws IOException {
    final byte[] document = entry(in);
    final XmlNode root = root(document);
    final int version = version(root);
    if (version > FORMAT_VERSION) {
      throw new FileFormatException(FormatError.UNSUPPORTED_VERSION);
    }
    if (version > 0 && version <= LEGACY_VERSION) {
      validate(document, LEGACY_SCHEMA);
      return LegacyProjectReader.read(root);
    }
    validate(document, SCHEMAS);
    return new Loaded(ProjectReader.read(root), version, List.of());
  }

  /**
   * Parses the document, before its validation; a document that is not well formed is not a project.
   *
   * @param document the document.
   *
   * @return its root element.
   *
   * @throws FileFormatException with {@link FormatError#NOT_A_PROJECT} if the document is not well formed, with
   *                             {@link FormatError#TOO_LARGE} if it is too large.
   * @throws IOException if the document cannot be read.
   */
  private static XmlNode root(final byte[] document) throws IOException {
    try {
      return XmlNode.read(new ByteArrayInputStream(document), MAX_ENTRY);
    } catch (final FileFormatException e) {
      if (e.getError() == FormatError.TOO_LARGE) {
        throw e;
      }
      throw new FileFormatException(FormatError.NOT_A_PROJECT, e);
    }
  }

  /**
   * Reads the format version of a document, before its validation, to choose its schema and its reader.
   *
   * @param root the root element.
   *
   * @return the version, written with or without sign and leading zeros; {@link Integer#MAX_VALUE} for a version too
   *         long to be read, newer than any; 0 for a document that is not a project or whose version is not a number,
   *         which the schema of the current version rejects.
   */
  static int version(final XmlNode root) {
    final String text = root.attribute("formatVersion").map(String::strip).orElse("");
    if (!"project".equals(root.name()) || !NUMBER.matcher(text).matches()) {
      return 0;
    }
    final String digits = LEADING.matcher(text).replaceFirst("");
    if (digits.isEmpty()) {
      return 0;
    }
    return VERSION.matcher(digits).matches() ? Integer.parseInt(digits) : Integer.MAX_VALUE;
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
   * Reads the current entry of an archive, at most {@value #MAX_ENTRY} bytes: one byte more is read, at most, to
   * tell whether the entry is larger than the limit.
   *
   * @param zip the archive, positioned at the entry.
   *
   * @return the content of the entry.
   *
   * @throws FileFormatException with {@link FormatError#TOO_LARGE} if the entry is larger than the limit.
   * @throws IOException if the entry cannot be read.
   */
  private static byte[] readBounded(final InputStream zip) throws IOException {
    final byte[] content = zip.readNBytes(Math.toIntExact(MAX_ENTRY) + 1);
    if (content.length > MAX_ENTRY) {
      throw new FileFormatException(FormatError.TOO_LARGE);
    }
    return content;
  }

  /**
   * Validates a document against the schemas of its format version.
   *
   * @param document the document.
   * @param schemas the resources of the schemas, an imported one before the one importing it.
   *
   * @throws FileFormatException with {@link FormatError#NOT_A_PROJECT} if the document is not valid.
   * @throws IOException if a schema cannot be read.
   */
  private static void validate(final byte[] document, final List<String> schemas) throws IOException {
    final List<URL> resources = schemas.stream().map(name -> Objects.requireNonNull(
        ProjectFormat.class.getResource(name), name)).toList();
    final Validator validator = schema(resources).newValidator();
    try {
      validator.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
      validator.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
      validator.validate(new StreamSource(new ByteArrayInputStream(document)));
    } catch (final SAXException e) {
      throw new FileFormatException(FormatError.NOT_A_PROJECT, e);
    }
  }

  /**
   * Reads schemas, with the external resources disabled: an imported schema is given before the one that imports it,
   * which names its namespace without location, so that no schema is read from an external location.
   *
   * @param resources the schemas.
   *
   * @return the schema.
   *
   * @throws IOException if a schema cannot be read or is not a valid schema.
   */
  static Schema schema(final List<URL> resources) throws IOException {
    final SchemaFactory factory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
    try {
      factory.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
      factory.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
      return factory.newSchema(resources.stream().map(resource -> new StreamSource(resource.toExternalForm()))
                                        .toArray(Source[]::new));
    } catch (final SAXException e) {
      throw new IOException("The schema of the format cannot be read.", e);
    }
  }

}
