package ch.heig.sipa.slyum.model.uml;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A constraint (UML 2.5.1, §7.6.4): a condition written in braces, {@code {xor}}, near its element, in a note or on a
 * dashed line between the elements it constrains, with an optional name.
 *
 * <p>The constraints are held by the model, drawn and edited by the lot of the relationships (beta.4 of the plan of
 * the class diagram). A constraint that loses the last element it constrains is removed with it
 * ({@link UmlModel#remove(Element)}).</p>
 *
 * <p>Not thread-safe, as its model.</p>
 */
public final class Constraint extends Element {

  /** The name, possibly empty. */
  private String name = "";
  /** The specification, the text in the braces. */
  private String specification;
  /** The elements constrained, in order. */
  private final List<Element> constrained = new ArrayList<>();

  /**
   * Creates a constraint without name.
   *
   * @param id the identifier, unique in the project, positive.
   * @param specification the text of the constraint, not blank, stripped.
   * @param constrained the elements constrained, possibly none.
   *
   * @throws IllegalArgumentException if the identifier is not positive or the specification is blank.
   * @throws NullPointerException if a value is {@code null}.
   */
  public Constraint(final int id, final String specification, final List<? extends Element> constrained) {
    super(id);
    this.specification = text(specification);
    this.constrained.addAll(List.copyOf(constrained));
  }

  /**
   * Checks the specification of a constraint.
   *
   * @param text the text.
   *
   * @return the text stripped.
   *
   * @throws IllegalArgumentException if the text is blank.
   */
  private static String text(final String text) {
    return Names.texts(List.of(text)).getFirst();
  }

  @Override
  public String getName() {
    return name;
  }

  /**
   * Renames the constraint.
   *
   * @param newName the name, possibly empty, stripped.
   *
   * @throws NullPointerException if the name is {@code null}.
   */
  public void setName(final String newName) {
    name = Objects.requireNonNull(newName, "name").strip();
    changed();
  }

  /**
   * Returns the specification.
   *
   * @return the text in the braces.
   */
  public String getSpecification() {
    return specification;
  }

  /**
   * Changes the specification.
   *
   * @param newSpecification the text, not blank, stripped.
   *
   * @throws IllegalArgumentException if the text is blank.
   */
  public void setSpecification(final String newSpecification) {
    specification = text(newSpecification);
    changed();
  }

  /**
   * Returns the elements constrained.
   *
   * @return the elements, in order, unmodifiable.
   */
  public List<Element> getConstrainedElements() {
    return List.copyOf(constrained);
  }

  /**
   * Changes the elements constrained.
   *
   * @param elements the elements.
   *
   * @throws ModelException with {@link ValidationError#UNKNOWN_ELEMENT} if the constraint is in a model that does not
   *     hold one of them.
   * @throws NullPointerException if the list or an element is {@code null}.
   */
  public void setConstrainedElements(final List<? extends Element> elements) {
    final List<Element> checked = List.copyOf(elements);
    checked.forEach(this::checkKnown);
    constrained.clear();
    constrained.addAll(checked);
    changed();
  }

  /**
   * Replaces an element among the elements constrained, without check, when a class and a binary association become
   * an association class, or when a dependency changes its kind.
   *
   * @param element the element replaced.
   * @param replacement the element that replaces it.
   */
  void replaceElement(final Element element, final Element replacement) {
    constrained.replaceAll(constrainedElement -> constrainedElement == element ? replacement : constrainedElement);
  }

  /**
   * Removes an element removed from the model from the elements constrained.
   *
   * @param element the element removed.
   *
   * @return {@code true} if the constraint has no element left and must be removed too.
   */
  boolean loses(final Element element) {
    constrained.remove(element);
    return constrained.isEmpty();
  }

}
