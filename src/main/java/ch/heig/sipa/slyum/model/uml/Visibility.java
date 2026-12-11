package ch.heig.sipa.slyum.model.uml;

import java.util.Arrays;
import java.util.Optional;

/**
 * The visibility of a feature or of a classifier, with its symbol in the UML 2.5.1 notation (§7.4, §2.2 of AGENTS.md):
 * {@code +} public, {@code #} protected, {@code -} private, {@code ~} package.
 *
 * <p>The names of the constants are saved in the files ({@code visibility="PRIVATE"}): they never change.</p>
 *
 * <p>Immutable, safe for concurrent use.</p>
 */
public enum Visibility {

  /** Visible from everywhere: {@code +}. */
  PUBLIC('+'),

  /** Visible from the subclasses: {@code #}. */
  PROTECTED('#'),

  /** Visible from the classifier only: {@code -}. */
  PRIVATE('-'),

  /** Visible from the package: {@code ~}. */
  PACKAGE('~');

  /** The symbol of the visibility in the notation. */
  private final char symbol;

  /**
   * Creates a visibility.
   *
   * @param symbol the symbol of the visibility in the notation.
   */
  Visibility(final char symbol) {
    this.symbol = symbol;
  }

  /**
   * Returns the visibility of a symbol.
   *
   * @param symbol a character, e.g. the first character typed in a feature.
   *
   * @return the visibility of this symbol, or nothing if the character is not a symbol of visibility.
   */
  public static Optional<Visibility> ofSymbol(final char symbol) {
    return Arrays.stream(values()).filter(visibility -> visibility.symbol == symbol).findFirst();
  }

  /**
   * Returns the symbol of the visibility in the notation.
   *
   * @return {@code +}, {@code #}, {@code -} or {@code ~}.
   */
  public char symbol() {
    return symbol;
  }

}
