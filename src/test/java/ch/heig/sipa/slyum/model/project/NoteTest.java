package ch.heig.sipa.slyum.model.project;

import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link Note} and of its links.
 */
final class NoteTest {

  /** The size of the note of the tests. */
  private static final double SIZE = 60;
  /** The bounds of the note of the tests. */
  private static final Rectangle BOUNDS = new Rectangle(0, 0, SIZE, SIZE);
  /** The note of the tests. */
  private static final Note NOTE = new Note(1, "Text", BOUNDS, Rgb.WHITE, List.of());
  /** A link to the element 1. */
  private static final Note.Link LINK = new Note.Link(1, EdgeLayout.of(Rgb.BLACK));

  /**
   * Each copy changes a single value, and the links are copied.
   */
  @Test
  @DisplayName("Note: each copy changes a single value and the links are copied")
  void testWith() {
    final Rectangle moved = BOUNDS.translate(SIZE, SIZE);
    final List<Note.Link> links = new ArrayList<>(List.of(LINK));
    final Note linked = NOTE.withLinks(links);
    links.clear();
    final List<Note.Link> copied = linked.links();
    assertAll(
        () -> assertEquals(new Note(1, "Other", BOUNDS, Rgb.WHITE, List.of()), NOTE.withText("Other")),
        () -> assertEquals(new Note(1, "Text", moved, Rgb.WHITE, List.of()), NOTE.withBounds(moved)),
        () -> assertEquals(new Note(1, "Text", BOUNDS, Rgb.BLACK, List.of()), NOTE.withColor(Rgb.BLACK)),
        () -> assertEquals(List.of(LINK), copied),
        () -> assertEquals(1, LINK.elementId()),
        () -> assertTrue(linked.isAttachedTo(1)),
        () -> assertFalse(linked.isAttachedTo(2)),
        () -> assertThrows(UnsupportedOperationException.class, copied::clear));
  }

  /**
   * No value can be missing.
   */
  @Test
  @DisplayName("Note: no value nor route of a link can be missing, its identifier is positive")
  void testNull() {
    assertAll(
        () -> assertThrows(NullPointerException.class, () -> NOTE.withText(null)),
        () -> assertThrows(NullPointerException.class, () -> NOTE.withBounds(null)),
        () -> assertThrows(NullPointerException.class, () -> NOTE.withColor(null)),
        () -> assertThrows(NullPointerException.class, () -> NOTE.withLinks(null)),
        () -> assertThrows(NullPointerException.class, () -> new Note.Link(1, null)),
        () -> assertThrows(IllegalArgumentException.class, () -> new Note(0, "", BOUNDS, Rgb.WHITE, List.of())));
  }

  /**
   * A note has one line per element: the first link to an element is kept, in its order.
   */
  @Test
  @DisplayName("Note: a note has a single link to each element, the first one")
  void testSingleLink() {
    final Note.Link other = new Note.Link(2, EdgeLayout.of(Rgb.BLACK));
    final Note.Link again = new Note.Link(1, EdgeLayout.of(Rgb.WHITE));
    assertEquals(List.of(LINK, other), NOTE.withLinks(List.of(LINK, other, again)).links());
  }

}
