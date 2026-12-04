package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.model.uml14.ClassModel;
import ch.heig.sipa.slyum.model.uml14.Inheritance;
import ch.heig.sipa.slyum.model.uml14.InterfaceEntity;
import ch.heig.sipa.slyum.model.uml14.Method;
import ch.heig.sipa.slyum.model.uml14.Parameter;
import ch.heig.sipa.slyum.model.uml14.SimpleEntity;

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
   * @param method the operation of an ancestor.
   * @param owner the ancestor that declares it.
   * @param present {@code true} if the child already has an operation of its signature.
   */
  public record Candidate(Method method, SimpleEntity owner, boolean present) {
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
   * @param inheritance the generalization.
   *
   * @return the candidates, without duplicate signature, the closest ancestor first.
   */
  public static List<Candidate> of(final ClassModel model, final Inheritance inheritance) {
    final SimpleEntity child = inheritance.getChild();
    final Map<String, Candidate> candidates = new LinkedHashMap<>();
    for (final SimpleEntity ancestor : ancestors(model, inheritance.getParent())) {
      for (final Method method : ancestor.getMethods()) {
        if (!method.isConstructor() && !method.isStatic()) {
          candidates.putIfAbsent(signature(method),
                                 new Candidate(method, ancestor, find(child, signature(method)).isPresent()));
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
  public static boolean apply(final SimpleEntity child, final List<Candidate> candidates,
                              final Collection<Method> chosen) {
    boolean changed = false;
    for (final Candidate candidate : candidates) {
      final Optional<Method> existing = find(child, signature(candidate.method()));
      final boolean wanted = chosen.contains(candidate.method());
      if (wanted == existing.isPresent()) {
        continue;
      }
      if (wanted) {
        child.addMethod(copyFor(child, candidate.method()));
      } else {
        child.removeMethod(existing.get());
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
  private static List<SimpleEntity> ancestors(final ClassModel model, final SimpleEntity parent) {
    final List<SimpleEntity> result = new ArrayList<>();
    final Set<SimpleEntity> visited = new HashSet<>(List.of(parent));
    final Deque<SimpleEntity> pending = new ArrayDeque<>(List.of(parent));
    while (!pending.isEmpty()) {
      final SimpleEntity current = pending.removeFirst();
      result.add(current);
      for (final SimpleEntity next : model.parentsOf(current)) {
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
   * @param method the operation.
   *
   * @return the name followed by the types of the parameters in parentheses, e.g. {@code move(double, double)}.
   */
  private static String signature(final Method method) {
    return method.getParameters().stream().map(Parameter::type).map(Object::toString)
                 .collect(Collectors.joining(", ", method.getName() + "(", ")"));
  }

  /**
   * Finds the operation of a signature in a classifier.
   *
   * @param entity the classifier.
   * @param signature the signature.
   *
   * @return the operation, or nothing.
   */
  private static Optional<Method> find(final SimpleEntity entity, final String signature) {
    return entity.getMethods().stream().filter(method -> signature(method).equals(signature)).findFirst();
  }

  /**
   * Returns the copy of an operation for a classifier: abstract when the original is and the classifier can hold an
   * abstract operation, concrete otherwise.
   *
   * @param child the classifier.
   * @param method the operation of an ancestor.
   *
   * @return the copy, attached to no classifier.
   */
  private static Method copyFor(final SimpleEntity child, final Method method) {
    final Method copy = method.copy();
    copy.setAbstract(method.isAbstract() && (child.isAbstract() || child instanceof InterfaceEntity));
    return copy;
  }

}
