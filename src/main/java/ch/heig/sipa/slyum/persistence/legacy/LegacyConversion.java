package ch.heig.sipa.slyum.persistence.legacy;

import ch.heig.sipa.slyum.persistence.ProjectFormat;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * The conversion of the files of Slyum 5.x into the project format (AGENTS.md §1, decided by the maintainer on
 * 2026-11-29): before anything is written, a copy of the original file is made; the original itself is never modified
 * nor deleted.
 *
 * <p><b>Copy</b> ({@link #backup(Path)}): {@code <name>.sly} is copied as {@code <name> (Slyum 5).sly} next to it, or
 * {@code <name> (Slyum 5) 2.sly}… if that name is taken; when its folder cannot be written, the copy goes to the folder
 * of the backups of the application.</p>
 *
 * <p><b>Folder</b> ({@link #convertFolder(Path, String)}): every {@code .sly} file of a folder (not of its subfolders,
 * nor the copies made by an earlier conversion) is copied, imported and saved as
 * {@code <name>.<extension of the project format>} next to it, unless that file exists; the result of each
 * file is reported, a failure not stopping the others.</p>
 *
 * <p>Stateless apart from its folder of backups, safe for concurrent use on different files.</p>
 */
public final class LegacyConversion {

  /** The extension of the files of Slyum 5.x. */
  public static final String LEGACY_EXTENSION = "sly";
  /** The suffix of the name of the copy of an original file. */
  private static final String BACKUP_SUFFIX = " (Slyum 5)";
  /** The end of the base name of a copy made by {@link #backup(Path)}: the suffix, then its number if not the first. */
  private static final Pattern BACKUP_NAME = Pattern.compile(Pattern.quote(BACKUP_SUFFIX) + "( [0-9]+)?$");

  /** The folder of the copies when the folder of an original cannot be written. */
  private final Path backups;

  /**
   * The result of the conversion of a file of a folder.
   *
   * @param source the file of Slyum 5.x.
   * @param target the project written, or {@code null} if the file is not converted.
   * @param backup the copy of the original, or {@code null} if none was made.
   * @param notices the corrections of the import.
   * @param error the reason of the failure, or {@code null} if the file is converted or skipped.
   * @param skipped {@code true} if the project file already exists: the file is not converted again.
   */
  public record Outcome(Path source, Path target, Path backup, List<Notice> notices, Exception error,
                        boolean skipped) {

    /**
     * Copies the corrections.
     *
     * @param source the file.
     * @param target the project, or {@code null}.
     * @param backup the copy, or {@code null}.
     * @param notices the corrections.
     * @param error the failure, or {@code null}.
     * @param skipped {@code true} if skipped.
     */
    public Outcome {
      Objects.requireNonNull(source, "source");
      notices = List.copyOf(notices);
    }

  }

  /**
   * Creates the conversion.
   *
   * @param backups the folder of the copies when the folder of an original cannot be written.
   */
  public LegacyConversion(final Path backups) {
    this.backups = Objects.requireNonNull(backups, "backups");
  }

  /**
   * Tells whether a file is a file of Slyum 5.x, by its extension.
   *
   * @param file the file.
   *
   * @return {@code true} for a name ending with {@code .sly}, whatever its case.
   */
  public static boolean isLegacy(final Path file) {
    final Path name = file.getFileName();
    return name != null && name.toString().toLowerCase(Locale.ROOT).endsWith("." + LEGACY_EXTENSION);
  }

  /**
   * Returns the name of the project file proposed for a file of Slyum 5.x.
   *
   * @param legacy the file of Slyum 5.x.
   *
   * @return the file of the same name with the extension of the project format, in the same folder.
   */
  public static Path projectFileOf(final Path legacy) {
    return legacy.resolveSibling(baseName(legacy) + "." + ProjectFormat.EXTENSION);
  }

  /**
   * Returns the name of a file without its extension.
   *
   * @param file the file.
   *
   * @return its name, without the part after the last dot.
   */
  private static String baseName(final Path file) {
    final String name = file.getFileName().toString();
    final int dot = name.lastIndexOf('.');
    return dot > 0 ? name.substring(0, dot) : name;
  }

  /**
   * Tells whether a file is a copy made by {@link #backup(Path)}, by its name: {@code <name> (Slyum 5).sly} or
   * {@code <name> (Slyum 5) <number>.sly}.
   *
   * @param file the file.
   *
   * @return {@code true} for the name of a copy.
   */
  private static boolean isBackup(final Path file) {
    return BACKUP_NAME.matcher(baseName(file)).find();
  }

  /**
   * Copies an original file before its conversion.
   *
   * @param legacy the file of Slyum 5.x.
   *
   * @return the copy, next to the original or in the folder of the backups.
   *
   * @throws IOException if no copy can be made: the conversion must then not go on.
   */
  public Path backup(final Path legacy) throws IOException {
    try {
      return copy(legacy, legacy.toAbsolutePath().getParent());
    } catch (IOException _) {
      Files.createDirectories(backups);
      return copy(legacy, backups);
    }
  }

  /**
   * Copies a file into a folder under a name that is free: {@code <name> (Slyum 5).sly}, then
   * {@code <name> (Slyum 5) 2.sly}…
   *
   * @param legacy the file.
   * @param folder the folder.
   *
   * @return the copy.
   *
   * @throws IOException if the folder cannot be written.
   */
  private static Path copy(final Path legacy, final Path folder) throws IOException {
    final String base = baseName(legacy) + BACKUP_SUFFIX;
    for (int number = 1; ; number++) {
      final String suffix = (number == 1) ? "" : (" " + number);
      final Path target = folder.resolve(base + suffix + "." + LEGACY_EXTENSION);
      try {
        return Files.copy(legacy, target);
      } catch (FileAlreadyExistsException _) {
        // The name is taken: the next number is tried.
      }
    }
  }

  /**
   * Converts every file of Slyum 5.x of a folder.
   *
   * @param folder the folder.
   * @param defaultDiagramName the name of a diagram when a file does not name it, in the language of the user.
   *
   * @return the result of each file, in the order of their names.
   *
   * @throws IOException if the folder cannot be listed.
   */
  public List<Outcome> convertFolder(final Path folder, final String defaultDiagramName) throws IOException {
    final List<Path> files;
    try (Stream<Path> listed = Files.list(folder)) {
      files = listed.filter(Files::isRegularFile).filter(LegacyConversion::isLegacy)
                    .filter(file -> !isBackup(file)).sorted().toList();
    }
    final List<Outcome> outcomes = new ArrayList<>();
    for (final Path file : files) {
      outcomes.add(convert(file, defaultDiagramName));
    }
    return outcomes;
  }

  /**
   * Converts a file of Slyum 5.x into a project file next to it.
   *
   * @param file the file.
   * @param defaultDiagramName the name of a diagram when the file does not name it.
   *
   * @return the result.
   */
  Outcome convert(final Path file, final String defaultDiagramName) {
    final Path target = projectFileOf(file);
    if (Files.exists(target)) {
      return new Outcome(file, null, null, List.of(), null, true);
    }
    Path copy = null;
    try {
      final SlyImporter.Result result = SlyImporter.read(file, defaultDiagramName);
      copy = backup(file);
      ProjectFormat.save(result.project(), target);
      return new Outcome(file, target, copy, result.notices(), null, false);
    } catch (final IOException | RuntimeException e) {
      return new Outcome(file, null, copy, List.of(), e, false);
    }
  }

}
