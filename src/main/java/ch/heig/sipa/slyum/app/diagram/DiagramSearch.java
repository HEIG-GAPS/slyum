package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.model.project.Note;
import ch.heig.sipa.slyum.model.uml.Association;
import ch.heig.sipa.slyum.model.uml.Property;
import ch.heig.sipa.slyum.model.uml.UmlModel;
import ch.heig.sipa.slyum.model.uml.Dependency;
import ch.heig.sipa.slyum.model.uml.Classifier;
import ch.heig.sipa.slyum.model.uml.Enumeration;
import ch.heig.sipa.slyum.model.uml.EnumerationLiteral;
import ch.heig.sipa.slyum.model.uml.ParametersView;
import ch.heig.sipa.slyum.model.uml.Relationship;
import ch.heig.sipa.slyum.model.uml.SimpleClassifier;
import ch.heig.sipa.slyum.model.uml.UmlClass;
import ch.heig.sipa.slyum.model.uml.Element;
import ch.heig.sipa.slyum.render.uml.ClassDiagramFigures;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Finds the elements of a diagram whose texts hold a query, as the search of Slyum 5.x ({@code SearchEngine}).
 *
 * <p><b>Algorithm</b>: the query and every text are compared without case nor accent (decomposition NFD, the
 * combining marks removed, lower case of the root locale): "etudiant" finds "Étudiant". The texts of a classifier are
 * its stereotype, its name, its attributes and operations as shown (visibility, name, parameters and types) and its
 * literals; those of a relation its name, its roles and multiplicities, or the label of a dependency; that of a note
 * its text. Only the elements the diagram shows are searched, and the results are sorted in the order of reading:
 * from top to bottom, then from left to right, by the top left corner of their figure (the rectangle around the route
 * of a link).</p>
 *
 * <p>The next result is the one after the first selected element that is a result ({@link #step}), so that the
 * search keeps no state and follows the changes of the diagram and of the selection.</p>
 *
 * <p>Stateless; the figures and the model are not thread-safe, so a call is confined to their thread.</p>
 */
public final class DiagramSearch {

  // *******************************************************************************************************************
  // Constants
  // *******************************************************************************************************************

  /** The combining marks, removed from a decomposed text to ignore the accents. */
  private static final Pattern MARKS = Pattern.compile("\\p{M}+");

  /**
   * An element found.
   *
   * @param selected the selection of the element: a classifier, a relation, an n-ary association or a note.
   * @param bounds the bounds of its figure, in the diagram.
   */
  public record Found(Selected selected, Rectangle bounds) {
  }

  // *******************************************************************************************************************
  // Construction & Initialization
  // *******************************************************************************************************************

  /**
   * Not instantiable.
   */
  private DiagramSearch() {
  }

  // *******************************************************************************************************************
  // Search
  // *******************************************************************************************************************

  /**
   * Finds the elements shown whose texts hold a query.
   *
   * @param model the model of the diagram.
   * @param notes the notes of the diagram, in the order of the figures.
   * @param figures the figures of the diagram.
   * @param query the text searched; blank, it finds nothing.
   *
   * @return the elements found, in the order of reading.
   */
  public static List<Found> find(final UmlModel model, final List<Note> notes, final ClassDiagramFigures figures,
                                 final String query) {
    final String searched = normalize(query.strip());
    if (searched.isEmpty()) {
      return List.of();
    }
    final List<Found> found = new ArrayList<>();
    figures.entities().forEach((id, figure) -> model.find(id).filter(element -> matches(element, searched))
                                                    .ifPresent(element -> found.add(
                                                        new Found(Selected.element(id), figure.bounds()))));
    figures.links().forEach((id, figure) -> model.find(id).filter(Relationship.class::isInstance)
                                                 .filter(element -> matches(element, searched))
                                                 .ifPresent(element -> found.add(
                                                     new Found(Selected.element(id), around(figure.points())))));
    figures.diamonds().forEach((id, bounds) -> model.find(id).filter(element -> matches(element, searched))
                                                    .ifPresent(element -> found.add(
                                                        new Found(Selected.element(id), bounds))));
    for (int index = 0; index < Math.min(notes.size(), figures.notes().size()); index++) {
      if (normalize(notes.get(index).text()).contains(searched)) {
        found.add(new Found(Selected.note(index), figures.notes().get(index).bounds()));
      }
    }
    found.sort(Comparator.comparingDouble((Found result) -> result.bounds().y())
                         .thenComparingDouble(result -> result.bounds().x()));
    return List.copyOf(found);
  }

  /**
   * Chooses the result to show, from the first selected element that is a result.
   *
   * @param found the results, not empty.
   * @param selection the selection of the diagram.
   * @param step {@code 0} to keep the selected result (the first result when none is selected), {@code 1} for the next
   *     one, {@code -1} for the previous one; the results form a loop.
   *
   * @return the position of the result in {@code found}.
   */
  public static int step(final List<Found> found, final List<Selected> selection, final int step) {
    final List<Selected> results = found.stream().map(Found::selected).toList();
    final Optional<Integer> current = selection.stream().map(results::indexOf).filter(index -> index >= 0)
                                               .findFirst();
    if (current.isEmpty()) {
      return (step < 0) ? (found.size() - 1) : 0;
    }
    return Math.floorMod(current.get() + step, found.size());
  }

  /**
   * Returns a text without case nor accent.
   *
   * @param text the text.
   *
   * @return the text decomposed, without its combining marks, in lower case.
   */
  static String normalize(final String text) {
    return MARKS.matcher(Normalizer.normalize(text, Normalizer.Form.NFD)).replaceAll("").toLowerCase(Locale.ROOT);
  }

  /**
   * Tells whether a text of an element holds the query.
   *
   * @param element a classifier or a relation.
   * @param searched the query, normalized.
   *
   * @return {@code true} if one of its texts, normalized, holds it.
   */
  private static boolean matches(final Element element, final String searched) {
    return texts(element).anyMatch(text -> normalize(text).contains(searched));
  }

  /**
   * Returns the texts of an element, as the diagram shows them.
   *
   * @param element a classifier or a relation.
   *
   * @return the texts of a classifier (stereotype, name, members), of an association (name, roles, multiplicities) or
   *     of a dependency (label); nothing for another relation.
   */
  private static Stream<String> texts(final Element element) {
    return switch (element) {
      case Classifier classifier -> Stream.concat(Stream.of(classifier.getStereotype(), classifier.getName()), members(
          classifier));
      case Association association -> Stream.concat(
          Stream.of(association.getName()),
          association.getMemberEnds().stream().flatMap(role -> Stream.of(role.toEndText(), multiplicity(role))));
      case Dependency dependency -> Stream.of(dependency.getLabel());
      default -> Stream.empty();
    };
  }

  /**
   * Returns the texts of the members of a classifier.
   *
   * @param classifier the classifier.
   *
   * @return its attributes, operations and receptions with their types, or its literals.
   */
  private static Stream<String> members(final Classifier classifier) {
    return switch (classifier) {
      case UmlClass umlClass -> Stream.concat(features(umlClass), umlClass.getReceptions().stream()
          .map(reception -> reception.toText(ParametersView.DEFAULT)));
      case SimpleClassifier simple -> features(simple);
      case Enumeration enumeration -> enumeration.getLiterals().stream().map(EnumerationLiteral::getName);
    };
  }

  /**
   * Returns the texts of the attributes and of the operations of a classifier.
   *
   * @param simple the classifier.
   *
   * @return its attributes and operations with their types.
   */
  private static Stream<String> features(final SimpleClassifier simple) {
    return Stream.concat(simple.getAttributes().stream().map(Property::toText),
                         simple.getOperations().stream().map(method -> method.toText(ParametersView.DEFAULT)));
  }

  /**
   * Returns the multiplicity of a role as shown.
   *
   * @param role the role.
   *
   * @return e.g. {@code 0..*}.
   */
  private static String multiplicity(final Property role) {
    return role.getMultiplicity().toString();
  }

  /**
   * Returns the rectangle around points.
   *
   * @param points the points of a route.
   *
   * @return the smallest rectangle holding them.
   */
  private static Rectangle around(final List<Point> points) {
    return Rectangle.union(points.stream().map(point -> Rectangle.between(point, point)).toList());
  }

}
