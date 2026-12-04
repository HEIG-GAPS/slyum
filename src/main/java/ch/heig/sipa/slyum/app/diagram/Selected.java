package ch.heig.sipa.slyum.app.diagram;

/**
 * Something selected in the diagram: an element of the model shown (by identifier), a note (by position), the dashed
 * line of an association class (by identifier of the association class) or the line of a note (by position of the
 * note and of the line).
 *
 * <p>Immutable, safe for concurrent use.</p>
 *
 * @param kind what is selected.
 * @param id the identifier of the element or of the association class, or -1.
 * @param note the position of the note, or -1.
 * @param link the position of the line among the lines of the note, or -1.
 */
public record Selected(Kind kind, int id, int note, int link) {

  /** What a selection holds. */
  public enum Kind {

    /** An element of the model: a classifier, a relation, an n-ary association. */
    ELEMENT,

    /** A note. */
    NOTE,

    /** The dashed line attaching an association class to its association. */
    LINE,

    /** The line of a note. */
    NOTE_LINE

  }

  /**
   * Returns the selection of an element.
   *
   * @param id the identifier of the element.
   *
   * @return the selection.
   */
  public static Selected element(final int id) {
    return new Selected(Kind.ELEMENT, id, -1, -1);
  }

  /**
   * Returns the selection of a note.
   *
   * @param note the position of the note.
   *
   * @return the selection.
   */
  public static Selected note(final int note) {
    return new Selected(Kind.NOTE, -1, note, -1);
  }

  /**
   * Returns the selection of the dashed line of an association class.
   *
   * @param id the identifier of the association class.
   *
   * @return the selection.
   */
  public static Selected line(final int id) {
    return new Selected(Kind.LINE, id, -1, -1);
  }

  /**
   * Returns the selection of the line of a note.
   *
   * @param note the position of the note.
   * @param link the position of the line among the lines of the note.
   *
   * @return the selection.
   */
  public static Selected noteLine(final int note, final int link) {
    return new Selected(Kind.NOTE_LINE, -1, note, link);
  }

  /**
   * Tells whether this selection is of a kind.
   *
   * @param expected the kind.
   *
   * @return {@code true} if it is of this kind.
   */
  public boolean is(final Kind expected) {
    return kind == expected;
  }

}
