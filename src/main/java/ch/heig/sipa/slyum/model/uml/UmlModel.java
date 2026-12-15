package ch.heig.sipa.slyum.model.uml;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;

/**
 * A model of UML 2.5.1 (§12.2, Model): the root package of its elements, its classifiers, its relationships and its
 * packages, shown by one or several diagrams of the project. A project holds one or several models, each known by its
 * identifier among the models of the project ({@link #getId()}) and by its name.
 *
 * <p><b>Integrity</b>: a relation joins classifiers of the model only, and an association class refers to an
 * association of the model; {@link #add(Element)} rejects an element that breaks it. {@link #remove(Element)}
 * keeps it by removing, with a classifier, the relations that join it, with an association, its association class
 * (as Slyum 5.x), and with a package, the elements it owns.</p>
 *
 * <p><b>Identifiers</b>: the identifiers of the elements are unique in the project ({@link Identifiers}), given by
 * {@link #nextId()}. A model alone counts its own: an element added with a larger identifier (read from a file)
 * moves the counter beyond it; a project shares its space with its models ({@link #useIdentifiers}).</p>
 *
 * <p>Not thread-safe: confined to the JavaFX Application Thread, or to the thread that reads or writes it.</p>
 */
public final class UmlModel {

  /** The identifier of the first model of a project, and of a model created without one. */
  public static final int DEFAULT_ID = 1;

  /** The identifier of the model among the models of its project. */
  private final int id;
  /** The elements, by identifier, in the order they were added. */
  private final Map<Integer, Element> elements = new LinkedHashMap<>();
  /** The listeners; a listener may register another one while it is notified. */
  private final List<ModelListener> listeners = new CopyOnWriteArrayList<>();
  /** The largest identifier given or added so far, for the model alone. */
  private int lastId;
  /** The space of the identifiers of the project, or {@code null} for the model alone. */
  private Identifiers identifiers;
  /** The name of the model, possibly empty. */
  private String name = "";

  /**
   * Creates an empty model, the first one of a project ({@link #DEFAULT_ID}).
   */
  public UmlModel() {
    this(DEFAULT_ID);
  }

  /**
   * Creates an empty model.
   *
   * @param id the identifier of the model among the models of its project, positive.
   *
   * @throws IllegalArgumentException if the identifier is not positive.
   */
  public UmlModel(final int id) {
    if (id <= 0) {
      throw new IllegalArgumentException("The identifier of a model must be positive.");
    }
    this.id = id;
  }

  /**
   * Returns the identifier of the model among the models of its project.
   *
   * @return the identifier, positive.
   */
  public int getId() {
    return id;
  }

  /**
   * Returns the name of the model.
   *
   * @return the name, possibly empty.
   */
  public String getName() {
    return name;
  }

  /**
   * Renames the model.
   *
   * @param newName the name, possibly empty.
   *
   * @throws NullPointerException if the name is {@code null}.
   */
  public void setName(final String newName) {
    name = Objects.requireNonNull(newName, "name").strip();
    listeners.forEach(ModelListener::modelChanged);
  }

  /**
   * Makes the model use the identifiers of its project, shared by every model and note of the project.
   *
   * @param shared the identifiers of the project.
   *
   * @throws NullPointerException if the identifiers are {@code null}.
   */
  public void useIdentifiers(final Identifiers shared) {
    identifiers = Objects.requireNonNull(shared, "identifiers");
  }

  /**
   * Returns a new identifier, unique in the project of the model, or in the model alone.
   *
   * @return the next free identifier.
   */
  public int nextId() {
    if (identifiers != null) {
      return identifiers.next();
    }
    lastId++;
    return lastId;
  }

  /**
   * Returns the largest identifier of the elements of the model.
   *
   * @return the largest identifier, 0 for an empty model.
   */
  public int maxId() {
    return elements.keySet().stream().mapToInt(Integer::intValue).max().orElse(0);
  }

  /**
   * Registers a listener of the changes.
   *
   * @param listener the listener.
   */
  public void addListener(final ModelListener listener) {
    listeners.add(Objects.requireNonNull(listener, "listener"));
  }

  /**
   * Unregisters a listener.
   *
   * @param listener the listener.
   */
  public void removeListener(final ModelListener listener) {
    listeners.remove(listener);
  }

  /**
   * Adds an element.
   *
   * @param element the element, not in a model, whose classifiers (and association, for an association class) are
   *                in this model.
   * @param <T> the type of the element.
   *
   * @return the element itself.
   *
   * @throws ModelException with {@link ValidationError#DUPLICATE_ELEMENT} if the element is in a model or its
   *                        identifier is taken in the model or in its project, {@link ValidationError#UNKNOWN_ELEMENT}
   *                        if it refers to an element outside this model, its package included,
   *                        {@link ValidationError#INHERITANCE_CYCLE} if it is a generalization whose parent already
   *                        inherits from its child, or
   *                        {@link ValidationError#ASSOCIATION_CLASS_SPECIALIZED_END} if it is a generalization that
   *                        would make an end of the association of an association class specialize it (a new
   *                        association class has no specialization yet).
   */
  public <T extends Element> T add(final T element) {
    checkNew(element);
    if (element instanceof Generalization generalization) {
      checkGeneralization(generalization);
    }
    if (element instanceof Nesting nesting) {
      checkNesting(nesting.getNestedClassifier(), nesting.getNestingClassifier(), null);
    }
    elements.put(element.getId(), element);
    element.setModel(this);
    if (element instanceof AssociationClass associationClass) {
      associationClass.getAssociation().setModel(this);
    }
    lastId = Math.max(lastId, element.getId());
    listeners.forEach(listener -> listener.elementAdded(element));
    return element;
  }

  /**
   * Checks that an element can join the model: it is in no model, its identifier is free in the model and in its
   * project, and the elements it refers to are in the model.
   *
   * @param element the element.
   *
   * @throws ModelException as {@link #add}, with {@link ValidationError#DUPLICATE_ELEMENT} or
   *                        {@link ValidationError#UNKNOWN_ELEMENT}.
   */
  private void checkNew(final Element element) {
    if (element.getModel() != null || elements.containsKey(element.getId())
        || (identifiers != null && identifiers.isUsed(element.getId()))) {
      throw new ModelException(ValidationError.DUPLICATE_ELEMENT);
    }
    if (!references(element).stream().allMatch(this::contains)) {
      throw new ModelException(ValidationError.UNKNOWN_ELEMENT);
    }
  }

  /**
   * Checks a new generalization: it closes no cycle and makes no end of the association of an association class
   * specialize it.
   *
   * @param generalization the generalization.
   *
   * @throws ModelException as {@link #add}, with {@link ValidationError#INHERITANCE_CYCLE} or
   *                        {@link ValidationError#ASSOCIATION_CLASS_SPECIALIZED_END}.
   */
  private void checkGeneralization(final Generalization generalization) {
    if (inherits(generalization.getGeneral(), generalization.getSpecific(), null)) {
      throw new ModelException(ValidationError.INHERITANCE_CYCLE);
    }
    if (specializesAssociationClass(generalization.getSpecific(), generalization.getGeneral(), null)) {
      throw new ModelException(ValidationError.ASSOCIATION_CLASS_SPECIALIZED_END);
    }
  }

  /**
   * Removes an element, with the elements that depend on it: the relations that join a classifier, the association
   * class of an association, the elements owned by a package.
   *
   * @param element the element.
   *
   * @return the elements removed, the dependent ones first; empty if the element is not in the model.
   */
  public List<Element> remove(final Element element) {
    final List<Element> removed = new ArrayList<>();
    removeWithDependents(element, removed);
    return List.copyOf(removed);
  }

  /**
   * Removes an element after the elements that depend on it.
   *
   * @param element the element.
   * @param removed receives the elements removed, in order.
   */
  private void removeWithDependents(final Element element, final List<Element> removed) {
    if (!contains(element)) {
      return;
    }
    for (final Element dependent : dependentsOf(element)) {
      removeWithDependents(dependent, removed);
    }
    elements.remove(element.getId());
    element.setModel(null);
    if (element instanceof AssociationClass associationClass) {
      associationClass.getAssociation().setModel(null);
    }
    removed.add(element);
    listeners.forEach(listener -> listener.elementRemoved(element));
  }

  /**
   * Returns the elements that cannot stay in the model without an element.
   *
   * @param element the element.
   *
   * @return the relations that join a classifier (an n-ary association only if it would keep fewer than three ends),
   *         the association class of an association, the elements owned by a package.
   */
  private List<Element> dependentsOf(final Element element) {
    final List<Element> dependents = new ArrayList<>();
    for (final Element candidate : List.copyOf(elements.values())) {
      if (dependsOn(candidate, element)) {
        dependents.add(candidate);
      }
    }
    return dependents;
  }

  /**
   * Tells whether an element cannot stay in the model without another one; an n-ary association that keeps at least
   * three ends without the classifier loses its end instead.
   *
   * @param candidate the element that may depend on the other one.
   * @param element the element removed.
   *
   * @return {@code true} if the candidate is owned by the element, is the association class of the element, an n-ary
   *         association that would keep fewer than three ends, or another relation that joins the element.
   */
  private static boolean dependsOn(final Element candidate, final Element element) {
    if (candidate.getNamespace() == element) {
      return true;
    }
    return switch (candidate) {
      case Constraint constraint -> constraint.getConstrainedElements().contains(element) && constraint.loses(element);
      case GeneralizationSet set -> dependsOn(set, element);
      case TemplateBinding binding -> binding.involves(element);
      case AssociationClass associationClass -> dependsOn(associationClass.getAssociation(), element);
      case Relationship relationship -> dependsOn(relationship, element);
      default -> false;
    };
  }

  /**
   * Tells whether a generalization set depends on an element removed: one of its generalizations, or its powertype,
   * and the set would lose its last generalization ({@link GeneralizationSet#loses}).
   *
   * @param set the generalization set.
   * @param element the element removed.
   *
   * @return {@code true} if the set must be removed with the element.
   */
  private static boolean dependsOn(final GeneralizationSet set, final Element element) {
    return (set.getGeneralizations().contains(element) || set.getPowertype() == element) && set.loses(element);
  }

  /**
   * Tells whether a relation, or the association of an association class, depends on a classifier removed: it joins
   * the classifier, and an n-ary association would keep fewer than three ends without it ({@link #loses}).
   *
   * @param relationship the relation.
   * @param element the element removed.
   *
   * @return {@code true} if the relation must be removed with the element.
   */
  private static boolean dependsOn(final Relationship relationship, final Element element) {
    if (!(element instanceof Classifier classifier) || !relationship.involves(classifier)) {
      return false;
    }
    return !(relationship instanceof Multi multi) || loses(multi, classifier);
  }

  /**
   * Removes an end of an n-ary association that keeps enough ends without it.
   *
   * @param multi the n-ary association, which involves the classifier.
   * @param classifier the classifier removed.
   *
   * @return {@code true} if the association would keep fewer than three ends and must be removed with the
   *         classifier, {@code false} if its end of the classifier has been removed.
   */
  private static boolean loses(final Multi multi, final Classifier classifier) {
    if (multi.getMemberEnds().size() <= Multi.MIN_ENDS) {
      return true;
    }
    multi.removeEntity(classifier);
    return false;
  }

  /**
   * Returns the elements an element refers to.
   *
   * @param element the element.
   *
   * @return its package, the classifiers of a relation, the association of an association class.
   */
  private static List<Element> references(final Element element) {
    final List<Element> referred = new ArrayList<>();
    switch (element) {
      case AssociationClass associationClass -> referred.addAll(associationClass.getAssociation().getClassifiers());
      case Relationship relationship -> referred.addAll(relationship.getClassifiers());
      case Constraint constraint -> referred.addAll(constraint.getConstrainedElements());
      case GeneralizationSet set -> referred.addAll(references(set));
      case TemplateBinding binding -> referred.addAll(List.of(binding.getBound(), binding.getTemplate()));
      default -> {
        // A classifier or a package refers to its package only.
      }
    }
    if (element.getNamespace() != null) {
      referred.add(element.getNamespace());
    }
    return referred;
  }

  /**
   * Returns the elements a generalization set refers to.
   *
   * @param set the generalization set.
   *
   * @return its generalizations, then its powertype if it has one.
   */
  private static List<Element> references(final GeneralizationSet set) {
    final List<Element> referred = new ArrayList<>(set.getGeneralizations());
    if (set.getPowertype() != null) {
      referred.add(set.getPowertype());
    }
    return referred;
  }

  /**
   * Changes the label of a dependency of the model: its name, and its kind when the label starts with the keyword of
   * another kind ({@link Dependency#of}); the label of an interface realization is its name only. A dependency of
   * another kind replaces it then, under its identifier, with its ends and its package, so that the diagrams keep its
   * line.
   *
   * @param dependency the dependency, of this model.
   * @param label the label: an optional keyword, then the name.
   *
   * @return the dependency with the new label: the same one if its kind does not change, its replacement otherwise,
   *     constrained by the same constraints.
   *
   * @throws ModelException with {@link ValidationError#UNKNOWN_ELEMENT} if the dependency is not in the model.
   * @throws NullPointerException if the label is {@code null}.
   */
  public Dependency relabel(final Dependency dependency, final String label) {
    if (!contains(dependency)) {
      throw new ModelException(ValidationError.UNKNOWN_ELEMENT);
    }
    if (dependency instanceof InterfaceRealization) {
      dependency.setName(label);
      return dependency;
    }
    final Dependency relabelled = Dependency.of(dependency.getId(), dependency.getClients(),
                                                dependency.getSuppliers(), label);
    if (relabelled.getClass() == dependency.getClass() && relabelled.getKeyword().equals(dependency.getKeyword())) {
      dependency.setName(relabelled.getName());
      return dependency;
    }
    relabelled.setNamespace(dependency.getNamespace());
    elements.put(dependency.getId(), relabelled);
    dependency.setModel(null);
    relabelled.setModel(this);
    elementsOf(Constraint.class).forEach(constraint -> constraint.replaceElement(dependency, relabelled));
    listeners.forEach(listener -> listener.elementChanged(relabelled));
    return relabelled;
  }

  /**
   * Makes a class of the model the association class of a binary association (alpha 2 feedback): the class is
   * replaced, under its identifier, by an association class with its name, its visibility, its abstraction and its
   * members, whose association takes the ends of the binary association; the binary association leaves the model
   * (the association class is one element, decided by the maintainer on 2026-12-11), its name with it. Every relation
   * and constraint of the class or of the association is attached to the association class instead; the diagrams,
   * which know the class by its identifier, keep its place ({@code Project.attach} moves the line of the
   * association).
   *
   * @param entity the class, of this model, not an association class.
   * @param association the binary association, of this model.
   *
   * @return the association class, in place of the class.
   *
   * @throws ModelException with {@link ValidationError#UNKNOWN_ELEMENT} if the class or the association is not in the
   *     model, with {@link ValidationError#ASSOCIATION_CLASS_TAKEN} if the class is an association class already,
   *     with {@link ValidationError#ASSOCIATION_CLASS_CYCLE} if the class would be an end of its association,
   *     directly or through the association of another association class, with
   *     {@link ValidationError#ASSOCIATION_CLASS_SPECIALIZED_END} if an end of the association specializes the class;
   *     the model is then unchanged.
   */
  public AssociationClass attach(final UmlClass entity, final Binary association) {
    check(entity, association);
    final List<Relationship> relationships = relationshipsOf(entity);
    final AssociationClass replacement = entity.copyClassInto(new AssociationClass(entity.getId(), entity.getName(),
                                                                              association));
    replacement.setNamespace(entity.getNamespace());
    elements.put(entity.getId(), replacement);
    entity.setModel(null);
    replacement.setModel(this);
    replacement.getAssociation().setModel(this);
    relationships.forEach(relation -> relation.replaceClassifier(entity, replacement));
    elementsOf(Constraint.class).forEach(constraint -> {
      constraint.replaceElement(entity, replacement);
      constraint.replaceElement(association, replacement);
    });
    elementsOf(GeneralizationSet.class).forEach(set -> set.replaceClassifier(entity, replacement));
    elementsOf(TemplateBinding.class).forEach(binding -> binding.replaceClassifier(entity, replacement));
    elements.remove(association.getId());
    association.setModel(null);
    listeners.forEach(listener -> listener.elementChanged(replacement));
    listeners.forEach(listener -> listener.elementRemoved(association));
    return replacement;
  }

  /**
   * Checks that a class can become the association class of a binary association, before anything changes.
   *
   * @param entity the class.
   * @param association the binary association.
   *
   * @throws ModelException as {@link #attach}.
   */
  public void check(final UmlClass entity, final Binary association) {
    if (!contains(entity) || !contains(association)) {
      throw new ModelException(ValidationError.UNKNOWN_ELEMENT);
    }
    if (entity instanceof AssociationClass) {
      throw new ModelException(ValidationError.ASSOCIATION_CLASS_TAKEN);
    }
    if (association.getClassifiers().stream().anyMatch(end -> AssociationClass.reaches(end, entity))) {
      throw new ModelException(ValidationError.ASSOCIATION_CLASS_CYCLE);
    }
    if (association.getClassifiers().stream().anyMatch(end -> specializes(end, entity))) {
      throw new ModelException(ValidationError.ASSOCIATION_CLASS_SPECIALIZED_END);
    }
  }

  /**
   * Tells whether an element is in this model.
   *
   * @param element the element.
   *
   * @return {@code true} if the element belongs to this model.
   */
  public boolean contains(final Element element) {
    return elements.get(element.getId()) == element;
  }

  /**
   * Returns an element by its identifier.
   *
   * @param id the identifier.
   *
   * @return the element, or nothing if no element has this identifier.
   */
  public Optional<Element> find(final int id) {
    return Optional.ofNullable(elements.get(id));
  }

  /**
   * Returns an element of a given kind by its identifier.
   *
   * @param id the identifier.
   * @param type the kind of element looked for.
   * @param <T> the kind of element.
   *
   * @return the element, or nothing if no element of that kind has this identifier.
   */
  public <T extends Element> Optional<T> find(final int id, final Class<T> type) {
    return find(id).filter(type::isInstance).map(type::cast);
  }

  /**
   * Returns every element.
   *
   * @return the elements, in the order they were added, unmodifiable.
   */
  public List<Element> getElements() {
    return List.copyOf(elements.values());
  }

  /**
   * Returns the elements owned by a package, or by the model itself.
   *
   * @param namespace the package, or {@code null} for the model.
   *
   * @return the elements whose namespace is the package, in the order they were added, unmodifiable.
   */
  public List<Element> ownedElements(final UmlPackage namespace) {
    return elements.values().stream().filter(element -> element.getNamespace() == namespace).toList();
  }

  /**
   * Returns the classifiers.
   *
   * @return the classifiers, in the order they were added, unmodifiable.
   */
  public List<Classifier> getClassifiers() {
    return elementsOf(Classifier.class);
  }

  /**
   * Returns the relations.
   *
   * @return the relations, in the order they were added, unmodifiable.
   */
  public List<Relationship> getRelationships() {
    return elementsOf(Relationship.class);
  }

  /**
   * Returns the elements of a type.
   *
   * @param type the type of the elements.
   * @param <T> the type of the elements.
   *
   * @return the elements of this type, in the order they were added, unmodifiable.
   */
  public <T extends Element> List<T> elementsOf(final Class<T> type) {
    return elements.values().stream().filter(type::isInstance).map(type::cast).toList();
  }

  /**
   * Returns the relations that join a classifier.
   *
   * @param classifier the classifier.
   *
   * @return the relations of the classifier, in the order they were added, unmodifiable.
   */
  public List<Relationship> relationshipsOf(final Classifier classifier) {
    return getRelationships().stream().filter(relation -> relation.involves(classifier)).toList();
  }

  /**
   * Returns the direct parents of a classifier: the general classifiers of its generalizations and the interfaces it
   * realizes ({@link Specialization}).
   *
   * @param classifier the classifier.
   *
   * @return the general classifiers, unmodifiable.
   */
  public List<SimpleClassifier> generalsOf(final Classifier classifier) {
    return specializations().filter(specialization -> specialization.getSpecific() == classifier)
                            .map(Specialization::getGeneral).toList();
  }

  /**
   * Returns the direct children of a classifier: the specific classifiers of its generalizations and the classes that
   * realize it, for an interface ({@link Specialization}).
   *
   * @param classifier the classifier.
   *
   * @return the specific classifiers, unmodifiable.
   */
  public List<SimpleClassifier> specificsOf(final Classifier classifier) {
    return specializations().filter(specialization -> specialization.getGeneral() == classifier)
                            .map(Specialization::getSpecific).toList();
  }

  /**
   * Returns the class or the interface in which a classifier is nested (UML 2.5.1, §9.2, {@code nestedClassifier}).
   *
   * @param classifier the classifier.
   *
   * @return the enclosing classifier, or nothing if the classifier is not nested.
   */
  public Optional<Classifier> nestingOf(final Classifier classifier) {
    return elementsOf(Nesting.class).stream().filter(nesting -> nesting.getNestedClassifier() == classifier)
                                    .map(Nesting::getNestingClassifier).findFirst();
  }

  /**
   * Returns the classifiers nested in a class or an interface.
   *
   * @param classifier the enclosing classifier.
   *
   * @return the nested classifiers, in the order their nestings were added, unmodifiable.
   */
  public List<Classifier> nestedOf(final Classifier classifier) {
    return elementsOf(Nesting.class).stream().filter(nesting -> nesting.getNestingClassifier() == classifier)
                                    .map(Nesting::getNestedClassifier).toList();
  }

  /**
   * Checks the nesting of a classifier against the other nestings of the model, so that the ownership stays a tree:
   * the enclosing classifier is a class or an interface, the nested classifier has no other enclosing classifier, and
   * the enclosing classifier is not the nested one nor nested in it, directly or through other classifiers (a walk up
   * the enclosing classifiers, which ends since the other nestings form a tree).
   *
   * @param nested the nested classifier.
   * @param nesting the enclosing classifier.
   * @param ignored the nesting being changed, left out of the check, or {@code null} for a new one.
   *
   * @throws ModelException with {@link ValidationError#NESTING_OWNER} if the enclosing classifier is not a class nor an
   *     interface, or if another nesting already encloses the nested classifier; with
   *     {@link ValidationError#NESTING_CYCLE} if the nesting would close a cycle.
   */
  void checkNesting(final Classifier nested, final Classifier nesting, final Nesting ignored) {
    final List<Nesting> others = elementsOf(Nesting.class).stream().filter(other -> other != ignored).toList();
    if (!(nesting instanceof SimpleClassifier)
        || others.stream().anyMatch(other -> other.getNestedClassifier() == nested)) {
      throw new ModelException(ValidationError.NESTING_OWNER);
    }
    Classifier current = nesting;
    while (current != null) {
      if (current == nested) {
        throw new ModelException(ValidationError.NESTING_CYCLE);
      }
      final Classifier walked = current;
      current = others.stream().filter(other -> other.getNestedClassifier() == walked)
                      .map(Nesting::getNestingClassifier).findFirst().orElse(null);
    }
  }

  /**
   * Returns the generalizations and the interface realizations of the model.
   *
   * @return the specializations, in the order they were added.
   */
  private Stream<Specialization> specializations() {
    return elements.values().stream().filter(Specialization.class::isInstance).map(Specialization.class::cast);
  }

  /**
   * Tells whether a classifier inherits from another one through the generalizations of the model, directly or
   * through other classifiers: a depth-first walk from the classifier up its parents, each classifier visited once, so
   * that it ends even on a model that would hold a cycle.
   *
   * @param from the classifier whose ancestors are looked for.
   * @param ancestor the ancestor looked for.
   * @param ignored a generalization not followed (the one being changed), or {@code null}.
   *
   * @return {@code true} if the ancestor is reached.
   */
  boolean inherits(final SimpleClassifier from, final SimpleClassifier ancestor, final Generalization ignored) {
    final List<Generalization> generalizations = elementsOf(Generalization.class);
    final Set<SimpleClassifier> visited = new HashSet<>();
    final Deque<SimpleClassifier> pending = new ArrayDeque<>(List.of(from));
    while (!pending.isEmpty()) {
      final SimpleClassifier current = pending.pop();
      for (final Generalization generalization : generalizations) {
        if (generalization == ignored || generalization.getSpecific() != current) {
          continue;
        }
        if (generalization.getGeneral() == ancestor) {
          return true;
        }
        if (visited.add(generalization.getGeneral())) {
          pending.push(generalization.getGeneral());
        }
      }
    }
    return false;
  }

  /**
   * Tells whether a classifier specializes a class through the generalizations of the model, directly or through other
   * classifiers.
   *
   * @param classifier the classifier, an end of an association.
   * @param ancestor the class, an association class or a class about to become one.
   *
   * @return {@code true} if the classifier is a class or an interface that inherits from the class; an enumeration
   *         inherits from nothing.
   */
  boolean specializes(final Classifier classifier, final UmlClass ancestor) {
    return classifier instanceof SimpleClassifier simple && inherits(simple, ancestor, null);
  }

  /**
   * Tells whether a generalization would make an end of the association of an association class specialize it (UML
   * 2.5.1, §11.8.2.4, AssociationClass {@code cannot_be_defined}): for each association class reached from the parent
   * (the parent itself or one of its ancestors), whether an end of its association is the child or one of its
   * descendants. The other generalizations of the model are acyclic, so that the new one adds exactly these paths.
   *
   * @param child the specialized classifier of the generalization.
   * @param parent the general classifier of the generalization.
   * @param ignored a generalization not followed (the one being changed), or {@code null}.
   *
   * @return {@code true} if the generalization would break the rule.
   */
  boolean specializesAssociationClass(final SimpleClassifier child, final SimpleClassifier parent,
                                      final Generalization ignored) {
    for (final AssociationClass associationClass : elementsOf(AssociationClass.class)) {
      if (parent != associationClass && !inherits(parent, associationClass, ignored)) {
        continue;
      }
      for (final Classifier end : associationClass.getAssociation().getClassifiers()) {
        if (end == child || (end instanceof SimpleClassifier simple && inherits(simple, child, ignored))) {
          return true;
        }
      }
    }
    return false;
  }

  /**
   * Reports a change of an element to the listeners.
   *
   * @param element the element changed.
   */
  void fireChanged(final Element element) {
    listeners.forEach(listener -> listener.elementChanged(element));
  }

}
