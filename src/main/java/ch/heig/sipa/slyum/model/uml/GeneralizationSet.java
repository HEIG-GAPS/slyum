package ch.heig.sipa.slyum.model.uml;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A generalization set (UML 2.5.1, §9.7.4): generalizations of the same general classifier that partition its
 * specializations, shown by a label {@code {complete, disjoint}} on their lines, possibly with a powertype, a
 * classifier whose instances are the specific classifiers ({@code :Powertype}).
 *
 * <p>Rules (§9.9.8): the generalizations of a set have the same general classifier
 * ({@code generalization_same_classifier}, {@link ValidationError#GENERALIZATION_SET}). A set is incomplete and
 * overlapping by default (§9.7.3). The generalization sets are held by the model, drawn and edited by the lot of the
 * relationships (beta.4 of the plan of the class diagram); a set that loses its last generalization is removed with it,
 * a set whose powertype is removed has none ({@link UmlModel#remove(Element)}).</p>
 *
 * <p>Not thread-safe, as its model.</p>
 */
public final class GeneralizationSet extends Element {

  /** The name, possibly empty. */
  private String name = "";
  /** {@code true} if every instance of the general classifier is an instance of a specific one. */
  private boolean covering;
  /** {@code true} if the specific classifiers have no instance in common. */
  private boolean disjoint;
  /** The powertype, or {@code null}. */
  private Classifier powertype;
  /** The generalizations, in order. */
  private final List<Generalization> generalizations = new ArrayList<>();

  /**
   * Creates an incomplete and overlapping set, without name nor powertype.
   *
   * @param id the identifier, unique in the project, positive.
   * @param generalizations the generalizations, at least one, of the same general classifier.
   *
   * @throws IllegalArgumentException if the identifier is not positive or if there is no generalization.
   * @throws ModelException with {@link ValidationError#GENERALIZATION_SET} if the generalizations do not have the same
   *     general classifier.
   * @throws NullPointerException if a generalization is {@code null}.
   */
  public GeneralizationSet(final int id, final List<Generalization> generalizations) {
    super(id);
    this.generalizations.addAll(checked(generalizations));
  }

  /**
   * Checks the generalizations of a set.
   *
   * @param generalizations the generalizations.
   *
   * @return the generalizations, unmodifiable.
   *
   * @throws IllegalArgumentException if there is none.
   * @throws ModelException with {@link ValidationError#GENERALIZATION_SET} if they have not the same general
   *     classifier.
   */
  private static List<Generalization> checked(final List<Generalization> generalizations) {
    final List<Generalization> checked = List.copyOf(generalizations);
    if (checked.isEmpty()) {
      throw new IllegalArgumentException("A generalization set has at least one generalization.");
    }
    if (checked.stream().map(Generalization::getGeneral).distinct().count() > 1) {
      throw new ModelException(ValidationError.GENERALIZATION_SET);
    }
    return checked;
  }

  @Override
  public String getName() {
    return name;
  }

  /**
   * Renames the set.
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
   * Tells whether the set is complete ({@code {complete}}), {@code {incomplete}} otherwise.
   *
   * @return {@code true} for a complete set.
   */
  public boolean isCovering() {
    return covering;
  }

  /**
   * Changes whether the set is complete.
   *
   * @param newCovering {@code true} for a complete set.
   */
  public void setCovering(final boolean newCovering) {
    covering = newCovering;
    changed();
  }

  /**
   * Tells whether the set is disjoint ({@code {disjoint}}), {@code {overlapping}} otherwise.
   *
   * @return {@code true} for a disjoint set.
   */
  public boolean isDisjoint() {
    return disjoint;
  }

  /**
   * Changes whether the set is disjoint.
   *
   * @param newDisjoint {@code true} for a disjoint set.
   */
  public void setDisjoint(final boolean newDisjoint) {
    disjoint = newDisjoint;
    changed();
  }

  /**
   * Returns the powertype.
   *
   * @return the powertype, or {@code null} for none.
   */
  public Classifier getPowertype() {
    return powertype;
  }

  /**
   * Changes the powertype.
   *
   * @param newPowertype the powertype, or {@code null} for none.
   *
   * @throws ModelException with {@link ValidationError#UNKNOWN_ELEMENT} if the set is in a model that does not hold
   *     the powertype.
   */
  public void setPowertype(final Classifier newPowertype) {
    if (newPowertype != null) {
      checkKnown(newPowertype);
    }
    powertype = newPowertype;
    changed();
  }

  /**
   * Returns the generalizations.
   *
   * @return the generalizations, in order, unmodifiable.
   */
  public List<Generalization> getGeneralizations() {
    return List.copyOf(generalizations);
  }

  /**
   * Changes the generalizations.
   *
   * @param newGeneralizations the generalizations, at least one, of the same general classifier.
   *
   * @throws IllegalArgumentException if there is no generalization.
   * @throws ModelException with {@link ValidationError#GENERALIZATION_SET} if they do not have the same general
   *     classifier, with {@link ValidationError#UNKNOWN_ELEMENT} if the set is in a model that does not hold one.
   */
  public void setGeneralizations(final List<Generalization> newGeneralizations) {
    final List<Generalization> checked = checked(newGeneralizations);
    checked.forEach(this::checkKnown);
    generalizations.clear();
    generalizations.addAll(checked);
    changed();
  }

  /**
   * Replaces the powertype without check, when a class becomes an association class.
   *
   * @param classifier the classifier replaced.
   * @param replacement the classifier that replaces it.
   */
  void replaceClassifier(final Classifier classifier, final Classifier replacement) {
    if (powertype == classifier) {
      powertype = replacement;
    }
  }

  /**
   * Forgets an element removed from the model: a generalization of the set, or its powertype.
   *
   * @param element the element removed.
   *
   * @return {@code true} if the set has no generalization left and must be removed too.
   */
  boolean loses(final Element element) {
    if (element == powertype) {
      powertype = null;
    }
    generalizations.remove(element);
    return generalizations.isEmpty();
  }

}
