package ch.heig.sipa.slyum.app;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.Optional;

/**
 * The file of the project of a window as the window last read or wrote it: its time of last change and its content,
 * so that a change of the file by another program is told apart from a program that only touches it.
 *
 * <p><b>Algorithm</b>: a check ({@link #check()}) compares the time of the file with the time known; only when it
 * differs is the file read, off the JavaFX Application Thread, and its content compared with the content known. The
 * window then asks {@link #changed(Change)}, which remembers the new time (so that a change is reported once) and
 * tells whether the content differs. A synchronisation of the cloud, an antivirus or a backup that rewrites the file
 * with the same content, or a save of the window still in progress when the window comes back in front, is thus not
 * taken for a change (alpha 2 feedback: a question after Alt+Tab).</p>
 *
 * <p>Preconditions: the content known is the exact bytes of the file read or written by the window, or {@code null}
 * when unknown, in which case any new time is a change.</p>
 *
 * <p>Not thread-safe: confined to the JavaFX Application Thread; the operation returned by {@link #check()} captures
 * the state known and runs on any thread.</p>
 */
final class KnownFile {

  // *******************************************************************************************************************
  // Inner types
  // *******************************************************************************************************************

  /**
   * The state of a file whose time changed.
   *
   * @param file the file.
   * @param stamp the time of its last change.
   * @param changed {@code true} if its content differs from the one known.
   */
  record Change(Path file, FileTime stamp, boolean changed) {
  }

  // *******************************************************************************************************************
  // Attributes
  // *******************************************************************************************************************

  /** The file, or {@code null} for a project never saved. */
  private Path file;
  /** The time of the last change of the file known, or {@code null}. */
  private FileTime stamp;
  /** The content of the file known, read-only, or {@code null} if unknown. */
  private ByteBuffer content;

  // *******************************************************************************************************************
  // Construction & Initialization
  // *******************************************************************************************************************

  /**
   * Creates a known file that follows no file yet.
   */
  KnownFile() {
    // Nothing known until reset or known.
  }

  // *******************************************************************************************************************
  // Methods
  // *******************************************************************************************************************

  /**
   * Starts following another file, whose content is not known.
   *
   * @param newFile the file, or {@code null} for a project never saved.
   */
  void reset(final Path newFile) {
    known(newFile, null);
  }

  /**
   * Starts following a file whose content was just read or written by the window.
   *
   * @param newFile the file, or {@code null}.
   * @param newContent its bytes, read-only, or {@code null} if unknown.
   */
  void known(final Path newFile, final ByteBuffer newContent) {
    file = newFile;
    stamp = stamp(newFile);
    content = newContent;
  }

  /**
   * Takes a content that the window wrote itself over the one it had read, without the user: it is known, unless the
   * window follows another file since, or the content replaced was not the one known, a change by another program that
   * is still to be reported.
   *
   * @param written the file written.
   * @param before the content replaced.
   * @param after the content written, read-only.
   */
  void rewritten(final Path written, final ByteBuffer before, final ByteBuffer after) {
    if (written.equals(file) && before.equals(content)) {
      known(written, after);
    }
  }

  /**
   * Returns the operation that reads the state of the file, to run in the background.
   *
   * @return the operation, whose result is the state of the file if its time changed, {@code null} otherwise or if it
   *     cannot be read; nothing for a project never saved.
   */
  Optional<Worker.Operation<Change>> check() {
    if (file == null) {
      return Optional.empty();
    }
    final Path checked = file;
    final FileTime known = stamp;
    final ByteBuffer bytes = content;
    return Optional.of(() -> read(checked, known, bytes));
  }

  /**
   * Takes the state of the file read by a check: remembers its time, so that a change is reported once.
   *
   * @param change the state read, or {@code null} if the time did not change.
   *
   * @return {@code true} if the content of the file followed changed; {@code false} if nothing changed, if only its
   *     time changed, if the change is known already or if the window follows another file since.
   */
  boolean changed(final Change change) {
    if (change == null || !change.file().equals(file) || change.stamp().equals(stamp)) {
      return false;
    }
    stamp = change.stamp();
    return change.changed();
  }

  /**
   * Returns the content of a file, read-only.
   *
   * @param path the file.
   *
   * @return its bytes.
   *
   * @throws IOException if the file cannot be read.
   */
  static ByteBuffer contentOf(final Path path) throws IOException {
    return of(Files.readAllBytes(path));
  }

  /**
   * Returns bytes as a content, read-only.
   *
   * @param bytes the bytes, not copied.
   *
   * @return the content, compared by its bytes.
   */
  static ByteBuffer of(final byte[] bytes) {
    return ByteBuffer.wrap(bytes).asReadOnlyBuffer();
  }

  /**
   * Reads the state of a file, off the JavaFX Application Thread.
   *
   * @param path the file.
   * @param known the time of its last change known, or {@code null}.
   * @param bytes its content known, or {@code null} if unknown.
   *
   * @return its state if its time changed, or {@code null} if it did not or if it cannot be read (deleted, moved).
   */
  private static Change read(final Path path, final FileTime known, final ByteBuffer bytes) {
    final FileTime now = stamp(path);
    if (now == null || now.equals(known)) {
      return null;
    }
    try {
      return new Change(path, now, !contentOf(path).equals(bytes));
    } catch (IOException _) {
      return null;
    }
  }

  /**
   * Returns the time of the last change of a file.
   *
   * @param path the file, or {@code null}.
   *
   * @return the time, or {@code null} without file or when it cannot be read (deleted, moved).
   */
  static FileTime stamp(final Path path) {
    if (path == null) {
      return null;
    }
    try {
      return Files.getLastModifiedTime(path);
    } catch (IOException _) {
      return null;
    }
  }

}
