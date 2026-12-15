package ch.heig.sipa.slyum.persistence.legacy;

import ch.heig.sipa.slyum.model.uml.AggregationKind;
import ch.heig.sipa.slyum.model.uml.AssociationClass;
import ch.heig.sipa.slyum.model.uml.Binary;
import ch.heig.sipa.slyum.model.uml.Classifier;
import ch.heig.sipa.slyum.model.uml.Dependency;
import ch.heig.sipa.slyum.model.uml.Element;
import ch.heig.sipa.slyum.model.uml.ModelException;
import ch.heig.sipa.slyum.model.uml.Multiplicity;
import ch.heig.sipa.slyum.model.uml.Operation;
import ch.heig.sipa.slyum.model.uml.Parameter;
import ch.heig.sipa.slyum.model.uml.Property;
import ch.heig.sipa.slyum.model.uml.Realization;
import ch.heig.sipa.slyum.model.uml.Relationship;
import ch.heig.sipa.slyum.model.uml.SimpleClassifier;
import ch.heig.sipa.slyum.model.uml.Type;
import ch.heig.sipa.slyum.model.uml.UmlClass;
import ch.heig.sipa.slyum.model.uml.UmlModel;
import ch.heig.sipa.slyum.model.uml.ValidationError;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * The conversion of a class diagram of UML 1.4 into UML 2.5.1 (AGENTS.md §2.2), the only one, used by the importer of
 * the files of Slyum 5.x ({@link SlyImporter}) and by the reader of the format versions 1 and 2 of the alphas and of
 * beta.1: the readers build the model and hand to it the steps where UML 2.5.1 asks for a change; it makes the change
 * and lists it as a {@link Notice}.
 *
 * <p><b>Changes listed</b> (the changes of the model, not those of the notation alone, decided by the maintainer on
 * 2026-12-12; the notation, {@code void}, «Create», {@code {readOnly}}, {@code {abstract}}, follows from the model):
 * a composition whose whole has an upper bound above one becomes a shared aggregation
 * ({@code multiplicity_of_composite}); a generalization making an end of the association of an association class
 * specialize it, the second nesting of a classifier or a nesting in itself, are left out ({@code cannot_be_defined},
 * one owner); the name of an association merged into its association class is dropped (one name); the label of a
 * dependency becomes a kind and a name ({@link Dependency#of}), listed when its text changes beyond the case and the
 * spaces, «realize» becoming a realization; the array of a type of a classifier of the model becomes a multiplicity
 * (D1, D6: {@code Student[]} → {@code Student [*]}, {@code Student[3]} → {@code Student [3]}), the arrays of a
 * primitive type, of a type that is not a classifier of the model, and of several dimensions kept.</p>
 *
 * <p>Preconditions: the model is the one the reader builds; {@link #arrays()} is called once every classifier is
 * read. Not thread-safe: one instance per reading.</p>
 */
public final class Uml14Conversion {

  /** The errors of the rules that UML 1.4 and the older versions did not check, by the kind of their notice. */
  private static final Map<ValidationError, Notice.Kind> LEFT_OUT = Map.of(
      ValidationError.ASSOCIATION_CLASS_SPECIALIZED_END, Notice.Kind.GENERALIZATION_SKIPPED,
      ValidationError.NESTING_OWNER, Notice.Kind.NESTING_SKIPPED,
      ValidationError.NESTING_CYCLE, Notice.Kind.NESTING_SKIPPED);
  /** The separator of the classifiers of a relation in the subject of a notice. */
  private static final String TOWARDS = " → ";
  /** The separator of the classifiers of an association in the subject of a notice. */
  private static final String BETWEEN = " – ";
  /** The character opening a dimension of an array. */
  private static final char OPEN = '[';
  /** The spaces of a label, Unicode ones included. */
  private static final Pattern SPACES = Pattern.compile("\\s", Pattern.UNICODE_CHARACTER_CLASS);

  /** The model converted. */
  private final UmlModel model;
  /** The changes made, in order. */
  private final List<Notice> notices = new ArrayList<>();

  /**
   * Prepares the conversion of a model being read.
   *
   * @param model the model.
   *
   * @throws NullPointerException if the model is {@code null}.
   */
  public Uml14Conversion(final UmlModel model) {
    this.model = Objects.requireNonNull(model, "model");
  }

  /**
   * Returns the changes made.
   *
   * @return the notices, in the order of the changes, unmodifiable.
   */
  public List<Notice> notices() {
    return List.copyOf(notices);
  }

  /**
   * Makes a composition whose whole has an upper bound above one a shared aggregation, which UML 2.5.1 allows
   * ({@code multiplicity_of_composite}); called before the multiplicities of its ends are set.
   *
   * @param binary the binary association, its whole at its first end.
   * @param wholeUpper the upper bound of the whole read, {@link Multiplicity#MANY} for an unlimited one.
   */
  public void composition(final Binary binary, final int wholeUpper) {
    if (binary.getKind() != AggregationKind.COMPOSITION || wholeUpper <= 1) {
      return;
    }
    binary.setKind(AggregationKind.AGGREGATION);
    notices.add(new Notice(Notice.Kind.COMPOSITION_CORRECTED, binary.getFirst().getEndType().getName() + BETWEEN
                                                              + binary.getSecond().getEndType().getName()));
  }

  /**
   * Adds an element to the model, or leaves it out if it breaks a rule that UML 1.4 did not have, and lists it.
   *
   * @param element the element read.
   *
   * @return {@code true} if it is added, {@code false} if it is left out.
   *
   * @throws ModelException if the element breaks another rule of the model.
   */
  public boolean add(final Element element) {
    try {
      model.add(element);
      return true;
    } catch (final ModelException e) {
      final Notice.Kind kind = LEFT_OUT.get(e.getError());
      if (kind == null) {
        throw e;
      }
      notices.add(new Notice(kind, subject((Relationship) element)));
      return false;
    }
  }

  /**
   * Returns the subject of the notice of a relation: its classifiers, from its source to its target.
   *
   * @param relationship the relation.
   *
   * @return e.g. {@code Student → Person}.
   */
  private static String subject(final Relationship relationship) {
    return relationship.getSource().getName() + TOWARDS + relationship.getTarget().getName();
  }

  /**
   * Creates the dependency that the free label of UML 1.4 gives ({@link Dependency#of}), and lists the change when its
   * text changes beyond the case and the spaces: a keyword that UML 2.5.1 no longer has becomes a name, «realize» a
   * realization.
   *
   * @param id the identifier.
   * @param client the client.
   * @param supplier the supplier.
   * @param label the label read.
   *
   * @return the dependency, not added yet.
   */
  public Dependency dependency(final int id, final Classifier client, final Classifier supplier, final String label) {
    final Dependency dependency = Dependency.of(id, client, supplier, label);
    final String subject = client.getName() + TOWARDS + supplier.getName();
    if (dependency instanceof Realization) {
      notices.add(new Notice(Notice.Kind.REALIZATION_CONVERTED, subject, List.of(label.strip())));
      return dependency;
    }
    if (!normalized(label).equals(normalized(dependency.getLabel()))) {
      notices.add(new Notice(Notice.Kind.DEPENDENCY_CONVERTED, subject, List.of(label.strip(), dependency.getLabel())));
    }
    return dependency;
  }

  /**
   * Returns a label without its spaces and in lower case, to compare two labels.
   *
   * @param label the label.
   *
   * @return the label normalized.
   */
  private static String normalized(final String label) {
    return SPACES.matcher(label).replaceAll("").toLowerCase(Locale.ROOT);
  }

  /**
   * Makes a class the association class of its association ({@link UmlModel#attach}), and lists the name of the
   * association dropped: an association class has one name.
   *
   * @param entity the class.
   * @param association the binary association.
   *
   * @return the association class.
   *
   * @throws ModelException as {@link UmlModel#attach}.
   */
  public AssociationClass attach(final UmlClass entity, final Binary association) {
    final AssociationClass associationClass = model.attach(entity, association);
    if (!association.getName().isEmpty()) {
      notices.add(new Notice(Notice.Kind.ASSOCIATION_NAME_DROPPED, entity.getName(),
                             List.of(association.getName())));
    }
    return associationClass;
  }

  /**
   * Converts the arrays of the types of the classifiers of the model into multiplicities (D1, D6): the attributes,
   * the results of the operations and their parameters whose type is an array of one dimension of a classifier of
   * the model; called once every classifier is read.
   */
  public void arrays() {
    final Set<String> names = model.getClassifiers().stream().map(Classifier::getName).collect(Collectors.toSet());
    for (final Classifier classifier : model.getClassifiers()) {
      if (classifier instanceof SimpleClassifier simple) {
        simple.getAttributes().forEach(attribute -> attribute(simple, attribute, names));
        simple.getOperations().forEach(operation -> operation(simple, operation, names));
      }
    }
  }

  /**
   * Converts the array of the type of an attribute.
   *
   * @param owner the classifier of the attribute.
   * @param attribute the attribute.
   * @param names the names of the classifiers of the model.
   */
  private void attribute(final SimpleClassifier owner, final Property attribute, final Set<String> names) {
    array(attribute.getType(), names).ifPresent(array -> {
      listed(owner.getName() + "." + attribute.getName(), attribute.getType(), array);
      attribute.setType(array.type());
      attribute.setMultiplicity(array.multiplicity());
    });
  }

  /**
   * Converts the arrays of the result and of the parameters of an operation.
   *
   * @param owner the classifier of the operation.
   * @param operation the operation.
   * @param names the names of the classifiers of the model.
   */
  private void operation(final SimpleClassifier owner, final Operation operation, final Set<String> names) {
    final String subject = owner.getName() + "." + operation.getName() + "()";
    array(operation.getReturnType(), names).ifPresent(array -> {
      listed(subject, operation.getReturnType(), array);
      operation.setReturnType(array.type());
      operation.setResultMultiplicity(array.multiplicity());
    });
    final List<Parameter> parameters = new ArrayList<>();
    for (final Parameter parameter : operation.getParameters()) {
      parameters.add(array(parameter.type(), names).map(array -> {
        listed(owner.getName() + "." + operation.getName() + "(" + parameter.name() + ")", parameter.type(), array);
        return new Parameter(parameter.name(), array.type(), parameter.direction(), array.multiplicity(),
                             parameter.defaultValue(), parameter.properties());
      }).orElse(parameter));
    }
    if (!parameters.equals(operation.getParameters())) {
      operation.setParameters(parameters);
    }
  }

  /**
   * Lists the conversion of an array.
   *
   * @param subject the element of the type.
   * @param before the type read.
   * @param array the type and the multiplicity that replace it.
   */
  private void listed(final String subject, final Type before, final Array array) {
    notices.add(new Notice(Notice.Kind.ARRAY_CONVERTED, subject,
                           List.of(before.text(), array.type().text() + " [" + array.multiplicity() + "]")));
  }

  /**
   * Returns the type and the multiplicity of an array of one dimension of a classifier of the model.
   *
   * @param type the type read.
   * @param names the names of the classifiers of the model.
   *
   * @return the element type and the multiplicity of the dimension ({@code *} for {@code []}, {@code n} for
   *     {@code [n]}), or nothing for another type, or a size too large for a number.
   */
  private static Optional<Array> array(final Type type, final Set<String> names) {
    final String text = type.text();
    final int open = text.indexOf(OPEN);
    if (type.dimensions() != 1 || !names.contains(text.substring(0, open))) {
      return Optional.empty();
    }
    final String size = text.substring(open + 1, text.length() - 1);
    try {
      return Optional.of(new Array(new Type(text.substring(0, open)), size.isEmpty() ? Multiplicity.ZERO_OR_MORE
          : new Multiplicity(Integer.parseInt(size), Integer.parseInt(size))));
    } catch (NumberFormatException _) {
      return Optional.empty();
    }
  }

  /**
   * The type and the multiplicity that replace an array.
   *
   * @param type the type of the elements.
   * @param multiplicity the multiplicity of the dimension.
   */
  private record Array(Type type, Multiplicity multiplicity) {
  }

}
