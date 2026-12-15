package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.model.uml.AggregationKind;
import ch.heig.sipa.slyum.model.uml.Binary;
import ch.heig.sipa.slyum.model.uml.Usage;
import ch.heig.sipa.slyum.model.uml.Classifier;
import ch.heig.sipa.slyum.model.uml.Nesting;
import ch.heig.sipa.slyum.model.uml.ModelException;
import ch.heig.sipa.slyum.model.uml.Relationship;
import ch.heig.sipa.slyum.model.uml.SimpleClassifier;
import ch.heig.sipa.slyum.model.uml.Specialization;
import ch.heig.sipa.slyum.model.uml.ValidationError;
import javafx.scene.input.KeyCode;

/**
 * The tools of the diagram (DESIGN.md §6, §10): the cursor, the creation of each kind of classifier, of each kind of
 * relation and of a note, each with a single-letter shortcut.
 *
 * <p>A letter is the initial of the name of the tool, shared by the four languages whenever possible, and V selects, as
 * in the graphic editors. When two tools share an initial, the more frequent one keeps it and the other takes a letter
 * of its name: R aggregation, P composition, T inner class, X association class; M n-ary association (multi), as
 * Slyum 5.x.</p>
 *
 * <p>Immutable, safe for concurrent use.</p>
 */
public enum Tool {

  /** Selects, moves and resizes. */
  CURSOR(KeyCode.V, false),

  /** Adds a class. */
  CLASS(KeyCode.C, false),

  /** Adds an interface. */
  INTERFACE(KeyCode.I, false),

  /** Adds an enumeration. */
  ENUMERATION(KeyCode.E, false),

  /** Adds an association class, between two classifiers. */
  ASSOCIATION_CLASS(KeyCode.X, true),

  /** Adds a generalization, from the child to the parent. */
  INHERITANCE(KeyCode.G, true),

  /** Adds an inner class, from the inner classifier to the enclosing one. */
  INNER_CLASS(KeyCode.T, true),

  /** Adds an association. */
  ASSOCIATION(KeyCode.A, true),

  /** Adds an aggregation, from the aggregate to the part. */
  AGGREGATION(KeyCode.R, true),

  /** Adds a composition, from the aggregate to the part. */
  COMPOSITION(KeyCode.P, true),

  /**
   * Adds an n-ary association, as Slyum 5.x: a click on each class to join (a second click leaves it out), then Enter
   * creates the association of at least three classes, Escape cancels.
   */
  MULTI(KeyCode.M, false),

  /** Adds a dependency, from the client to the supplier. */
  DEPENDENCY(KeyCode.D, true),

  /** Adds a note. */
  NOTE(KeyCode.N, false),

  /** Attaches a note to an element. */
  NOTE_LINK(KeyCode.L, true);

  /** The key of the tool. */
  private final KeyCode key;
  /** {@code true} if the tool joins two elements by a drag. */
  private final boolean link;

  /**
   * Creates a tool.
   *
   * @param key the key of the tool.
   * @param link {@code true} if the tool joins two elements by a drag.
   */
  Tool(final KeyCode key, final boolean link) {
    this.key = key;
    this.link = link;
  }

  /**
   * Returns the key of the tool, when the diagram has the focus.
   *
   * @return the key.
   */
  public KeyCode key() {
    return key;
  }

  /**
   * Tells whether the tool joins two elements by a drag from the first to the second.
   *
   * @return {@code true} for the relations and the links of the notes.
   */
  public boolean isLink() {
    return link;
  }

  /**
   * Returns the key of the name of the tool in the texts of the user interface.
   *
   * @return {@code tool.<name in lower case>}.
   */
  public String textKey() {
    return "tool." + name().toLowerCase(java.util.Locale.ROOT);
  }

  /**
   * Creates the relation drawn by the tool between two classifiers: a generalization, an inner class, a dependency,
   * an aggregation, a composition, or an association for the other tools.
   *
   * @param id the identifier of the relation.
   * @param source the classifier where the drag started.
   * @param target the classifier where the drag ended.
   *
   * @return the relation, not added yet.
   *
   * @throws ModelException if the relation breaks a rule of UML (e.g. an interface inheriting from a class).
   */
  Relationship relation(final int id, final Classifier source, final Classifier target) {
    return switch (this) {
      case INHERITANCE -> inheritance(id, source, target);
      case INNER_CLASS -> new Nesting(id, source, target);
      case DEPENDENCY -> new Usage(id, source, target);
      case AGGREGATION -> new Binary(id, AggregationKind.AGGREGATION, source, target);
      case COMPOSITION -> new Binary(id, AggregationKind.COMPOSITION, source, target);
      default -> new Binary(id, AggregationKind.NONE, source, target);
    };
  }

  /**
   * Creates a generalization between two classifiers that can inherit: classes, association classes or interfaces;
   * from a class to an interface, the realization of the interface ({@link Specialization#between}).
   *
   * @param id the identifier of the relationship.
   * @param source the child, where the drag started.
   * @param target the parent, where the drag ended.
   *
   * @return the generalization or the interface realization, not added yet.
   *
   * @throws ModelException with {@link ValidationError#INTERFACE_INHERITS_CLASS} if one of them is an enumeration, or
   *     if the generalization breaks another rule of UML.
   */
  private static Relationship inheritance(final int id, final Classifier source, final Classifier target) {
    if (!(source instanceof SimpleClassifier child) || !(target instanceof SimpleClassifier parent)) {
      throw new ModelException(ValidationError.INTERFACE_INHERITS_CLASS);
    }
    return Specialization.between(id, child, parent);
  }

}
