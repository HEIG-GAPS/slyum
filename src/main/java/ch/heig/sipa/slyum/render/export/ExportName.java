package ch.heig.sipa.slyum.render.export;

import java.util.ArrayList;
import java.util.List;

/**
 * The name proposed for the file of an export of a diagram (issue 126 of GitLab): the name of the project, the name of
 * the diagram and its version, joined by {@value #SEPARATOR}, then the extension of the format, e.g.
 * {@code Library - Domain - 1.2.png}.
 *
 * <p><b>Algorithm</b> ({@link #of}): each part is cleaned ({@link #clean}): the characters forbidden in a file name by
 * Windows, macOS or Linux ({@code / \ : * ? " < > |}) and the control characters become spaces, the runs of white
 * spaces one space, and the dots and spaces at both ends are removed (Windows refuses a name ending with a dot). The
 * empty parts are left out, and so is the name of the diagram when it is the name of the project; without any part,
 * the name is {@value #FALLBACK}.</p>
 *
 * <p>Stateless, safe for concurrent use.</p>
 */
public final class ExportName {

  /** The separator of the parts of the name. */
  public static final String SEPARATOR = " - ";
  /** The name of a file whose parts are all empty. */
  public static final String FALLBACK = "diagram";
  /** The characters forbidden in a file name by one of the systems. */
  private static final String FORBIDDEN = "/\\:*?\"<>|";

  /**
   * Not instantiable.
   */
  private ExportName() {
  }

  /**
   * Returns the name proposed for the export of a diagram.
   *
   * @param project the name of the project.
   * @param diagram the name of the diagram.
   * @param version the version of the diagram, possibly empty.
   * @param extension the extension of the format, without dot.
   *
   * @return the name of the file, with its extension.
   */
  public static String of(final String project, final String diagram, final String version, final String extension) {
    final List<String> parts = new ArrayList<>();
    final String projectPart = clean(project);
    final String diagramPart = clean(diagram);
    add(parts, projectPart);
    if (!diagramPart.equals(projectPart)) {
      add(parts, diagramPart);
    }
    add(parts, clean(version));
    return (parts.isEmpty() ? FALLBACK : String.join(SEPARATOR, parts)) + "." + extension;
  }

  /**
   * Adds a part to the name, unless it is empty.
   *
   * @param parts the parts of the name.
   * @param part the part, cleaned.
   */
  private static void add(final List<String> parts, final String part) {
    if (!part.isEmpty()) {
      parts.add(part);
    }
  }

  /**
   * Cleans a part of a file name: the forbidden and control characters become spaces, the runs of white spaces one
   * space, and the dots and spaces at both ends are removed.
   *
   * @param text the text of the part.
   *
   * @return the part, possibly empty.
   */
  static String clean(final String text) {
    final StringBuilder result = new StringBuilder(text.length());
    for (int index = 0; index < text.length(); index++) {
      final char character = text.charAt(index);
      if (isBlank(character)) {
        appendSpace(result);
      } else {
        result.append(character);
      }
    }
    return trim(result);
  }

  /**
   * Tells whether a character of a part becomes a space: a white space, a control character or a character forbidden
   * in a file name.
   *
   * @param character the character.
   *
   * @return {@code true} if it becomes a space.
   */
  private static boolean isBlank(final char character) {
    return Character.isWhitespace(character) || Character.isISOControl(character) || FORBIDDEN.indexOf(character) >= 0;
  }

  /**
   * Appends a space to a part, unless it is empty or already ends with a space: a run of blanks gives one space.
   *
   * @param part the part being cleaned.
   */
  private static void appendSpace(final StringBuilder part) {
    if (!part.isEmpty() && part.charAt(part.length() - 1) != ' ') {
      part.append(' ');
    }
  }

  /**
   * Removes the dots and the spaces at both ends of a part.
   *
   * @param part the part, its blanks already replaced.
   *
   * @return the part trimmed, possibly empty.
   */
  private static String trim(final CharSequence part) {
    int start = 0;
    int end = part.length();
    while (start < end && isTrimmed(part.charAt(start))) {
      start++;
    }
    while (end > start && isTrimmed(part.charAt(end - 1))) {
      end--;
    }
    return part.subSequence(start, end).toString();
  }

  /**
   * Tells whether a character is removed at the ends of a part.
   *
   * @param character the character.
   *
   * @return {@code true} for a space or a dot.
   */
  private static boolean isTrimmed(final char character) {
    return character == ' ' || character == '.';
  }

}
