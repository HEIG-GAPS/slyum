package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.model.uml.UmlModel;
import ch.heig.sipa.slyum.model.uml.Operation;
import ch.heig.sipa.slyum.model.uml.Parameter;
import ch.heig.sipa.slyum.model.uml.SimpleClassifier;
import ch.heig.sipa.slyum.model.uml.Specialization;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The overrides and the implementations of a generalization, as "Overrides &amp; Implementations…" of Slyum 5.x: the
 * operations that the child may redefine, and their addition to (or removal from) the child.
 *
 * <p><b>Algorithm</b>: the candidates ({@link #of}) are the operations of the parent of the generalization and of
 * all its ancestors, walked breadth first through the generalizations of the model, each classifier once; a
 * constructor or an operation of class scope (static) is not inherited and is left out, as Slyum 5.x; two operations of
 * the same signature (name and types of the parameters) are offered once, the closest to the child first. A candidate
 * is chosen when the child already has an operation of its signature. Applying the choices ({@link #apply}) adds to
 * the child a copy of each chosen operation it does not have, abstract in an interface and in an abstract class when
 * the original is abstract, concrete (an implementation) in a concrete class; and removes from the child its
 * operation of the signature of each candidate not chosen.</p>
 *
 * <p>Stateless, safe for concurrent use; the model itself is not thread-safe.</p>
 */
public final class Overrides {

  /**
   * An operation that the child may redefine.
   *
   * <p>Immutable, safe for concurrent use.</p>
   *
   * @param operation the operation of an ancestor.
   * @param owner the ancestor that declares it.
   * @param present {@code true} if the child already has an operation of its signature.
   */
  public record Candidate(Operation operation, SimpleClassifier owner, boolean present) {
  }

  /**
   * Not instantiable.
   */
  private Overrides() {
  }

  /**
   * Returns the operations that the child of a generalization may redefine.
   *
   * @param model the model of the generalization.
   * @param generalization the generalization.
   *
   * @return the candidates, without duplicate signature, the closest ancestor first.
   */
  public static List<Candidate> of(final UmlModel model, final Specialization generalization) {
    final SimpleClassifier child = generalization.getSpecific();
    final Map<String, Candidate> candidates = new LinkedHashMap<>();
    for (final SimpleClassifier ancestor : ancestors(model, generalization.getGeneral())) {
      for (final Operation operation : ancestor.getOperations()) {
        if (!operation.isConstructor() && !operation.isStatic()) {
          candidates.putIfAbsent(signature(operation),
                                 new Candidate(operation, ancestor, find(child, signature(operation)).isPresent()));
        }
      }
    }
    return List.copyOf(candidates.values());
  }

  /**
   * Applies the choices of the user to the child of a generalization.
   *
   * @param child the child.
   * @param candidates the candidates offered ({@link #of}).
   * @param chosen the operations chosen among the candidates.
   *
   * @return {@code true} if the child changed.
   */
  public static boolean apply(final SimpleClassifier child, final List<Candidate> candidates,
                              final Collection<Operation> chosen) {
    boolean changed = false;
    for (final Candidate candidate : candidates) {
      final Optional<Operation> existing = find(child, signature(candidate.operation()));
      final boolean wanted = chosen.contains(candidate.operation());
      if (wanted == existing.isPresent()) {
        continue;
      }
      if (wanted) {
        child.addOperation(copyFor(child, candidate.operation()));
      } else {
        child.removeOperation(existing.get());
      }
      changed = true;
    }
    return changed;
  }

  /**
   * Returns a classifier and its ancestors, breadth first, each once.
   *
   * @param model the model.
   * @param parent the classifier the walk starts from.
   *
   * @return the classifier, then its parents, then theirs.
   */
  private static List<SimpleClassifier> ancestors(final UmlModel model, final SimpleClassifier parent) {
    final List<SimpleClassifier> result = new ArrayList<>();
    final Set<SimpleClassifier> visited = new HashSet<>(List.of(parent));
    final Deque<SimpleClassifier> pending = new ArrayDeque<>(List.of(parent));
    while (!pending.isEmpty()) {
      final SimpleClassifier current = pending.removeFirst();
      result.add(current);
      for (final SimpleClassifier next : model.generalsOf(current)) {
        if (visited.add(next)) {
          pending.addLast(next);
        }
      }
    }
    return result;
  }

  /**
   * Returns the signature of an operation: its name and the types of its parameters.
   *
   * @param operation the operation.
   *
   * @return the name followed by the types of the parameters in parentheses, e.g. {@code move(double, double)}.
   */
  private static String signature(final Operation operation) {
    return operation.getParameters().stream().map(Parameter::type).map(Object::toString)
                 .collect(Collectors.joining(", ", operation.getName() + "(", ")"));
  }

  /**
   * Finds the operation of a signature in a classifier.
   *
   * @param entity the classifier.
   * @param signature the signature.
   *
   * @return the operation, or nothing.
   */
  private static Optional<Operation> find(final SimpleClassifier entity, final String signature) {
    return entity.getOperations().stream().filter(method -> signature(method).equals(signature)).findFirst();
  }

  /**
   * Returns the copy of an operation for a classifier: abstract when the original is and the classifier can hold an
   * abstract operation (an abstract class, or an interface, always abstract), concrete otherwise.
   *
   * @param child the classifier.
   * @param operation the operation of an ancestor.
   *
   * @return the copy, attached to no classifier.
   */
  private static Operation copyFor(final SimpleClassifier child, final Operation operation) {
    final Operation copy = operation.copy();
    copy.setAbstract(operation.isAbstract() && child.isAbstract());
    return copy;
  }

}
