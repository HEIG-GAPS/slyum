package ch.heig.sipa.slyum.model.uml;

import java.util.Objects;
import java.util.Optional;

/**
 * The display of a classifier in a diagram: its compartments, or the display of the project
 * ({@link ClassDisplay}).
 *
 * <p>The compartments of a class or an interface are chosen as Slyum 5.x, from its context menu or its properties:
 * those of the project ({@link #compartments()} empty), or one of the choices of {@link ViewEntity}
 * ({@link #withCompartments(ViewEntity)}).</p>
 *
 * <p>Immutable, safe for concurrent use.</p>
 *
 * @param useDefault {@code true} to follow the display of the project; the other values are then ignored.
 * @param attributes {@code true} to show the attributes.
 * @param methods {@code true} to show the operations.
 * @param enumValues how the literals of an enumeration are shown.
 */
public record ClassifierDisplay(boolean useDefault, boolean attributes, boolean methods, EnumValues enumValues) {

  /** The display of a new classifier: the one of the project. */
  public static final ClassifierDisplay DEFAULT = new ClassifierDisplay(true, true, true, EnumValues.DEFAULT);

  /**
   * How the literals of an enumeration are shown.
   *
   * <p>The names of the constants are saved in the files: they never change.</p>
   */
  public enum EnumValues {

    /** As the display of the project. */
    DEFAULT,

    /** Shown. */
    VISIBLE,

    /** Hidden. */
    HIDE

  }

  /**
   * Checks the display.
   *
   * @param useDefault {@code true} to follow the display of the project.
   * @param attributes {@code true} to show the attributes.
   * @param methods {@code true} to show the operations.
   * @param enumValues how the literals are shown.
   *
   * @throws NullPointerException if the display of the literals is {@code null}.
   */
  public ClassifierDisplay {
    Objects.requireNonNull(enumValues, "enumValues");
  }

  /**
   * Tells whether the attributes are shown.
   *
   * @param project the display of the project.
   *
   * @return the choice of the classifier, or the one of the project.
   */
  public boolean showsAttributes(final ClassDisplay project) {
    return useDefault ? project.entities().attributes() : attributes;
  }

  /**
   * Tells whether the operations are shown.
   *
   * @param project the display of the project.
   *
   * @return the choice of the classifier, or the one of the project.
   */
  public boolean showsMethods(final ClassDisplay project) {
    return useDefault ? project.entities().methods() : methods;
  }

  /**
   * Tells whether the literals of an enumeration are shown.
   *
   * @param project the display of the project.
   *
   * @return the choice of the classifier, or the one of the project.
   */
  public boolean showsEnumValues(final ClassDisplay project) {
    return switch (enumValues) {
      case DEFAULT -> project.enumValues();
      case VISIBLE -> true;
      case HIDE -> false;
    };
  }

  /**
   * Returns the compartments chosen for the classifier.
   *
   * @return the choice of the attributes and the operations shown, or nothing when the classifier follows the display
   *     of the project.
   */
  public Optional<ViewEntity> compartments() {
    if (useDefault) {
      return Optional.empty();
    }
    if (attributes) {
      return Optional.of(methods ? ViewEntity.ALL : ViewEntity.ONLY_ATTRIBUTES);
    }
    return Optional.of(methods ? ViewEntity.ONLY_METHODS : ViewEntity.NOTHING);
  }

  /**
   * Returns this display with other compartments, the display of the literals kept.
   *
   * @param compartments the attributes and the operations shown, or {@code null} to follow the display of the
   *     project.
   *
   * @return the new display; when it follows the project, the compartments are those of a new classifier.
   */
  public ClassifierDisplay withCompartments(final ViewEntity compartments) {
    if (compartments == null) {
      return new ClassifierDisplay(true, true, true, enumValues);
    }
    return new ClassifierDisplay(false, compartments.attributes(), compartments.methods(), enumValues);
  }

}
