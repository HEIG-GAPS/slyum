package ch.heig.sipa.slyum.persistence.legacy;

import ch.heig.sipa.slyum.persistence.ProjectFormat;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFileAttributeView;
import java.nio.file.attribute.PosixFilePermission;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Tests of {@link LegacyConversion}: the names of the files, the copy of an original before its conversion, next to
 * it or in the folder of the backups, and the conversion of a folder. Every file is written in a temporary folder,
 * from a fictitious diagram of the resources of the tests.
 */
final class LegacyConversionTest {

  /** The name given to a diagram not named by its file. */
  private static final String DEFAULT_DIAGRAM = "Diagram";
  /** A file of the resources, written by a released version. */
  private static final String FIXTURE = "2013-07-23_diagram-all-elements_198e647.sly";
  /** The permissions of a folder that cannot be written: read and list by its owner only. */
  private static final Set<PosixFilePermission> READ_ONLY = Set.of(PosixFilePermission.OWNER_READ,
                                                                  PosixFilePermission.OWNER_EXECUTE);
  /** The permissions of a folder that can be written: by its owner only. */
  private static final Set<PosixFilePermission> WRITABLE = Set.of(PosixFilePermission.OWNER_READ,
                                                                  PosixFilePermission.OWNER_WRITE,
                                                                  PosixFilePermission.OWNER_EXECUTE);

  /**
   * Copies the file of the resources into a folder.
   *
   * @param folder the folder.
   * @param name the name of the copy.
   *
   * @return the copy.
   *
   * @throws IOException if the file cannot be copied.
   */
  private static Path fixture(final Path folder, final String name) throws IOException {
    try (InputStream in = Objects.requireNonNull(LegacyConversionTest.class.getResourceAsStream(FIXTURE), FIXTURE)) {
      final Path file = folder.resolve(name);
      Files.copy(in, file);
      return file;
    }
  }

  /**
   * Returns the names of the files of a folder.
   *
   * @param folder the folder.
   *
   * @return the names, sorted.
   *
   * @throws IOException if the folder cannot be listed.
   */
  private static List<String> files(final Path folder) throws IOException {
    try (Stream<Path> listed = Files.list(folder)) {
      return listed.map(path -> path.getFileName().toString()).sorted().toList();
    }
  }

  /**
   * Makes a folder read-only, and skips the test where that cannot be done (a system without POSIX permissions, or a
   * user writing everywhere, such as root).
   *
   * @param folder the folder.
   *
   * @throws IOException if the permissions cannot be changed.
   */
  private static void readOnly(final Path folder) throws IOException {
    assumeTrue(Files.getFileAttributeView(folder, PosixFileAttributeView.class) != null, "POSIX permissions");
    Files.setPosixFilePermissions(folder, READ_ONLY);
    final boolean writable = Files.isWritable(folder);
    if (writable) {
      Files.setPosixFilePermissions(folder, WRITABLE);
    }
    assumeFalse(writable, "a read-only folder");
  }

  /**
   * A file of Slyum 5.x is recognized by its extension, whatever its case.
   *
   * @param folder a temporary folder.
   */
  @Test
  @DisplayName("Conversion: a file of Slyum 5.x is recognized by its extension .sly, whatever its case")
  void testIsLegacy(@TempDir final Path folder) {
    assertAll(() -> assertTrue(LegacyConversion.isLegacy(Path.of("diagram.sly"))),
              () -> assertTrue(LegacyConversion.isLegacy(Path.of("DIAGRAM.SLY"))),
              () -> assertFalse(LegacyConversion.isLegacy(Path.of("diagram.slyum"))),
              () -> assertFalse(LegacyConversion.isLegacy(Path.of("sly"))),
              () -> assertFalse(LegacyConversion.isLegacy(folder.getRoot())));
  }

  /**
   * The project file takes the name of the file of Slyum 5.x, in its folder.
   */
  @Test
  @DisplayName("Conversion: the project file has the name of the .sly file and the extension of the project format")
  void testProjectFileOf() {
    final Path folder = Path.of("folder");
    final String extension = "." + ProjectFormat.EXTENSION;
    assertAll(() -> assertEquals(folder.resolve("a.b" + extension),
                                 LegacyConversion.projectFileOf(folder.resolve("a.b.sly"))),
              () -> assertEquals(folder.resolve(".sly" + extension),
                                 LegacyConversion.projectFileOf(folder.resolve(".sly"))),
              () -> assertEquals(folder.resolve("name" + extension),
                                 LegacyConversion.projectFileOf(folder.resolve("name"))));
  }

  /**
   * The copy goes next to the original, under a free name, the original unchanged.
   *
   * @param folder a temporary folder.
   *
   * @throws IOException if a file cannot be written.
   */
  @Test
  @DisplayName("Conversion: the original is copied next to it as <name> (Slyum 5).sly, then <name> (Slyum 5) 2.sly")
  void testBackup(@TempDir final Path folder) throws IOException {
    final Path original = fixture(folder, "model.sly");
    final byte[] content = Files.readAllBytes(original);
    final LegacyConversion conversion = new LegacyConversion(folder.resolve("backups"));
    final Path first = conversion.backup(original);
    final Path second = conversion.backup(original);
    assertAll(() -> assertEquals(folder.resolve("model (Slyum 5).sly"), first),
              () -> assertEquals(folder.resolve("model (Slyum 5) 2.sly"), second),
              () -> assertArrayEquals(content, Files.readAllBytes(first)),
              () -> assertArrayEquals(content, Files.readAllBytes(second)),
              () -> assertArrayEquals(content, Files.readAllBytes(original)),
              () -> assertEquals(List.of("model (Slyum 5) 2.sly", "model (Slyum 5).sly", "model.sly"),
                                 files(folder)));
  }

  /**
   * The copy goes to the folder of the backups, created, when the folder of the original cannot be written.
   *
   * @param folder a temporary folder.
   *
   * @throws IOException if a file cannot be written.
   */
  @Test
  @DisplayName("Conversion: the original is copied into the backups when its folder is not writable")
  void testBackupReadOnly(@TempDir final Path folder) throws IOException {
    final Path source = Files.createDirectory(folder.resolve("source"));
    final Path original = fixture(source, "model.sly");
    final Path backups = folder.resolve("data").resolve("backups");
    readOnly(source);
    try {
      final Path copy = new LegacyConversion(backups).backup(original);
      assertAll(() -> assertEquals(backups.resolve("model (Slyum 5).sly"), copy),
                () -> assertArrayEquals(Files.readAllBytes(original), Files.readAllBytes(copy)),
                () -> assertEquals(List.of("model.sly"), files(source)));
    } finally {
      Files.setPosixFilePermissions(source, WRITABLE);
    }
  }

  /**
   * Without any copy possible, the backup fails.
   *
   * @param folder a temporary folder.
   */
  @Test
  @DisplayName("Conversion: a file that cannot be copied is reported by an exception")
  void testBackupMissing(@TempDir final Path folder) {
    final LegacyConversion conversion = new LegacyConversion(folder.resolve("backups"));
    assertThrows(IOException.class, () -> conversion.backup(folder.resolve("missing.sly")));
  }

  /**
   * Every file of a folder is converted, skipped or reported as failed, in the order of the names, the files that are
   * not originals being ignored.
   *
   * @param folder a temporary folder.
   *
   * @throws IOException if a file cannot be written.
   */
  @Test
  @DisplayName("Conversion: a folder is converted file by file, a failure not stopping the others")
  void testConvertFolder(@TempDir final Path folder) throws IOException {
    final Path converted = fixture(folder, "a.sly");
    final Path invalid = Files.writeString(folder.resolve("b.sly"), "not xml", StandardCharsets.UTF_8);
    final Path skipped = fixture(folder, "c.SLY");
    Files.writeString(folder.resolve("c." + ProjectFormat.EXTENSION), "existing", StandardCharsets.UTF_8);
    fixture(folder, "d (Slyum 5).sly");
    fixture(folder, "d (Slyum 5) 2.sly");
    fixture(folder, "e.txt");
    Files.createDirectory(folder.resolve("f.sly"));
    final List<LegacyConversion.Outcome> outcomes = new LegacyConversion(folder.resolve("backups"))
        .convertFolder(folder, DEFAULT_DIAGRAM);
    assertEquals(List.of(converted, invalid, skipped), outcomes.stream().map(LegacyConversion.Outcome::source)
                                                               .toList());
    final LegacyConversion.Outcome first = outcomes.get(0);
    final LegacyConversion.Outcome second = outcomes.get(1);
    final LegacyConversion.Outcome third = outcomes.get(2);
    assertAll(() -> assertEquals(folder.resolve("a." + ProjectFormat.EXTENSION), first.target()),
              () -> assertEquals(folder.resolve("a (Slyum 5).sly"), first.backup()),
              () -> assertNull(first.error()),
              () -> assertFalse(first.skipped()),
              () -> assertFalse(ProjectFormat.open(first.target()).getDiagrams().isEmpty()),
              () -> assertNull(second.target()),
              () -> assertNull(second.backup()),
              () -> assertNotNull(second.error()),
              () -> assertFalse(second.skipped()),
              () -> assertNull(third.target()),
              () -> assertNull(third.backup()),
              () -> assertNull(third.error()),
              () -> assertTrue(third.skipped()),
              () -> assertEquals("existing", Files.readString(folder.resolve("c." + ProjectFormat.EXTENSION))),
              () -> assertFalse(Files.exists(folder.resolve("b (Slyum 5).sly"))),
              () -> assertFalse(Files.exists(folder.resolve("d (Slyum 5) 2." + ProjectFormat.EXTENSION))));
  }

  /**
   * A project that cannot be written is reported with the copy already made in the backups.
   *
   * @param folder a temporary folder.
   *
   * @throws IOException if a file cannot be written.
   */
  @Test
  @DisplayName("Conversion: a project that cannot be written is reported, the copy of the original kept")
  void testConvertReadOnly(@TempDir final Path folder) throws IOException {
    final Path source = Files.createDirectory(folder.resolve("source"));
    final Path original = fixture(source, "model.sly");
    final Path backups = folder.resolve("backups");
    readOnly(source);
    try {
      final List<LegacyConversion.Outcome> outcomes = new LegacyConversion(backups).convertFolder(source,
                                                                                                  DEFAULT_DIAGRAM);
      final LegacyConversion.Outcome outcome = outcomes.getFirst();
      assertAll(() -> assertEquals(1, outcomes.size()),
                () -> assertEquals(original, outcome.source()),
                () -> assertNull(outcome.target()),
                () -> assertEquals(backups.resolve("model (Slyum 5).sly"), outcome.backup()),
                () -> assertInstanceOf(IOException.class, outcome.error()),
                () -> assertTrue(outcome.notices().isEmpty()),
                () -> assertEquals(List.of("model.sly"), files(source)));
    } finally {
      Files.setPosixFilePermissions(source, WRITABLE);
    }
  }

  /**
   * A folder that cannot be listed is reported by an exception.
   *
   * @param folder a temporary folder.
   */
  @Test
  @DisplayName("Conversion: a missing folder is reported by an exception")
  void testConvertMissingFolder(@TempDir final Path folder) {
    final LegacyConversion conversion = new LegacyConversion(folder.resolve("backups"));
    assertThrows(IOException.class, () -> conversion.convertFolder(folder.resolve("missing"), DEFAULT_DIAGRAM));
  }

  /**
   * The source of an outcome and the folder of the backups are required, the corrections copied.
   *
   * @param folder a temporary folder.
   */
  @Test
  @DisplayName("Conversion: the folder of the backups and the source of an outcome cannot be null")
  void testNull(@TempDir final Path folder) {
    final List<Notice> none = List.of();
    final LegacyConversion.Outcome outcome = new LegacyConversion.Outcome(folder, null, null, none, null, true);
    final List<Notice> notices = outcome.notices();
    assertAll(() -> assertThrows(NullPointerException.class, () -> new LegacyConversion(null)),
              () -> assertThrows(NullPointerException.class,
                                 () -> new LegacyConversion.Outcome(null, null, null, none, null, true)),
              () -> assertThrows(UnsupportedOperationException.class, notices::clear));
  }

}
