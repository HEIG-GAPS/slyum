package ch.heig.sipa.slyum.model.uml;

/**
 * A package of a class model (UML 2.5.1, §12.2): a namespace grouping classifiers, relationships and other packages,
 * each element telling the package that owns it ({@link Element#getNamespace()}).
 *
 * <p>The packages are held by the model, ready for the package diagram (6.1.0); the class diagram does not draw them
 * yet. Removing a package removes the elements it owns ({@link UmlModel#remove(Element)}).</p>
 *
 * <p>Not thread-safe, as its model.</p>
 */
public final class UmlPackage extends Element {

  /** The name of the package, valid ({@link Names}). */
  private String name;

  /**
   * Creates a package.
   *
   * @param id the identifier of the package, unique in its project, positive.
   * @param name the name of the package, valid ({@link Names}).
   *
   * @throws IllegalArgumentException if the identifier is not positive.
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   */
  public UmlPackage(final int id, final String name) {
    super(id);
    this.name = Names.check(name);
  }

  @Override
  public String getName() {
    return name;
  }

  /**
   * Renames the package.
   *
   * @param newName the name, valid ({@link Names}).
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   */
  public void setName(final String newName) {
    name = Names.check(newName);
    changed();
  }

  /**
   * Tells whether this package is a package or lies within it, by following the owning packages up to the model.
   *
   * @param ancestor the package.
   *
   * @return {@code true} if this package is the ancestor or is owned by it, directly or through other packages.
   */
  boolean isWithin(final UmlPackage ancestor) {
    for (UmlPackage current = this; current != null; current = current.getNamespace()) {
      if (current == ancestor) {
        return true;
      }
    }
    return false;
  }

}
