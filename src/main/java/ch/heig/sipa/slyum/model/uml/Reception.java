package ch.heig.sipa.slyum.model.uml;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * A reception of a class (UML 2.5.1, §10.3.4): the declaration that the class reacts to a signal, shown in a
 * compartment “receptions” below the operations, as an operation with the keyword «signal»:
 * {@code «signal» name (parameters)}, the name being the one of the signal received.
 *
 * <p>A member of its class, shown below its operations, with the operations: hidden when they are hidden. Before the
 * signals are drawn (beta.5 of the plan of the class diagram), a reception names its signal by its name (decided by
 * the maintainer on 2026-12-18, D23).</p>
 *
 * <p>Not thread-safe, as its model.</p>
 */
public final class Reception extends Member {

  /** The keyword of a reception (§10.3.4). */
  public static final String SIGNAL = "«signal»";

  /** The name, the one of the signal received. */
  private String name;
  /** The visibility; public by default. */
  private Visibility visibility = Visibility.PUBLIC;
  /** The parameters, the attributes of the signal. */
  private List<Parameter> parameters = List.of();

  /**
   * Creates a public reception without parameter.
   *
   * @param name the name of the signal received, valid ({@link Names}).
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   */
  public Reception(final String name) {
    this.name = Names.check(name);
  }

  /**
   * Returns a copy of the reception, not attached to a class.
   *
   * @return the copy.
   */
  public Reception copy() {
    final Reception copy = new Reception(name);
    copy.visibility = visibility;
    copy.parameters = parameters;
    return copy;
  }

  /**
   * Returns the name.
   *
   * @return the name of the signal received.
   */
  public String getName() {
    return name;
  }

  /**
   * Changes the name.
   *
   * @param newName the name, valid ({@link Names}).
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   */
  public void setName(final String newName) {
    name = Names.check(newName);
    changed();
  }

  /**
   * Returns the visibility.
   *
   * @return the visibility.
   */
  public Visibility getVisibility() {
    return visibility;
  }

  /**
   * Changes the visibility.
   *
   * @param newVisibility the visibility.
   *
   * @throws NullPointerException if the visibility is {@code null}.
   */
  public void setVisibility(final Visibility newVisibility) {
    visibility = Objects.requireNonNull(newVisibility, "visibility");
    changed();
  }

  /**
   * Returns the parameters.
   *
   * @return the parameters, in order, unmodifiable.
   */
  public List<Parameter> getParameters() {
    return List.copyOf(parameters);
  }

  /**
   * Changes the parameters.
   *
   * @param newParameters the parameters.
   *
   * @throws NullPointerException if the list or a parameter is {@code null}.
   */
  public void setParameters(final List<Parameter> newParameters) {
    parameters = List.copyOf(newParameters);
    changed();
  }

  /**
   * Changes the reception from a text typed in the diagram: {@code [visibility] name ['(' [parameter, …] ')']}, each
   * parameter read by {@link Parameter#parse(String)}. The visibility keeps its value when it is not typed, the
   * parameters when the parentheses are not typed; what follows the parentheses is ignored.
   *
   * @param text the text typed.
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME}, {@link ValidationError#INVALID_TYPE},
   *                        {@link ValidationError#INVALID_MULTIPLICITY} or {@link ValidationError#UNKNOWN_PROPERTY}
   *                        if a part is not valid; the reception is then unchanged.
   */
  public void setText(final String text) {
    final FeatureNotation.Visible visible = FeatureNotation.visible(text, visibility);
    final String rest = visible.rest();
    final int open = rest.indexOf('(');
    final String newName = Names.check((open < 0 ? rest : rest.substring(0, open)).strip());
    List<Parameter> newParameters = parameters;
    if (open >= 0) {
      final int close = rest.lastIndexOf(')');
      newParameters = FeatureNotation.split(rest.substring(open + 1, close > open ? close : rest.length())).stream()
          .map(Parameter::parse).toList();
    }
    name = newName;
    visibility = visible.visibility();
    parameters = newParameters;
    changed();
  }

  /**
   * Returns the reception in the notation of UML 2.5.1 (§10.3.4): the keyword «signal», then its visibility, its name
   * and its parameters, as an operation (decided by the maintainer on 2026-12-11 for the constructor, D12).
   *
   * @param view how the parameters are shown; {@link ParametersView#DEFAULT} shows every part of them.
   *
   * @return e.g. {@code «signal» + Overdue (days : int)}.
   */
  public String toText(final ParametersView view) {
    return SIGNAL + " " + signature(view);
  }

  /**
   * Returns the text of the reception edited in the diagram, read back by {@link #setText(String)}: its visibility,
   * its name and its parameters, without the keyword.
   *
   * @return e.g. {@code + Overdue (days : int)}.
   */
  public String toEditText() {
    return signature(ParametersView.DEFAULT);
  }

  /**
   * Returns the visibility, the name and the parameters of the reception.
   *
   * @param view how the parameters are shown.
   *
   * @return e.g. {@code + Overdue (days : int)}.
   */
  private String signature(final ParametersView view) {
    final String shown = parameters.stream().map(parameter -> switch (view) {
      case NAME -> parameter.name();
      case TYPE -> parameter.type().toString();
      case NOTHING -> "";
      case DEFAULT, TYPE_AND_NAME -> parameter.toString();
    }).collect(Collectors.joining(", "));
    return visibility.symbol() + " " + name + " (" + shown + ")";
  }

}
