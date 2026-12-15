package ch.heig.sipa.slyum.app;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link KnownFile}: a file is reported changed only when its content differs from the one known, once per
 * change.
 */
final class KnownFileTest {

  /** A time later than the one of a file just written, in milliseconds. */
  private static final long LATER = 10_000;

  /** The folder of the files. */
  @TempDir
  private Path folder;

  /**
   * Writes a text in a file.
   *
   * @param name the name of the file.
   * @param text the text.
   *
   * @return the file.
   *
   * @throws IOException if the file cannot be written.
   */
  private Path write(final String name, final String text) throws IOException {
    return Files.writeString(folder.resolve(name), text, StandardCharsets.UTF_8);
  }

  /**
   * Moves the time of the last change of a file later.
   *
   * @param file the file.
   *
   * @throws IOException if the time cannot be changed.
   */
  private static void touch(final Path file) throws IOException {
    Files.setLastModifiedTime(file, FileTime.fromMillis(Files.getLastModifiedTime(file).toMillis() + LATER));
  }

  /**
   * Runs the check of a known file.
   *
   * @param known the known file.
   *
   * @return the state read.
   *
   * @throws IOException never: the check reports a file that cannot be read as unchanged.
   */
  private static KnownFile.Change check(final KnownFile known) throws IOException {
    return known.check().orElseThrow().run();
  }

  /**
   * A file only touched, its content unchanged, is not a change; a new content is a change, reported once.
   *
   * @throws IOException if a file cannot be written.
   */
  @Test
  @DisplayName("External change: a file only touched is not changed; a new content is a change, reported once")
  void testTouchedAndChanged() throws IOException {
    final Path file = write("Known.slyum", "first");
    final KnownFile known = new KnownFile();
    known.known(file, KnownFile.contentOf(file));
    final KnownFile.Change same = check(known);
    touch(file);
    final KnownFile.Change touched = check(known);
    final boolean touchedChanged = known.changed(touched);
    write("Known.slyum", "second");
    touch(file);
    touch(file);
    final KnownFile.Change changed = check(known);
    final boolean reported = known.changed(changed);
    final boolean again = known.changed(changed);
    assertAll(
        () -> assertNull(same),
        () -> assertFalse(touchedChanged),
        () -> assertTrue(reported),
        () -> assertFalse(again),
        () -> assertNull(check(known)));
  }

  /**
   * Without content known, any new time is a change; a project never saved has nothing to check; a file deleted or
   * that cannot be read, or a state of a file no longer followed, changes nothing.
   *
   * @throws IOException if a file cannot be written.
   */
  @Test
  @DisplayName("External change: an unknown content changes with the time; no file, a deleted or another file do not")
  void testUnknownAndOthers() throws IOException {
    final Path file = write("Unknown.slyum", "content");
    final KnownFile known = new KnownFile();
    known.reset(null);
    final boolean nothing = known.check().isEmpty();
    known.reset(file);
    touch(file);
    final KnownFile.Change unknown = check(known);
    final Path other = write("Other.slyum", "other");
    known.reset(other);
    final boolean otherFile = known.changed(unknown);
    final boolean none = known.changed(null);
    Files.delete(other);
    final KnownFile.Change deleted = check(known);
    final Path folderFile = Files.createDirectory(folder.resolve("Folder.slyum"));
    known.reset(folderFile);
    touch(folderFile);
    assertAll(
        () -> assertNull(deleted),
        () -> assertNull(check(known), "a file that cannot be read"),
        () -> assertTrue(nothing),
        () -> assertTrue(unknown.changed()),
        () -> assertFalse(otherFile),
        () -> assertFalse(none),
        () -> assertNull(KnownFile.stamp(other)));
  }

  /**
   * A content written by the window over the content known is known; written over the content of another program, or
   * into a file no longer followed, it changes nothing to what is known.
   *
   * @throws IOException if a file cannot be written.
   */
  @Test
  @DisplayName("External change: a content rewritten by the window is known, unless it hides a change")
  void testRewritten() throws IOException {
    final Path file = write("Rewritten.slyum", "first");
    final ByteBuffer first = KnownFile.contentOf(file);
    final KnownFile known = new KnownFile();
    known.known(file, first);
    write("Rewritten.slyum", "second");
    touch(file);
    final ByteBuffer second = KnownFile.contentOf(file);
    known.rewritten(file, first, second);
    final KnownFile.Change own = check(known);
    write("Rewritten.slyum", "third");
    touch(file);
    touch(file);
    known.rewritten(file, first, KnownFile.contentOf(file));
    known.rewritten(folder.resolve("Other.slyum"), second, first);
    final KnownFile.Change hidden = check(known);
    assertAll(
        () -> assertNull(own),
        () -> assertTrue(hidden.changed()));
  }

}
