package ch.heig.sipa.slyum.model.uml14;

/**
 * How the parameters of a method are shown in the diagram.
 *
 * <p>The names of the constants are saved in the files ({@code view="TYPE_AND_NAME"}): they never change.</p>
 *
 * <p>Immutable, safe for concurrent use.</p>
 */
public enum ParametersView {

  /** The choice of the diagram applies. */
  DEFAULT,

  /** The names of the parameters only. */
  NAME,

  /** No parameter, only the parentheses. */
  NOTHING,

  /** The types of the parameters only. */
  TYPE,

  /** The names and the types of the parameters: {@code name : type}. */
  TYPE_AND_NAME

}
