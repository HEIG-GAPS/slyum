package ch.heig.sipa.slyum.model.project;

import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;

import java.util.List;
import java.util.Objects;

/**
 * A note of a diagram: a rectangle with a folded corner holding a free text, attached to elements by dashed lines
 * (§2.1 of AGENTS.md). A note belongs to its diagram, not to the model.
 *
 * <p>Immutable, safe for concurrent use: a diagram replaces a note when it changes.</p>
 *
 * @param text the text, possibly empty, possibly on several lines.
 * @param bounds the bounds of the note.
 * @param color the colour of the note.
 * @param links the lines attaching the note to elements.
 */
public record Note(String text, Rectangle bounds, Rgb color, List<Link> links) {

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
   * Checks the note and copies its links.
   *
   * @param text the text.
   * @param bounds the bounds.
   * @param color the colour.
   * @param links the links.
   *
   * @throws NullPointerException if a value or a link is {@code null}.
   */
  public Note {
    Objects.requireNonNull(text, "text");
    Objects.requireNonNull(bounds, "bounds");
    Objects.requireNonNull(color, "color");
    links = List.copyOf(links);
  }

  /**
   * Returns this note with another text.
   *
   * @param newText the text.
   *
   * @return the note changed.
   */
  public Note withText(final String newText) {
    return new Note(newText, bounds, color, links);
  }

  /**
   * Returns this note with other bounds.
   *
   * @param newBounds the bounds.
   *
   * @return the note moved or resized.
   */
  public Note withBounds(final Rectangle newBounds) {
    return new Note(text, newBounds, color, links);
  }

  /**
   * Returns this note with another colour.
   *
   * @param newColor the colour.
   *
   * @return the note recoloured.
   */
  public Note withColor(final Rgb newColor) {
    return new Note(text, bounds, newColor, links);
  }

  /**
   * Returns this note with other links.
   *
   * @param newLinks the links.
   *
   * @return the note with the new links.
   */
  public Note withLinks(final List<Link> newLinks) {
    return new Note(text, bounds, color, newLinks);
  }

}
