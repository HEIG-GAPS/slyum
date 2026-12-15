package ch.heig.sipa.slyum.model.uml;

import java.util.List;
import java.util.Objects;

/**
 * A template binding (UML 2.5.1, §7.3.4, §9.3.4): a classifier bound to a template classifier by substituting its
 * parameters, a dashed arrow with the keyword «bind» and the substitutions, {@code <T -> Book>}, towards the template.
 *
 * <p>Rule (§7.8.15, TemplateBinding {@code parameter_substitution_formal}): each substitution names a parameter of the
 * template ({@link ValidationError#TEMPLATE_BINDING}). UML makes a template binding a directed relationship; the model
 * holds it as an element of its own until the lot of the classifiers draws it (beta.5 of the plan of the class
 * diagram); it is removed with its classifiers ({@link UmlModel#remove(Element)}).</p>
 *
 * <p>Not thread-safe, as its model.</p>
 */
public final class TemplateBinding extends Element {

  /** The classifier bound. */
  private Classifier bound;
  /** The template classifier. */
  private Classifier template;
  /** The substitutions, in order. */
  private List<TemplateParameterSubstitution> substitutions;

  /**
   * Creates a template binding.
   *
   * @param id the identifier, unique in the project, positive.
   * @param bound the classifier bound.
   * @param template the template classifier.
   * @param substitutions the substitutions, each of a parameter of the template.
   *
   * @throws IllegalArgumentException if the identifier is not positive.
   * @throws ModelException with {@link ValidationError#TEMPLATE_BINDING} if a substitution names a parameter that the
   *     template does not have.
   * @throws NullPointerException if a value is {@code null}.
   */
  public TemplateBinding(final int id, final Classifier bound, final Classifier template,
                         final List<TemplateParameterSubstitution> substitutions) {
    super(id);
    this.bound = Objects.requireNonNull(bound, "bound");
    this.template = Objects.requireNonNull(template, "template");
    this.substitutions = checked(template, substitutions);
  }

  /**
   * Checks the substitutions of a binding against the parameters of its template.
   *
   * @param template the template classifier.
   * @param substitutions the substitutions.
   *
   * @return the substitutions, unmodifiable.
   *
   * @throws ModelException with {@link ValidationError#TEMPLATE_BINDING} if a substitution names another parameter.
   */
  private static List<TemplateParameterSubstitution> checked(final Classifier template,
                                                             final List<TemplateParameterSubstitution> substitutions) {
    final List<TemplateParameterSubstitution> checked = List.copyOf(substitutions);
    final List<String> formals = template.getTemplateParameters().stream().map(TemplateParameter::name).toList();
    if (!checked.stream().allMatch(substitution -> formals.contains(substitution.formal()))) {
      throw new ModelException(ValidationError.TEMPLATE_BINDING);
    }
    return checked;
  }

  /**
   * Returns the name shown in the tree of the project.
   *
   * @return {@code bound - template}.
   */
  @Override
  public String getName() {
    return bound.getName() + " - " + template.getName();
  }

  /**
   * Replaces the bound classifier or the template without check, when a class becomes an association class.
   *
   * @param classifier the classifier replaced.
   * @param replacement the classifier that replaces it.
   */
  void replaceClassifier(final Classifier classifier, final Classifier replacement) {
    if (bound == classifier) {
      bound = replacement;
    }
    if (template == classifier) {
      template = replacement;
    }
  }

  /**
   * Tells whether the binding involves a classifier, as the bound classifier or as the template.
   *
   * @param classifier the classifier.
   *
   * @return {@code true} if it is one of them.
   */
  boolean involves(final Element classifier) {
    return bound == classifier || template == classifier;
  }

  /**
   * Returns the classifier bound.
   *
   * @return the classifier.
   */
  public Classifier getBound() {
    return bound;
  }

  /**
   * Returns the template classifier.
   *
   * @return the template.
   */
  public Classifier getTemplate() {
    return template;
  }

  /**
   * Returns the substitutions.
   *
   * @return the substitutions, in order, unmodifiable.
   */
  public List<TemplateParameterSubstitution> getSubstitutions() {
    return List.copyOf(substitutions);
  }

  /**
   * Changes the substitutions.
   *
   * @param newSubstitutions the substitutions, each of a parameter of the template.
   *
   * @throws ModelException with {@link ValidationError#TEMPLATE_BINDING} if a substitution names a parameter that the
   *     template does not have.
   */
  public void setSubstitutions(final List<TemplateParameterSubstitution> newSubstitutions) {
    substitutions = checked(template, newSubstitutions);
    changed();
  }

}
