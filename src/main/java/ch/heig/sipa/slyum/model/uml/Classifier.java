package ch.heig.sipa.slyum.model.uml;

import java.util.List;

/**
 * A classifier of a class diagram: a class, an interface, an enumeration or an association class.
 *
 * <p>The kind of a classifier is given by its class, and shown by its stereotype ({@link #getStereotype()}). Its
 * relations are held by the model ({@link UmlModel#relationshipsOf(Classifier)}), not by the classifier.</p>
 *
 * <p>Not thread-safe, as its model.</p>
 */
@SuppressWarnings("java:S118")
public abstract sealed class Classifier extends Element permits SimpleClassifier, Enumeration {

  /** The name. */
  private String name;
  /** The parameters of a template classifier, none for another classifier. */
  private List<TemplateParameter> templateParameters = List.of();

  /**
   * Creates a classifier.
   *
   * @param id the identifier, unique in the model, positive.
   * @param name the name, valid ({@link Names}).
   *
   * @throws IllegalArgumentException if the identifier is not positive.
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   */
  Classifier(final int id, final String name) {
    super(id);
    this.name = Names.check(name);
  }

  /**
   * Returns the parameters of the classifier, a template if it has some (UML 2.5.1, §7.3.4, §9.3.4).
   *
   * @return the parameters, in order, unmodifiable; empty for a classifier that is not a template.
   */
  public final List<TemplateParameter> getTemplateParameters() {
    return templateParameters;
  }

  /**
   * Changes the parameters of the classifier, making it a template, or no longer one without parameter.
   *
   * @param parameters the parameters.
   *
   * @throws NullPointerException if the list or a parameter is {@code null}.
   */
  public final void setTemplateParameters(final List<TemplateParameter> parameters) {
    templateParameters = List.copyOf(parameters);
    changed();
  }

  /**
   * Returns the name.
   *
   * @return the name.
   */
  @Override
  public final String getName() {
    return name;
  }

  /**
   * Changes the name.
   *
   * @param newName the name, valid ({@link Names}).
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   */
  public final void setName(final String newName) {
    name = Names.check(newName);
    changed();
  }

  /**
   * Returns the stereotype shown above the name, without guillemets.
   *
   * @return the keyword of the kind ({@code interface}, {@code enum}), or an empty text for a class.
   */
  public abstract String getStereotype();

  /**
   * Tells whether the name is shown in italics: the name of an abstract classifier (§2.2 of AGENTS.md).
   *
   * @return {@code true} if the classifier is abstract.
   */
  public abstract boolean isNameItalic();

  /**
   * Returns the members of the classifier, in the order of the diagram.
   *
   * @return the attributes then the methods, or the literals, unmodifiable.
   */
  public abstract List<Member> getMembers();

  /**
   * Returns a copy of this classifier, with copies of its members, not attached to a model.
   *
   * @param newId the identifier of the copy, positive.
   *
   * @return the copy; the copy of an association class is a class (its association is not copied).
   */
  public abstract Classifier copy(int newId);

  /**
   * Attaches a member to this classifier.
   *
   * @param member the member.
   */
  final void adopt(final Member member) {
    member.setOwner(this);
  }

}
