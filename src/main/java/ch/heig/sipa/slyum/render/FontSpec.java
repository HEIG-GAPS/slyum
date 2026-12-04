package ch.heig.sipa.slyum.render;

import java.util.Comparator;
import java.util.Objects;

/**
 * A font of a diagram: a family, a size and a style. The underline of a static feature is drawn by the figures, not
 * by the font.
 *
 * <p>Immutable, safe for concurrent use.</p>
 *
 * @param family the family, e.g. {@code Ubuntu}.
 * @param size the size in points at 100 %, positive.
 * @param bold {@code true} for a bold font.
 * @param italic {@code true} for an italic font.
 */
public record FontSpec(String family, double size, boolean bold, boolean italic) implements Comparable<FontSpec> {

  /** The order of the fonts: by family, size, weight then posture, consistent with {@link #equals(Object)}. */
  private static final Comparator<FontSpec> ORDER = Comparator.comparing(FontSpec::family)
      .thenComparingDouble(FontSpec::size).thenComparing(FontSpec::bold).thenComparing(FontSpec::italic);

  /**
   * Checks the font.
   *
   * @param family the family.
   * @param size the size.
   * @param bold {@code true} for a bold font.
   * @param italic {@code true} for an italic font.
   *
   * @throws NullPointerException if the family is {@code null}.
   * @throws IllegalArgumentException if the size is not positive.
   */
  public FontSpec {
    Objects.requireNonNull(family, "family");
    if (size <= 0) {
      throw new IllegalArgumentException("The size of a font must be positive.");
    }
  }

  /**
   * Returns this font in italics or not.
   *
   * @param newItalic {@code true} for an italic font.
   *
   * @return the font.
   */
  public FontSpec withItalic(final boolean newItalic) {
    return new FontSpec(family, size, bold, newItalic);
  }

  /**
   * Returns this font in bold or not.
   *
   * @param newBold {@code true} for a bold font.
   *
   * @return the font.
   */
  public FontSpec withBold(final boolean newBold) {
    return new FontSpec(family, size, newBold, italic);
  }

  /**
   * Returns this font at another size.
   *
   * @param newSize the size in points, positive.
   *
   * @return the font.
   */
  public FontSpec withSize(final double newSize) {
    return new FontSpec(family, newSize, bold, italic);
  }

  /**
   * Compares this font with another one, so that the fonts can be the keys of a sorted or hashed map.
   *
   * @param other the other font.
   *
   * @return a negative number, zero or a positive number if this font comes before, is equal to or comes after the
   *         other one, by family, size, weight then posture.
   */
  @Override
  public int compareTo(final FontSpec other) {
    return ORDER.compare(this, other);
  }

}
