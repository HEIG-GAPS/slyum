package ch.heig.sipa.slyum.model.uml;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * A dependency (UML 2.5.1, §7.7.4): a dashed line with an open arrow from its clients towards its suppliers, with an
 * optional keyword and an optional name; its kinds are the usage ({@link Usage}), the abstraction
 * ({@link Abstraction}), the realization ({@link Realization}) and the substitution ({@link Substitution}), each with
 * its keyword; a plain dependency has none.
 *
 * <p><b>Label</b>: the text shown on the line is the keyword of the kind or of the stereotype in guillemets, then the
 * name ({@link #getLabel()}). A label read or typed ({@link #of}) gives the kind and the name, as the table of the
 * conversion of AGENTS.md §2.2 says: a keyword of a kind or of a stereotype of the standard profile, compared without
 * its guillemets and without case, gives the kind; any other text is the name, an empty label a dependency without
 * keyword. Changing the label may change the kind: the model then replaces the dependency, under its identifier
 * ({@link UmlModel#relabel}).</p>
 *
 * <p>A dependency joins one or several clients to one or several suppliers; the diagram draws today a dependency
 * between one client and one supplier, its source and its target.</p>
 *
 * <p>Not thread-safe, as its model.</p>
 */
public sealed class Dependency extends Relationship permits Usage, Abstraction {

  /** The keyword of a new dependency, as Slyum 5.x labelled it: a usage. */
  public static final String DEFAULT_LABEL = "use";
  /** The opening guillemet of a keyword. */
  private static final String OPEN = "«";
  /** The closing guillemet of a keyword. */
  private static final String CLOSE = "»";

  /** The clients, at least one. */
  private final List<Classifier> clients = new ArrayList<>();
  /** The suppliers, at least one. */
  private final List<Classifier> suppliers = new ArrayList<>();
  /** The name, possibly empty. */
  private String name = "";

  /**
   * Creates a plain dependency, without keyword nor name, between a client and a supplier.
   *
   * @param id the identifier, unique in the project, positive.
   * @param client the client.
   * @param supplier the supplier.
   *
   * @throws IllegalArgumentException if the identifier is not positive.
   * @throws NullPointerException if a classifier is {@code null}.
   */
  public Dependency(final int id, final Classifier client, final Classifier supplier) {
    this(id, List.of(client), List.of(supplier));
  }

  /**
   * Creates a plain dependency between clients and suppliers.
   *
   * @param id the identifier, unique in the project, positive.
   * @param clients the clients, at least one.
   * @param suppliers the suppliers, at least one.
   *
   * @throws IllegalArgumentException if the identifier is not positive, or if there is no client or no supplier.
   * @throws NullPointerException if a classifier is {@code null}.
   */
  public Dependency(final int id, final List<? extends Classifier> clients,
                    final List<? extends Classifier> suppliers) {
    super(id);
    this.clients.addAll(ends(clients));
    this.suppliers.addAll(ends(suppliers));
  }

  /**
   * Checks the clients or the suppliers of a dependency.
   *
   * @param ends the classifiers.
   *
   * @return the classifiers, unmodifiable.
   *
   * @throws IllegalArgumentException if there is none.
   * @throws NullPointerException if a classifier is {@code null}.
   */
  private static List<Classifier> ends(final List<? extends Classifier> ends) {
    if (ends.isEmpty()) {
      throw new IllegalArgumentException("A dependency has at least one client and one supplier.");
    }
    return List.copyOf(ends);
  }

  /**
   * Creates the dependency that a label gives, between a client and a supplier: its kind and its name.
   *
   * @param id the identifier, unique in the project, positive.
   * @param client the client.
   * @param supplier the supplier.
   * @param label the label: an optional keyword, in guillemets or alone, then the name.
   *
   * @return the dependency of the kind of the keyword, a plain dependency named by the label otherwise.
   *
   * @throws IllegalArgumentException if the identifier is not positive.
   * @throws NullPointerException if a classifier or the label is {@code null}.
   */
  public static Dependency of(final int id, final Classifier client, final Classifier supplier, final String label) {
    return of(id, List.of(client), List.of(supplier), label);
  }

  /**
   * Creates the dependency that a label gives, between clients and suppliers.
   *
   * @param id the identifier, unique in the project, positive.
   * @param clients the clients, at least one.
   * @param suppliers the suppliers, at least one.
   * @param label the label: an optional keyword, in guillemets or alone, then the name.
   *
   * @return the dependency of the kind of the keyword, a plain dependency named by the label otherwise; the name of a
   *         plain dependency is the label without its guillemets.
   */
  static Dependency of(final int id, final List<Classifier> clients, final List<Classifier> suppliers,
                       final String label) {
    final String text = label.strip();
    String keyword = text;
    String rest = "";
    if (text.startsWith(OPEN) && text.contains(CLOSE)) {
      keyword = text.substring(OPEN.length(), text.indexOf(CLOSE)).strip();
      rest = text.substring(text.indexOf(CLOSE) + CLOSE.length()).strip();
    }
    final Dependency dependency = ofKeyword(id, clients, suppliers, keyword.toLowerCase(Locale.ROOT));
    dependency.name = dependency.getClass() == Dependency.class ? (keyword + " " + rest).strip() : rest;
    return dependency;
  }

  /**
   * Creates the dependency of a keyword.
   *
   * @param id the identifier.
   * @param clients the clients.
   * @param suppliers the suppliers.
   * @param keyword the keyword, in lower case, without guillemets.
   *
   * @return the dependency of the kind of the keyword, a plain dependency if it is not one.
   */
  private static Dependency ofKeyword(final int id, final List<Classifier> clients, final List<Classifier> suppliers,
                                      final String keyword) {
    return switch (keyword) {
      case Usage.KEYWORD -> new Usage(id, clients, suppliers, null);
      case Abstraction.KEYWORD -> Abstraction.create(id, clients, suppliers, null);
      case Realization.KEYWORD -> new Realization(id, clients, suppliers);
      case Substitution.KEYWORD -> new Substitution(id, clients, suppliers);
      default -> StandardStereotype.of(keyword).map(stereotype -> stereotype.ofUsage()
          ? (Dependency) new Usage(id, clients, suppliers, stereotype)
          : Abstraction.create(id, clients, suppliers, stereotype))
          .orElseGet(() -> new Dependency(id, clients, suppliers));
    };
  }

  /**
   * Returns the keyword of the kind of the dependency, or of its stereotype.
   *
   * @return the keyword without guillemets, empty for a plain dependency or a realization.
   */
  public String getKeyword() {
    return "";
  }

  /**
   * Returns the label shown on the line and edited: the keyword in guillemets, then the name.
   *
   * @return e.g. {@code «use»}, {@code «Call» print} or {@code friend}; empty without keyword nor name.
   */
  public String getLabel() {
    final String keyword = getKeyword().isEmpty() ? "" : (OPEN + getKeyword() + CLOSE);
    return (keyword + " " + name).strip();
  }

  /**
   * Returns the name, the name shown in the tree of the project.
   *
   * @return the name, possibly empty.
   */
  @Override
  public String getName() {
    return name;
  }

  /**
   * Renames the dependency.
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
   * Returns the clients.
   *
   * @return the clients, at least one, unmodifiable.
   */
  public List<Classifier> getClients() {
    return List.copyOf(clients);
  }

  /**
   * Returns the suppliers.
   *
   * @return the suppliers, at least one, unmodifiable.
   */
  public List<Classifier> getSuppliers() {
    return List.copyOf(suppliers);
  }

  /**
   * Returns the classifiers joined: the clients, then the suppliers.
   *
   * @return the classifiers, unmodifiable.
   */
  @Override
  public final List<Classifier> getClassifiers() {
    final List<Classifier> classifiers = new ArrayList<>(clients);
    classifiers.addAll(suppliers);
    return List.copyOf(classifiers);
  }

  /**
   * Returns the first client, the source of the line.
   *
   * @return the client.
   */
  @Override
  public Classifier getSource() {
    return clients.getFirst();
  }

  /**
   * Returns the first supplier, the target of the line.
   *
   * @return the supplier.
   */
  @Override
  public Classifier getTarget() {
    return suppliers.getFirst();
  }

  /**
   * Changes the first client.
   *
   * @param newSource the client.
   *
   * @throws ModelException with {@link ValidationError#UNKNOWN_ELEMENT} if the dependency is in a model that does not
   *     hold the client.
   */
  public void setSource(final Classifier newSource) {
    checkKnown(newSource);
    checkEnds(newSource, getTarget());
    clients.set(0, newSource);
    changed();
  }

  /**
   * Changes the first supplier.
   *
   * @param newTarget the supplier.
   *
   * @throws ModelException with {@link ValidationError#UNKNOWN_ELEMENT} if the dependency is in a model that does not
   *     hold the supplier.
   */
  public void setTarget(final Classifier newTarget) {
    checkKnown(newTarget);
    checkEnds(getSource(), newTarget);
    suppliers.set(0, newTarget);
    changed();
  }

  /**
   * Checks the kinds of a new client and a new supplier, for a kind of dependency that restricts them.
   *
   * @param client the client.
   * @param supplier the supplier.
   *
   * @throws ModelException if the kind of dependency does not accept them.
   */
  void checkEnds(final Classifier client, final Classifier supplier) {
    // A dependency joins any classifiers.
  }

  /**
   * Exchanges the clients and the suppliers.
   *
   * @throws ModelException if the kind of dependency does not accept the exchanged ends.
   */
  public void reverse() {
    checkEnds(getTarget(), getSource());
    final List<Classifier> former = List.copyOf(clients);
    clients.clear();
    clients.addAll(suppliers);
    suppliers.clear();
    suppliers.addAll(former);
    changed();
  }

  /**
   * Replaces a classifier among the clients and the suppliers, without check.
   *
   * @param classifier the classifier replaced.
   * @param replacement the classifier that replaces it.
   */
  @Override
  final void replaceClassifier(final Classifier classifier, final SimpleClassifier replacement) {
    clients.replaceAll(client -> client == classifier ? replacement : client);
    suppliers.replaceAll(supplier -> supplier == classifier ? replacement : supplier);
  }

}
