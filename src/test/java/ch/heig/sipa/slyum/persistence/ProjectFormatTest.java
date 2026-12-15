package ch.heig.sipa.slyum.persistence;

import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.DiagramType;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.uml.AssociationClass;
import ch.heig.sipa.slyum.model.uml.Dependency;
import ch.heig.sipa.slyum.model.uml.Interface;
import ch.heig.sipa.slyum.model.uml.InterfaceRealization;
import ch.heig.sipa.slyum.model.uml.UmlClass;
import ch.heig.sipa.slyum.model.uml.UmlModel;
import ch.heig.sipa.slyum.model.uml.Generalization;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.xml.sax.SAXException;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import javax.xml.stream.XMLStreamException;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Tests of {@link ProjectFormat}: the atomic save, the archive and its limits, the validation against the schema and
 * the format versions.
 */
final class ProjectFormatTest {

  /** A format version newer than the one of the application. */
  private static final String NEWER = String.valueOf(ProjectFormat.FORMAT_VERSION + 1);

  /** The size of the chunks of zeros written in an archive too large. */
  private static final int CHUNK = 1 << 20;
  /** The offset of the length of the name of an entry in a local header of ZIP. */
  private static final int NAME_LENGTH_OFFSET = 26;
  /** The offset of the length of the extra field of an entry in a local header of ZIP. */
  private static final int EXTRA_LENGTH_OFFSET = 28;
  /** The size of the fixed part of a local header of ZIP. */
  private static final int LOCAL_HEADER = 30;
  /** A first byte of deflated data of an invalid type of block. */
  private static final byte INVALID_BLOCK = (byte) 0xFF;
  /** A mask of the lowest byte. */
  private static final int BYTE_MASK = 0xFF;
  /** The number of bits of a byte. */
  private static final int BYTE_BITS = 8;
  /** The number of bytes written before a stream of the tests fails: after the local header. */
  private static final int FAILING_AFTER = 100;
  /** The length of a description that cannot be compressed much, so that the archive is written while writing it. */
  private static final int LONG_DESCRIPTION = 1 << 20;
  /** The first value of the chain of digests that gives the letters of the long description. */
  private static final String SEED = "Slyum";
  /** The algorithm of the chain of digests: its output is spread evenly, so that it cannot be compressed much. */
  private static final String DIGEST = "SHA-256";
  /** The number of letters of the alphabet. */
  private static final int LETTERS = 26;
  /** The permissions of a folder that cannot be written. */
  private static final Set<PosixFilePermission> READ_ONLY = Set.of(PosixFilePermission.OWNER_READ,
                                                                   PosixFilePermission.OWNER_EXECUTE);
  /** The permissions of a folder that can be written. */
  private static final Set<PosixFilePermission> WRITABLE = Set.of(PosixFilePermission.OWNER_READ,
                                                                  PosixFilePermission.OWNER_WRITE,
                                                                  PosixFilePermission.OWNER_EXECUTE);

  /**
   * Returns fixed lowercase letters that cannot be compressed much: each digest of a chain of SHA-256, starting from
   * {@link #SEED}, gives the letters of its bytes, each byte taken modulo the size of the alphabet.
   *
   * @param count the number of letters.
   *
   * @return the letters, always the same for a given number.
   */
  private static String letters(final int count) {
    final MessageDigest digest;
    try {
      digest = MessageDigest.getInstance(DIGEST);
    } catch (final NoSuchAlgorithmException e) {
      throw new IllegalStateException("Every Java platform supports SHA-256.", e);
    }
    final StringBuilder letters = new StringBuilder(count);
    byte[] block = SEED.getBytes(StandardCharsets.UTF_8);
    while (letters.length() < count) {
      block = digest.digest(block);
      for (int index = 0; index < block.length && letters.length() < count; index++) {
        letters.append((char) ('a' + Byte.toUnsignedInt(block[index]) % LETTERS));
      }
    }
    return letters.toString();
  }

  /**
   * Returns the error of an archive rejected.
   *
   * @param archive the bytes of the archive.
   *
   * @return the code of the error.
   */
  private static FormatError error(final byte[] archive) {
    return assertThrows(FileFormatException.class,
                        () -> ProjectFormat.read(new ByteArrayInputStream(archive))).getError();
  }

  /**
   * Returns the error of a document rejected.
   *
   * @param document the document, as the entry of an archive.
   *
   * @return the code of the error.
   *
   * @throws IOException if the archive cannot be written.
   */
  private static FormatError documentError(final String document) throws IOException {
    return error(Archives.zip(ProjectFormat.PROJECT_ENTRY, document));
  }

  /**
   * Writes a project into an archive in memory.
   *
   * @param project the project.
   *
   * @return the archive.
   *
   * @throws IOException if the project cannot be written.
   */
  private static byte[] bytes(final Project project) throws IOException {
    final ByteArrayOutputStream out = new ByteArrayOutputStream();
    ProjectFormat.write(project, out);
    return out.toByteArray();
  }

  /**
   * Returns the files of a folder.
   *
   * @param folder the folder.
   *
   * @return the names of its files.
   *
   * @throws IOException if the folder cannot be listed.
   */
  private static List<String> files(final Path folder) throws IOException {
    try (Stream<Path> listed = Files.list(folder)) {
      return listed.map(path -> path.getFileName().toString()).sorted().toList();
    }
  }

  /**
   * A project saved holds the single entry of the format, replaces the previous file, and leaves no temporary file.
   *
   * @param folder a temporary folder.
   *
   * @throws IOException if the file cannot be written or read.
   */
  @Test
  @DisplayName("Save: the file holds the single entry project.xml, replaces the previous one, no temporary file left")
  void testSave(@TempDir final Path folder) throws IOException {
    final Path file = folder.resolve("library." + ProjectFormat.EXTENSION);
    ProjectFormat.save(new Project("Old"), file);
    ProjectFormat.save(new Project("Library"), file);
    final List<String> entries;
    try (ZipInputStream zip = new ZipInputStream(Files.newInputStream(file))) {
      entries = Stream.iterate(zip.getNextEntry(), Objects::nonNull, entry -> next(zip))
                      .map(ZipEntry::getName).toList();
    }
    assertAll(
        () -> assertEquals(List.of(ProjectFormat.PROJECT_ENTRY), entries),
        () -> assertEquals("Library", ProjectFormat.open(file).getName()),
        () -> assertEquals(List.of(file.getFileName().toString()), files(folder)),
        () -> assertArrayEquals(bytes(new Project("Library")), Files.readAllBytes(file)));
  }

  /**
   * The type of each diagram is written, as the identifier of its type, and read back.
   *
   * @throws IOException if the project cannot be written or read.
   */
  @Test
  @DisplayName("Write: the type of each diagram is written as its identifier and read back")
  void testDiagramType() throws IOException {
    final Project project = new Project("Library");
    project.addDiagram(new Diagram("Domain", DiagramType.UML_CLASS));
    final byte[] archive = bytes(project);
    final String document;
    try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(archive))) {
      zip.getNextEntry();
      document = new String(zip.readAllBytes(), StandardCharsets.UTF_8);
    }
    assertAll(
        () -> assertTrue(document.contains("<diagram name=\"Domain\" type=\"uml.class\"")),
        () -> assertEquals(DiagramType.UML_CLASS,
                           ProjectFormat.read(new ByteArrayInputStream(archive)).getDiagrams().getFirst().getType()));
  }

  /**
   * An association class may be an end of an association that has its own association class, and of other relations:
   * each element is written after those it refers to, so that the project is read back whole.
   *
   * @throws IOException if the project cannot be written or read.
   */
  @Test
  @DisplayName("Write: a chain of association classes is written in an order the reader accepts, and read back")
  void testAssociationClassChain() throws IOException {
    final Project project = new Project("Library");
    final UmlModel model = project.getModel();
    final UmlClass reader = model.add(new UmlClass(model.nextId(), "Reader"));
    final UmlClass book = model.add(new UmlClass(model.nextId(), "Book"));
    final UmlClass desk = model.add(new UmlClass(model.nextId(), "Desk"));
    final AssociationClass loan = model.add(new AssociationClass(model.nextId(), "Loan", reader, book));
    final AssociationClass receipt = model.add(new AssociationClass(model.nextId(), "Receipt", loan, desk));
    model.add(new Generalization(model.nextId(), receipt, loan));
    final UmlModel read = ProjectFormat.read(new ByteArrayInputStream(bytes(project))).getModel();
    assertAll(
        () -> assertEquals(model.getElements().size(), read.getElements().size()),
        () -> assertInstanceOf(AssociationClass.class,
                               ((AssociationClass) read.find(receipt.getId()).orElseThrow()).getAssociation()
                                   .getFirst().getEndType()));
  }

  /**
   * The kinds of dependency and the realization of an interface are written in the format version 2, which has
   * neither, so that the reader gives them back: the keyword of the kind in the label, «realize» for a realization,
   * and the realization of an interface as the generalization of Slyum 5.x.
   *
   * @throws IOException if the project cannot be written or read.
   */
  @Test
  @DisplayName("Write: the kinds of dependency and the interface realizations are read back as written")
  void testDependencyKinds() throws IOException {
    final Project project = new Project("Library");
    final UmlModel model = project.getModel();
    final UmlClass reader = model.add(new UmlClass(model.nextId(), "Reader"));
    final Interface lending = model.add(new Interface(model.nextId(), "Lending"));
    final List<Dependency> dependencies = List.of(
        Dependency.of(model.nextId(), reader, lending, "«Call» borrow"),
        Dependency.of(model.nextId(), reader, lending, "«realize» plan"),
        Dependency.of(model.nextId(), reader, lending, "realize"),
        Dependency.of(model.nextId(), reader, lending, "friend"),
        Dependency.of(model.nextId(), reader, lending, "«substitute» copy"),
        new InterfaceRealization(model.nextId(), reader, lending));
    dependencies.forEach(model::add);
    final UmlModel read = ProjectFormat.read(new ByteArrayInputStream(bytes(project))).getModel();
    assertAll(dependencies.stream().map(written -> () -> {
      final Dependency again = read.find(written.getId(), Dependency.class).orElseThrow();
      assertEquals(written.getClass(), again.getClass());
      assertEquals(written.getLabel(), again.getLabel());
    }));
  }

  /**
   * Returns the next entry of an archive.
   *
   * @param zip the archive.
   *
   * @return the entry, or {@code null} at the end.
   */
  private static ZipEntry next(final ZipInputStream zip) {
    try {
      return zip.getNextEntry();
    } catch (final IOException e) {
      throw new IllegalStateException(e);
    }
  }

  /**
   * When the project cannot replace the target, the target is unchanged and the temporary file is deleted.
   *
   * @param folder a temporary folder.
   *
   * @throws IOException if the files of the test cannot be written.
   */
  @Test
  @DisplayName("Save: when the move fails, the target is unchanged and the temporary file deleted")
  void testFailedMove(@TempDir final Path folder) throws IOException {
    final Path target = Files.createDirectory(folder.resolve("target"));
    Files.writeString(target.resolve("kept.txt"), "kept");
    assertThrows(IOException.class, () -> ProjectFormat.save(new Project("Library"), target));
    assertAll(
        () -> assertEquals("kept", Files.readString(target.resolve("kept.txt"))),
        () -> assertEquals(List.of("target"), files(folder)));
  }

  /**
   * When the folder cannot be written, the previous file is unchanged.
   *
   * @param folder a temporary folder.
   *
   * @throws IOException if the files of the test cannot be written.
   */
  @Test
  @DisplayName("Save: in a folder that cannot be written, the previous file is unchanged")
  void testReadOnlyFolder(@TempDir final Path folder) throws IOException {
    assumeTrue(Files.getFileStore(folder).supportsFileAttributeView("posix"));
    final Path locked = Files.createDirectory(folder.resolve("locked"));
    final Path file = locked.resolve("library." + ProjectFormat.EXTENSION);
    ProjectFormat.save(new Project("Old"), file);
    final byte[] before = Files.readAllBytes(file);
    Files.setPosixFilePermissions(locked, READ_ONLY);
    try {
      assumeFalse(Files.isWritable(locked));
      assertThrows(IOException.class, () -> ProjectFormat.save(new Project("New"), file));
    } finally {
      Files.setPosixFilePermissions(locked, WRITABLE);
    }
    assertAll(
        () -> assertArrayEquals(before, Files.readAllBytes(file)),
        () -> assertEquals(List.of(file.getFileName().toString()), files(locked)));
  }

  /**
   * When the file system cannot move the file atomically (here, from an archive to the default file system), the file
   * is moved all the same, replacing the target.
   *
   * @param folder a temporary folder.
   *
   * @throws IOException if the files of the test cannot be written.
   */
  @Test
  @DisplayName("Save: without an atomic move, the file is moved all the same over the target")
  void testNonAtomicMove(@TempDir final Path folder) throws IOException {
    final Path target = Files.writeString(folder.resolve("target.txt"), "old");
    try (FileSystem archive = FileSystems.newFileSystem(folder.resolve("source.zip"), Map.of("create", "true"))) {
      final Path source = Files.writeString(archive.getPath("source.txt"), "new");
      ProjectFormat.move(source, target);
      assertFalse(Files.exists(source));
    }
    assertEquals("new", Files.readString(target));
  }

  /**
   * A schema that cannot be read gives an error of input-output.
   *
   * @param folder a temporary folder.
   *
   * @throws IOException if the file of the test cannot be written.
   */
  @Test
  @DisplayName("Schema: a schema that is not valid gives an input-output error")
  void testInvalidSchema(@TempDir final Path folder) throws IOException {
    final URL schema = Files.writeString(folder.resolve("broken.xsd"), "not a schema").toUri().toURL();
    assertInstanceOf(SAXException.class,
                     assertThrows(IOException.class, () -> ProjectFormat.schema(List.of(schema))).getCause());
  }

  /**
   * A stream that fails while the project is written gives an error of input-output.
   */
  @Test
  @DisplayName("Write: a stream failing while the document is written gives an input-output error")
  void testWriteFailure() {
    final Project project = new Project("Library");
    project.setDescription(letters(LONG_DESCRIPTION));
    final OutputStream failing = new OutputStream() {
      /** The number of bytes written. */
      private int written;

      /**
       * Accepts the first bytes, then fails.
       *
       * @param value the byte.
       *
       * @throws IOException after {@value #FAILING_AFTER} bytes.
       */
      @Override
      public void write(final int value) throws IOException {
        written++;
        if (written > FAILING_AFTER) {
          throw new IOException("The disk is full.");
        }
      }
    };
    final IOException error = assertThrows(IOException.class, () -> ProjectFormat.write(project, failing));
    assertInstanceOf(XMLStreamException.class, error.getCause());
  }

  /**
   * An archive holding another entry than project.xml is not a project: no path traversal.
   */
  @Test
  @DisplayName("Open: an archive with an unknown entry name is not a project (no path traversal)")
  void testUnknownEntry() {
    final String valid = Archives.project("", "");
    assertAll(
        () -> assertEquals(FormatError.NOT_A_PROJECT, error(Archives.zip("../project.xml", valid))),
        () -> assertEquals(FormatError.NOT_A_PROJECT, error(Archives.zip(ProjectFormat.PROJECT_ENTRY, valid,
                                                                         "image.png", "data"))));
  }

  /**
   * An archive holding project.xml twice is not a project.
   *
   * @throws IOException if the archive cannot be written.
   */
  @Test
  @DisplayName("Open: an archive holding project.xml twice is not a project")
  void testTwoEntries() throws IOException {
    final String valid = Archives.project("", "");
    final String twin = "project.xmz";
    final byte[] archive = Archives.zip(ProjectFormat.PROJECT_ENTRY, valid, twin, valid);
    final String text = new String(archive, StandardCharsets.ISO_8859_1).replace(twin, ProjectFormat.PROJECT_ENTRY);
    assertEquals(FormatError.NOT_A_PROJECT, error(text.getBytes(StandardCharsets.ISO_8859_1)));
  }

  /**
   * An archive without entry, or a file that is not an archive, is not a project.
   */
  @Test
  @DisplayName("Open: an archive without entry, or a file that is not a ZIP, is not a project")
  void testNoEntry() {
    assertAll(
        () -> assertEquals(FormatError.NOT_A_PROJECT, error(Archives.zip())),
        () -> assertEquals(FormatError.NOT_A_PROJECT, error("not a ZIP".getBytes(StandardCharsets.UTF_8))));
  }

  /**
   * An archive whose compressed data is damaged is not well formed.
   *
   * @throws IOException if the archive cannot be written.
   */
  @Test
  @DisplayName("Open: an archive whose compressed data is damaged is not well formed")
  void testDamaged() throws IOException {
    final byte[] archive = Archives.zip(ProjectFormat.PROJECT_ENTRY, Archives.project("", ""));
    final int data = LOCAL_HEADER + unsignedShort(archive, NAME_LENGTH_OFFSET)
                     + unsignedShort(archive, EXTRA_LENGTH_OFFSET);
    archive[data] = INVALID_BLOCK;
    assertEquals(FormatError.NOT_WELL_FORMED, error(archive));
  }

  /**
   * Reads an unsigned little-endian short.
   *
   * @param bytes the bytes.
   * @param offset the offset of the short.
   *
   * @return its value.
   */
  private static int unsignedShort(final byte[] bytes, final int offset) {
    return (bytes[offset] & BYTE_MASK) | (bytes[offset + 1] & BYTE_MASK) << BYTE_BITS;
  }

  /**
   * An entry larger than the limit once uncompressed is rejected as too large (a ZIP bomb of a few kilobytes).
   *
   * @throws IOException if the archive cannot be written.
   */
  @Test
  @DisplayName("Security: an entry larger than the limit once uncompressed is rejected (ZIP bomb)")
  void testTooLarge() throws IOException {
    final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
      zip.putNextEntry(new ZipEntry(ProjectFormat.PROJECT_ENTRY));
      final byte[] zeros = new byte[CHUNK];
      for (long written = 0; written <= ProjectFormat.MAX_ENTRY; written += CHUNK) {
        zip.write(zeros);
      }
    }
    assertEquals(FormatError.TOO_LARGE, error(bytes.toByteArray()));
  }

  /**
   * A document whose root is not a project of the namespace is not a project.
   */
  @Test
  @DisplayName("Open: a document whose root is not a project is not a project")
  void testWrongRoot() {
    assertAll(
        () -> assertEquals(FormatError.NOT_A_PROJECT,
                           documentError("<other xmlns=\"" + ProjectFormat.NAMESPACE + "\"/>")),
        () -> assertEquals(FormatError.NOT_A_PROJECT, documentError("<project formatVersion=\"1\" name=\"P\">"
                                                                    + Archives.DISPLAY + "<model/></project>")));
  }

  /**
   * A document of a newer format version, valid or not for this version, is rejected as unsupported.
   */
  @Test
  @DisplayName("Open: a document of a newer format version is rejected as unsupported")
  void testNewerVersion() {
    final String content = Archives.DISPLAY + "<model/>";
    assertAll(
        () -> assertEquals(FormatError.UNSUPPORTED_VERSION, documentError(Archives.document(NEWER, content))),
        () -> assertEquals(FormatError.UNSUPPORTED_VERSION,
                           documentError(Archives.document(" " + NEWER + " ", content))),
        () -> assertEquals(FormatError.UNSUPPORTED_VERSION,
                           documentError(Archives.document("10000000000", content))),
        () -> assertEquals(FormatError.UNSUPPORTED_VERSION,
                           documentError(Archives.document(NEWER, content + "<future/>"))));
  }

  /**
   * A document of the current format version written with a sign or leading zeros is read.
   *
   * @throws IOException if the document cannot be read.
   */
  @Test
  @DisplayName("Open: a format version written with a sign or leading zeros is read")
  void testVersionForm() throws IOException {
    try (InputStream in = Archives.archive(Archives.document("+0001", Archives.DISPLAY + "<model/>"))) {
      assertEquals("Library", ProjectFormat.read(in).getName());
    }
  }

  /**
   * A document that is not valid, without a newer format version, is not a project.
   */
  @Test
  @DisplayName("Open: a document that is not valid, and not of a newer version, is not a project")
  void testInvalid() {
    final String invalid = Archives.DISPLAY + "<model/><unknown/>";
    assertAll(
        () -> assertEquals(FormatError.NOT_A_PROJECT, documentError(Archives.document("1", invalid))),
        () -> assertEquals(FormatError.NOT_A_PROJECT, documentError(Archives.document("x", invalid))),
        () -> assertEquals(FormatError.NOT_A_PROJECT, documentError("<project xmlns=\"" + ProjectFormat.NAMESPACE
                                                                    + "\" name=\"P\">" + invalid + "</project>")),
        () -> assertEquals(FormatError.NOT_A_PROJECT, documentError("<project formatVersion=\"" + NEWER + "\">")));
  }

  /**
   * The external entities and the DTDs of the document are never read (XXE).
   */
  @Test
  @DisplayName("Security: the DTDs and external entities of project.xml are never read (XXE)")
  void testXxe() {
    final String document = "<?xml version=\"1.0\"?><!DOCTYPE project [<!ENTITY secret SYSTEM"
                            + " \"file:///etc/passwd\">]>" + Archives.document("1", Archives.DISPLAY
                                                                                    + "<model/>&secret;")
                                                                     .replaceFirst("<\\?xml[^>]*>", "");
    assertThrows(FileFormatException.class,
                 () -> ProjectFormat.read(new ByteArrayInputStream(Archives.zip(ProjectFormat.PROJECT_ENTRY,
                                                                                document))));
  }

}
