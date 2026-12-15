package ch.heig.sipa.slyum.model.project;

import ch.heig.sipa.slyum.geometry.Dimension;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * A note shown by a diagram: a rectangle with a folded corner holding a free text, attached to elements by dashed
 * lines (§2.2 of AGENTS.md).
 *
 * <p>A note belongs to the project and may be shown by several diagrams (issue #116 of GitHub): each diagram holds its
 * own copy, with its place, its colour and the routes of its lines, and the copies of a note share its identifier,
 * its text and the elements it is attached to, kept equal by the {@link Project} ({@link Project#setNoteText},
 * {@link Project#attachNote}, {@link Project#detachNote}). A line to an element that a diagram does not show is kept
 * but not drawn, so that it appears again with the element.</p>
 *
 * <p>Immutable, safe for concurrent use: a diagram replaces a note when it changes.</p>
 *
 * @param id the identifier of the note in its project, positive, shared by its copies in the diagrams.
 * @param text the text, possibly empty, possibly on several lines.
 * @param bounds the bounds of the note.
 * @param color the colour of the note.
 * @param links the lines attaching the note to elements.
 */
public record Note(int id, String text, Rectangle bounds, Rgb color, List<Link> links) {

  /** The size of a new note, and of a note of a file that no diagram shows. */
  public static final Dimension DEFAULT_SIZE = new Dimension(150, 60);
  /** The colour of a new note, and of a note of a file that no diagram shows. */
  public static final Rgb DEFAULT_COLOR = Rgb.parse("#fffee0");

  /**
   * A line attaching a note to an element of the model.
   *
   * @param elementId the identifier of the element of the model at the other end.
   * @param route the route and the colour of the line, from the note to the element.
   */
  public record Link(int elementId, EdgeLayout route) {

    /**
     * Checks the line.
     *
     * @param elementId the identifier of the element.
     * @param route the route of the line.
     *
     * @throws NullPointerException if the route is {@code null}.
     */
    public Link {
      Objects.requireNonNull(route, "route");
    }

  }

  /**
   * Checks the note and copies its links, the first one only for each element: a note has one line per element, so
   * that a note attached to a class and to its association keeps a single line once they are one association class.
   *
   * @param id the identifier, positive.
   * @param text the text.
   * @param bounds the bounds.
   * @param color the colour.
   * @param links the links.
   *
   * @throws NullPointerException if a value or a link is {@code null}.
   * @throws IllegalArgumentException if the identifier is not positive.
   */
  public Note {
    if (id <= 0) {
      throw new IllegalArgumentException("The identifier of a note is positive.");
    }
    Objects.requireNonNull(text, "text");
    Objects.requireNonNull(bounds, "bounds");
    Objects.requireNonNull(color, "color");
    final Map<Integer, Link> byElement = new LinkedHashMap<>();
    links.forEach(link -> byElement.putIfAbsent(link.elementId(), link));
    links = List.copyOf(byElement.values());
  }

  /**
   * Returns this note with another text.
   *
   * @param newText the text.
   *
   * @return the note changed.
   */
  public Note withText(final String newText) {
    return new Note(id, newText, bounds, color, links);
  }

  /**
   * Returns this note with other bounds.
   *
   * @param newBounds the bounds.
   *
   * @return the note moved or resized.
   */
  public Note withBounds(final Rectangle newBounds) {
    return new Note(id, text, newBounds, color, links);
  }

  /**
   * Returns this note with another colour.
   *
   * @param newColor the colour.
   *
   * @return the note recoloured.
   */
  public Note withColor(final Rgb newColor) {
    return new Note(id, text, bounds, newColor, links);
  }

  /**
   * Returns this note with other links.
   *
   * @param newLinks the links.
   *
   * @return the note with the new links.
   */
  public Note withLinks(final List<Link> newLinks) {
    return new Note(id, text, bounds, color, newLinks);
  }

  /**
   * Tells whether the note is attached to an element.
   *
   * @param elementId the identifier of the element.
   *
   * @return {@code true} if one of its lines goes to the element.
   */
  public boolean isAttachedTo(final int elementId) {
    return links.stream().anyMatch(link -> link.elementId() == elementId);
  }

}
