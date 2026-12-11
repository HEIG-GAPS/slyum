package ch.heig.sipa.slyum.app;

import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Labeled;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.Tooltip;
import javafx.scene.text.Text;

import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * The tooltip of a text shortened with an ellipsis: a label, a check box or a radio button too narrow for its text
 * shows its whole text in a tooltip, so that the user reads it without widening the panel or the window.
 *
 * <p><b>Algorithm</b>: after each change of the text drawn by its skin (the node of style class {@value #TEXT_CLASS},
 * shortened or not by each layout, watched once the control has a skin) and each change of its text, the text drawn is
 * compared with the text of the control: it is shortened when it differs from it and ends with the ellipsis of the
 * control. The control then gets a tooltip holding its whole text, removed once the text fits again. A tooltip set by
 * someone else is never replaced nor removed: the tooltips of this class are marked by the property {@value #MARK} of
 * the tooltip.</p>
 *
 * <p>Confined to the JavaFX Application Thread.</p>
 */
final class TruncatedTexts {

  // *******************************************************************************************************************
  // Constants
  // *******************************************************************************************************************

  /** The property marking a tooltip set by this class. */
  public static final String MARK = "slyum.truncatedText";
  /** The style class of the text drawn by the skin of a labeled control. */
  private static final String TEXT_CLASS = "text";
  /** The character marking a mnemonic in the text of a control. */
  private static final Pattern MNEMONIC = Pattern.compile("_");

  // *******************************************************************************************************************
  // Construction & Initialization
  // *******************************************************************************************************************

  /**
   * No instance: static helpers only.
   */
  private TruncatedTexts() {
  }

  // *******************************************************************************************************************
  // Installation
  // *******************************************************************************************************************

  /**
   * Watches every labeled control of a tree of nodes, the content of the tabs and of the scroll panes included, which
   * are not children of their control before it has a skin.
   *
   * @param root the root of the tree, itself watched if it is a labeled control.
   */
  static void installAll(final Node root) {
    if (root instanceof Labeled labeled) {
      install(labeled);
    }
    childrenOf(root).forEach(TruncatedTexts::installAll);
  }

  /**
   * Returns the nodes held by a node: the contents of the tabs of a tab pane, the content of a scroll pane, the
   * children of another parent.
   *
   * @param node the node.
   *
   * @return the nodes held, without {@code null}; none for a node that is not a parent.
   */
  private static List<Node> childrenOf(final Node node) {
    return switch (node) {
      case TabPane tabs -> tabs.getTabs().stream().map(Tab::getContent).filter(Objects::nonNull).toList();
      case ScrollPane scroll -> Stream.ofNullable(scroll.getContent()).toList();
      case Parent parent -> parent.getChildrenUnmodifiable();
      case null, default -> List.of();
    };
  }

  /**
   * Watches a labeled control: its tooltip shows its whole text while its text is shortened.
   *
   * @param labeled the control.
   */
  static void install(final Labeled labeled) {
    labeled.skinProperty().addListener((observable, before, after) -> watchDrawnText(labeled));
    labeled.textProperty().addListener((observable, before, after) -> update(labeled));
    watchDrawnText(labeled);
  }

  /**
   * Watches the text drawn by the skin of a control, if it has one, then updates its tooltip.
   *
   * @param labeled the control.
   */
  private static void watchDrawnText(final Labeled labeled) {
    if (labeled.lookup("." + TEXT_CLASS) instanceof Text text) {
      text.textProperty().addListener((observable, before, after) -> update(labeled));
    }
    update(labeled);
  }

  /**
   * Gives a control the tooltip of its whole text if its text is shortened, removes it otherwise; a tooltip set by
   * someone else is kept.
   *
   * @param labeled the control.
   */
  static void update(final Labeled labeled) {
    final Tooltip current = labeled.getTooltip();
    final boolean ours = current != null && current.getProperties().containsKey(MARK);
    if (current != null && !ours) {
      return;
    }
    if (!isTruncated(labeled)) {
      labeled.setTooltip(null);
      return;
    }
    final String whole = wholeText(labeled);
    if (current != null && whole.equals(current.getText())) {
      return;
    }
    final Tooltip tooltip = new Tooltip(whole);
    tooltip.setWrapText(true);
    tooltip.getProperties().put(MARK, Boolean.TRUE);
    labeled.setTooltip(tooltip);
  }

  /**
   * Tells whether the text drawn by a control is shortened.
   *
   * @param labeled the control.
   *
   * @return {@code true} if the text drawn by its skin differs from its text and ends with its ellipsis; {@code false}
   *         before it has a skin.
   */
  static boolean isTruncated(final Labeled labeled) {
    final Node node = labeled.lookup("." + TEXT_CLASS);
    if (!(node instanceof Text text)) {
      return false;
    }
    final String ellipsis = labeled.getEllipsisString();
    final String whole = wholeText(labeled);
    return !ellipsis.isEmpty() && !text.getText().equals(whole) && text.getText().endsWith(ellipsis);
  }

  /**
   * Returns the text of a control as it is read, without the mark of its mnemonic.
   *
   * @param labeled the control.
   *
   * @return the text, empty if it has none.
   */
  private static String wholeText(final Labeled labeled) {
    final String text = labeled.getText() == null ? "" : labeled.getText();
    return labeled.isMnemonicParsing() ? MNEMONIC.matcher(text).replaceFirst("") : text;
  }

}
