package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.EdgeLayout;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.uml.Association;
import ch.heig.sipa.slyum.model.uml.Classifier;
import ch.heig.sipa.slyum.model.uml.Dependency;
import ch.heig.sipa.slyum.model.uml.Generalization;
import ch.heig.sipa.slyum.model.uml.ModelException;
import ch.heig.sipa.slyum.model.uml.Nesting;
import ch.heig.sipa.slyum.model.uml.Relationship;
import ch.heig.sipa.slyum.model.uml.SimpleClassifier;
import ch.heig.sipa.slyum.model.uml.ValidationError;

import java.util.List;

/**
 * Moves an end of a relation from a classifier to another one (issue 127 of GitLab), in the model and in the diagrams
 * of the project.
 *
 * <p><b>Algorithm</b>: the model checks the new end by the rules of the kind of the relation (§2.2 of AGENTS.md), and
 * the relation keeps everything else: its name, its roles, its multiplicities, its kind. The route of the relation in
 * the other diagrams, drawn for the former classifier, becomes straight again; the relation appears in the diagrams
 * that show its new classifiers, unless it was hidden there, and is no longer drawn in those that do not show
 * them.</p>
 *
 * <p>Stateless; the project is not thread-safe, so a call is confined to its thread.</p>
 */
final class RelationEnds {

  /**
   * Not instantiable.
   */
  private RelationEnds() {
  }

  /**
   * Moves an end of a relation to a classifier.
   *
   * @param project the project.
   * @param current the diagram where the end is moved, whose route is left to the caller.
   * @param relation the relation, or the association of an association class; not an n-ary association.
   * @param first {@code true} for the first end (the source), {@code false} for the last one (the target).
   * @param classifier the new classifier of the end, of the model of the project.
   *
   * @throws ModelException if the kind of the relation does not accept the classifier; nothing is then changed.
   */
  static void move(final Project project, final Diagram current, final Relationship relation, final boolean first,
                   final Classifier classifier) {
    final int id = relation.getId();
    final List<Diagram> hidden = project.getDiagrams().stream()
        .filter(diagram -> AddToDiagram.endsShown(diagram, relation) && !diagram.shows(id)).toList();
    change(relation, first, classifier);
    for (final Diagram diagram : project.getDiagrams()) {
      if (diagram != current) {
        diagram.edge(id).ifPresent(edge -> diagram.putEdge(id, EdgeLayout.of(edge.color())));
      }
      if (!hidden.contains(diagram)) {
        AddToDiagram.spread(project, diagram, project.getModel().find(id).orElseThrow());
      }
    }
  }

  /**
   * Changes the classifier at an end of a relation, in the model.
   *
   * @param relation the relation.
   * @param first {@code true} for its first end, {@code false} for its last one.
   * @param classifier the new classifier.
   *
   * @throws ModelException if the kind of the relation does not accept the classifier, the relation then unchanged.
   */
  private static void change(final Relationship relation, final boolean first, final Classifier classifier) {
    switch (relation) {
      case Association association when first -> association.getMemberEnds().getFirst().setEndType(classifier);
      case Association association -> association.getMemberEnds().getLast().setEndType(classifier);
      case Dependency dependency when first -> dependency.setSource(classifier);
      case Dependency dependency -> dependency.setTarget(classifier);
      case Nesting nesting when first -> nesting.setNestedClassifier(classifier);
      case Nesting nesting -> nesting.setNestingClassifier(classifier);
      case Generalization generalization when first -> generalization.setSpecific(heir(classifier));
      case Generalization generalization -> generalization.setGeneral(heir(classifier));
    }
  }

  /**
   * Returns a classifier as an end of a generalization.
   *
   * @param classifier the classifier.
   *
   * @return the classifier itself.
   *
   * @throws ModelException with {@link ValidationError#GENERALIZATION_KINDS} for an enumeration, which inherits from
   *     nothing in Slyum.
   */
  private static SimpleClassifier heir(final Classifier classifier) {
    if (classifier instanceof SimpleClassifier simple) {
      return simple;
    }
    throw new ModelException(ValidationError.GENERALIZATION_KINDS);
  }

}
