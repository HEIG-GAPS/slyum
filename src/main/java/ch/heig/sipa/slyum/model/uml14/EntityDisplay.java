package ch.heig.sipa.slyum.model.uml14;

import java.util.Objects;

/**
 * The display of a classifier in a diagram: its compartments, or the display of the project
 * ({@link ClassDisplay}).
 *
 * <p>Immutable, safe for concurrent use.</p>
 *
 * @param useDefault {@code true} to follow the display of the project; the other values are then ignored.
 * @param attributes {@code true} to show the attributes.
 * @param methods {@code true} to show the operations.
 * @param enumValues how the literals of an enumeration are shown.
 */
public record EntityDisplay(boolean useDefault, boolean attributes, boolean methods, EnumValues enumValues) {

  /** The display of a new classifier: the one of the project. */
  public static final EntityDisplay DEFAULT = new EntityDisplay(true, true, true, EnumValues.DEFAULT);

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
  public EntityDisplay {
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

}
