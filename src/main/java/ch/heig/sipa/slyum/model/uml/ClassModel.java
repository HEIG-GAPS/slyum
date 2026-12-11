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

/**
 * The model of the class diagrams of UML 2.5.1: its classifiers and its relations, identified by numbers unique in
 * the model, shown by one or several diagrams of the project.
 *
 * <p><b>Integrity</b>: a relation joins classifiers of the model only, and an association class refers to an
 * association of the model; {@link #add(UmlElement)} rejects an element that breaks it. {@link #remove(UmlElement)}
 * keeps it by removing, with a classifier, the relations that join it, and with an association, its association
 * class (as Slyum 5.x).</p>
 *
 * <p><b>Identifiers</b>: {@link #nextId()} gives the next free identifier; an element added with a larger identifier
 * (read from a file) moves the counter beyond it.</p>
 *
 * <p>Not thread-safe: confined to the JavaFX Application Thread, or to the thread that reads or writes it.</p>
 */
public final class ClassModel {

  /** The elements, by identifier, in the order they were added. */
  private final Map<Integer, UmlElement> elements = new LinkedHashMap<>();
  /** The listeners; a listener may register another one while it is notified. */
  private final List<ModelListener> listeners = new CopyOnWriteArrayList<>();
  /** The largest identifier given or added so far. */
  private int lastId;

  /**
   * Creates an empty model.
   */
  public ClassModel() {
    // The model starts empty: no element and no listener.
  }

  /**
   * Returns a new identifier, unique in the model.
   *
   * @return the next free identifier.
   */
  public int nextId() {
    lastId++;
    return lastId;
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
   *                        identifier is taken, {@link ValidationError#UNKNOWN_ELEMENT} if it refers to an element
   *                        outside this model, {@link ValidationError#INHERITANCE_CYCLE} if it is a
   *                        generalization whose parent already inherits from its child, or
   *                        {@link ValidationError#ASSOCIATION_CLASS_SPECIALIZED_END} if it is a generalization that
   *                        would make an end of the association of an association class specialize it (a new
   *                        association class has no specialization yet).
   */
  public <T extends UmlElement> T add(final T element) {
    if (element.getModel() != null || elements.containsKey(element.getId())) {
      throw new ModelException(ValidationError.DUPLICATE_ELEMENT);
    }
    if (!references(element).stream().allMatch(this::contains)) {
      throw new ModelException(ValidationError.UNKNOWN_ELEMENT);
    }
    if (element instanceof Inheritance inheritance && inherits(inheritance.getParent(), inheritance.getChild(), null)) {
      throw new ModelException(ValidationError.INHERITANCE_CYCLE);
    }
    if (element instanceof Inheritance inheritance
        && specializesAssociationClass(inheritance.getChild(), inheritance.getParent(), null)) {
      throw new ModelException(ValidationError.ASSOCIATION_CLASS_SPECIALIZED_END);
    }
    elements.put(element.getId(), element);
    element.setModel(this);
    lastId = Math.max(lastId, element.getId());
    listeners.forEach(listener -> listener.elementAdded(element));
    return element;
  }

  /**
   * Removes an element, with the elements that depend on it: the relations that join a classifier, the association
   * class of an association.
   *
   * @param element the element.
   *
   * @return the elements removed, the dependent ones first; empty if the element is not in the model.
   */
  public List<UmlElement> remove(final UmlElement element) {
    final List<UmlElement> removed = new ArrayList<>();
    removeWithDependents(element, removed);
    return List.copyOf(removed);
  }

  /**
   * Removes an element after the elements that depend on it.
   *
   * @param element the element.
   * @param removed receives the elements removed, in order.
   */
  private void removeWithDependents(final UmlElement element, final List<UmlElement> removed) {
    if (!contains(element)) {
      return;
    }
    for (final UmlElement dependent : dependentsOf(element)) {
      removeWithDependents(dependent, removed);
    }
    elements.remove(element.getId());
    element.setModel(null);
    removed.add(element);
    listeners.forEach(listener -> listener.elementRemoved(element));
  }

  /**
   * Returns the elements that cannot stay in the model without an element.
   *
   * @param element the element.
   *
   * @return the relations that join a classifier (an n-ary association only if it would keep fewer than three ends),
   *         the association class of an association.
   */
  private List<UmlElement> dependentsOf(final UmlElement element) {
    final List<UmlElement> dependents = new ArrayList<>();
    for (final UmlElement candidate : List.copyOf(elements.values())) {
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
   * @return {@code true} if the candidate is the association class of the element, an n-ary association that would
   *         keep fewer than three ends, or another relation that joins the element.
   */
  private static boolean dependsOn(final UmlElement candidate, final UmlElement element) {
    return switch (candidate) {
      case AssociationClass associationClass -> associationClass.getAssociation() == element;
      case Multi multi -> element instanceof Entity entity && multi.involves(entity) && loses(multi, entity);
      case Relation relation -> element instanceof Entity entity && relation.involves(entity);
      default -> false;
    };
  }

  /**
   * Removes an end of an n-ary association that keeps enough ends without it.
   *
   * @param multi the n-ary association, which involves the classifier.
   * @param entity the classifier removed.
   *
   * @return {@code true} if the association would keep fewer than three ends and must be removed with the
   *         classifier, {@code false} if its end of the classifier has been removed.
   */
  private static boolean loses(final Multi multi, final Entity entity) {
    if (multi.getRoles().size() <= Multi.MIN_ENDS) {
      return true;
    }
    multi.removeEntity(entity);
    return false;
  }

  /**
   * Returns the elements an element refers to.
   *
   * @param element the element.
   *
   * @return the classifiers of a relation, the association of an association class; empty for another element.
   */
  private static List<UmlElement> references(final UmlElement element) {
    return switch (element) {
      case AssociationClass associationClass -> List.of(associationClass.getAssociation());
      case Relation relation -> List.copyOf(relation.getEntities());
      default -> List.of();
    };
  }

  /**
   * Makes a class of the model the association class of a binary association (alpha 2 feedback): the class is
   * replaced, under its identifier, by an association class with its name, its visibility, its abstraction and its
   * members, and every relation of the class is attached to the association class instead; the diagrams, which know
   * the class by its identifier, keep its place.
   *
   * @param entity the class, of this model, not an association class.
   * @param association the binary association, of this model.
   *
   * @return the association class, in place of the class.
   *
   * @throws ModelException with {@link ValidationError#UNKNOWN_ELEMENT} if the class or the association is not in the
   *     model, with {@link ValidationError#ASSOCIATION_CLASS_TAKEN} if the class is an association class already or
   *     if the association has one, with {@link ValidationError#ASSOCIATION_CLASS_CYCLE} if the class would be an end
   *     of its association, directly or through the association of another association class, with
   *     {@link ValidationError#ASSOCIATION_CLASS_SPECIALIZED_END} if an end of the association specializes the class;
   *     the model is then unchanged.
   */
  public AssociationClass attach(final ClassEntity entity, final Binary association) {
    if (!contains(entity) || !contains(association)) {
      throw new ModelException(ValidationError.UNKNOWN_ELEMENT);
    }
    if (entity instanceof AssociationClass || elementsOf(AssociationClass.class).stream()
        .anyMatch(other -> other.getAssociation() == association)) {
      throw new ModelException(ValidationError.ASSOCIATION_CLASS_TAKEN);
    }
    if (association.getEntities().stream().anyMatch(end -> AssociationClass.reaches(end, entity))) {
      throw new ModelException(ValidationError.ASSOCIATION_CLASS_CYCLE);
    }
    if (association.getEntities().stream().anyMatch(end -> specializes(end, entity))) {
      throw new ModelException(ValidationError.ASSOCIATION_CLASS_SPECIALIZED_END);
    }
    final List<Relation> relations = relationsOf(entity);
    final AssociationClass replacement = entity.copyInto(new AssociationClass(entity.getId(), entity.getName(),
                                                                              association));
    elements.put(entity.getId(), replacement);
    entity.setModel(null);
    replacement.setModel(this);
    relations.forEach(relation -> relation.replaceEntity(entity, replacement));
    listeners.forEach(listener -> listener.elementChanged(replacement));
    return replacement;
  }

  /**
   * Tells whether an element is in this model.
   *
   * @param element the element.
   *
   * @return {@code true} if the element belongs to this model.
   */
  public boolean contains(final UmlElement element) {
    return elements.get(element.getId()) == element;
  }

  /**
   * Returns an element by its identifier.
   *
   * @param id the identifier.
   *
   * @return the element, or nothing if no element has this identifier.
   */
  public Optional<UmlElement> find(final int id) {
    return Optional.ofNullable(elements.get(id));
  }

  /**
   * Returns every element.
   *
   * @return the elements, in the order they were added, unmodifiable.
   */
  public List<UmlElement> getElements() {
    return List.copyOf(elements.values());
  }

  /**
   * Returns the classifiers.
   *
   * @return the classifiers, in the order they were added, unmodifiable.
   */
  public List<Entity> getEntities() {
    return elementsOf(Entity.class);
  }

  /**
   * Returns the relations.
   *
   * @return the relations, in the order they were added, unmodifiable.
   */
  public List<Relation> getRelations() {
    return elementsOf(Relation.class);
  }

  /**
   * Returns the elements of a type.
   *
   * @param type the type of the elements.
   * @param <T> the type of the elements.
   *
   * @return the elements of this type, in the order they were added, unmodifiable.
   */
  public <T extends UmlElement> List<T> elementsOf(final Class<T> type) {
    return elements.values().stream().filter(type::isInstance).map(type::cast).toList();
  }

  /**
   * Returns the relations that join a classifier.
   *
   * @param entity the classifier.
   *
   * @return the relations of the classifier, in the order they were added, unmodifiable.
   */
  public List<Relation> relationsOf(final Entity entity) {
    return getRelations().stream().filter(relation -> relation.involves(entity)).toList();
  }

  /**
   * Returns the direct parents of a classifier.
   *
   * @param entity the classifier.
   *
   * @return the general classifiers of its generalizations, unmodifiable.
   */
  public List<SimpleEntity> parentsOf(final Entity entity) {
    return elementsOf(Inheritance.class).stream().filter(inheritance -> inheritance.getChild() == entity)
                                        .map(Inheritance::getParent).toList();
  }

  /**
   * Returns the direct children of a classifier.
   *
   * @param entity the classifier.
   *
   * @return the specialized classifiers of its generalizations, unmodifiable.
   */
  public List<SimpleEntity> childrenOf(final Entity entity) {
    return elementsOf(Inheritance.class).stream().filter(inheritance -> inheritance.getParent() == entity)
                                        .map(Inheritance::getChild).toList();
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
  boolean inherits(final SimpleEntity from, final SimpleEntity ancestor, final Inheritance ignored) {
    final List<Inheritance> generalizations = elementsOf(Inheritance.class);
    final Set<SimpleEntity> visited = new HashSet<>();
    final Deque<SimpleEntity> pending = new ArrayDeque<>(List.of(from));
    while (!pending.isEmpty()) {
      final SimpleEntity current = pending.pop();
      for (final Inheritance generalization : generalizations) {
        if (generalization == ignored || generalization.getChild() != current) {
          continue;
        }
        if (generalization.getParent() == ancestor) {
          return true;
        }
        if (visited.add(generalization.getParent())) {
          pending.push(generalization.getParent());
        }
      }
    }
    return false;
  }

  /**
   * Tells whether a classifier specializes a class through the generalizations of the model, directly or through other
   * classifiers.
   *
   * @param entity the classifier, an end of an association.
   * @param ancestor the class, an association class or a class about to become one.
   *
   * @return {@code true} if the classifier is a class or an interface that inherits from the class; an enumeration
   *         inherits from nothing.
   */
  boolean specializes(final Entity entity, final ClassEntity ancestor) {
    return entity instanceof SimpleEntity simple && inherits(simple, ancestor, null);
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
  boolean specializesAssociationClass(final SimpleEntity child, final SimpleEntity parent, final Inheritance ignored) {
    for (final AssociationClass associationClass : elementsOf(AssociationClass.class)) {
      if (parent != associationClass && !inherits(parent, associationClass, ignored)) {
        continue;
      }
      for (final Entity end : associationClass.getAssociation().getEntities()) {
        if (end == child || (end instanceof SimpleEntity simple && inherits(simple, child, ignored))) {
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
  void fireChanged(final UmlElement element) {
    listeners.forEach(listener -> listener.elementChanged(element));
  }

}
