package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.uml.UmlModel;
import ch.heig.sipa.slyum.model.uml.Classifier;

import java.util.ArrayList;
import java.util.List;

/**
 * Duplicates classifiers of a diagram, as "Duplicate" in Slyum 5.x ({@code GraphicView.duplicateSelectedEntities}).
 *
 * <p><b>Algorithm</b>: each classifier shown among the identifiers given is copied into the model with a new
 * identifier ({@link Classifier#copy(int)}: its name, its stereotype, its visibility, its abstraction and copies of its
 * members; an association class becomes a class, its association not being copied). The copy is shown in the diagram
 * only, with the size, the colour and the display of the original, shifted down and right by the size of the grid of
 * the diagram (the default size when the grid is off), so that it does not hide the original. Its relations are not
 * copied. The other identifiers (relations, elements not shown) are ignored.</p>
 *
 * <p>Stateless; the model and the diagram are not thread-safe, so a call is confined to their thread.</p>
 */
final class Duplicate {

  // *******************************************************************************************************************
  // Construction & Initialization
  // *******************************************************************************************************************

  /**
   * Not instantiable.
   */
  private Duplicate() {
  }

  // *******************************************************************************************************************
  // Duplication
  // *******************************************************************************************************************

  /**
   * Duplicates the classifiers of a diagram.
   *
   * @param project the project of the diagram.
   * @param diagram the diagram.
   * @param ids the identifiers of the elements selected, in order.
   *
   * @return the identifiers of the copies, in the order of their originals; empty when no classifier is shown.
   */
  static List<Integer> duplicate(final Project project, final Diagram diagram, final List<Integer> ids) {
    final UmlModel model = project.getModel();
    final double offset = diagram.getGridSize() > 0 ? diagram.getGridSize() : Diagram.DEFAULT_GRID;
    final List<Integer> copies = new ArrayList<>();
    for (final int id : ids) {
      diagram.node(id).ifPresent(node -> {
        final Classifier copy = model.add(((Classifier) model.find(id).orElseThrow()).copy(model.nextId()));
        diagram.putNode(copy.getId(), node.withBounds(node.bounds().translate(offset, offset)));
        copies.add(copy.getId());
      });
    }
    return List.copyOf(copies);
  }

}
