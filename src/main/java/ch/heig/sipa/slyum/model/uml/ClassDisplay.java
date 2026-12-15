package ch.heig.sipa.slyum.model.uml;

import java.util.Objects;

/**
 * The display of the class diagrams of a project by default: the compartments of the classifiers, the parameters of
 * the operations, the literals of the enumerations and the types. Each classifier may override the compartments
 * ({@link ClassifierDisplay}), each operation its parameters ({@link Operation#getParametersView()}).
 *
 * <p>Immutable, safe for concurrent use.</p>
 *
 * @param entities the compartments shown.
 * @param parameters how the parameters are shown, never {@link ParametersView#DEFAULT}.
 * @param enumValues {@code true} to show the literals of the enumerations.
 * @param types {@code true} to show the types of the attributes and the return types.
 */
public record ClassDisplay(ViewEntity entities, ParametersView parameters, boolean enumValues, boolean types) {

  /** The display of a new project, as in Slyum 5.x: everything is shown. */
  public static final ClassDisplay DEFAULT = new ClassDisplay(ViewEntity.ALL, ParametersView.TYPE_AND_NAME, true,
                                                              true);

  /**
   * Checks the display.
   *
   * @param entities the compartments shown.
   * @param parameters how the parameters are shown.
   * @param enumValues {@code true} to show the literals.
   * @param types {@code true} to show the types.
   *
   * @throws NullPointerException if a value is {@code null}.
   * @throws IllegalArgumentException if the parameters are {@link ParametersView#DEFAULT}.
   */
  public ClassDisplay {
    Objects.requireNonNull(entities, "entities");
    Objects.requireNonNull(parameters, "parameters");
    if (parameters == ParametersView.DEFAULT) {
      throw new IllegalArgumentException("The display of a project chooses how the parameters are shown.");
    }
  }

  /**
   * Returns how the parameters of an operation are shown.
   *
   * @param operation the operation.
   *
   * @return the choice of the operation, or the one of the project if the operation has none.
   */
  public ParametersView parametersOf(final Operation operation) {
    return operation.getParametersView() == ParametersView.DEFAULT ? parameters : operation.getParametersView();
  }

}
