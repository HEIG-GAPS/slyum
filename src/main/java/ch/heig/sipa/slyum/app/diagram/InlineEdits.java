package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.model.project.Note;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.uml.Property;
import ch.heig.sipa.slyum.model.uml.Reception;
import ch.heig.sipa.slyum.model.uml.AssociationClass;
import ch.heig.sipa.slyum.model.uml.Binary;
import ch.heig.sipa.slyum.model.uml.Dependency;
import ch.heig.sipa.slyum.model.uml.Classifier;
import ch.heig.sipa.slyum.model.uml.EnumerationLiteral;
import ch.heig.sipa.slyum.model.uml.Member;
import ch.heig.sipa.slyum.model.uml.Operation;
import ch.heig.sipa.slyum.model.uml.Multi;
import ch.heig.sipa.slyum.model.uml.Multiplicity;
import ch.heig.sipa.slyum.model.uml.Names;
import ch.heig.sipa.slyum.model.uml.Element;
import ch.heig.sipa.slyum.render.uml.ClassDiagramFigures;
import ch.heig.sipa.slyum.render.uml.ClassifierFigure;
import ch.heig.sipa.slyum.render.uml.LinkFigure;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;

import java.util.function.Consumer;

/**
 * Chooses the text that a double-click edits in place in a {@link DiagramView}, and how the text typed is applied to
 * the model: the name or a member of a classifier, a label of a link (name, role, multiplicity), a label of an n-ary
 * association at one of its classifiers (role, multiplicity, as the text boxes of Slyum 5.x, issue 126 of GitLab), the
 * text of a note (shared by the diagrams that show it, issue #116 of GitHub).
 *
 * <p>The field itself is placed, committed and cancelled by the view ({@link Opener}).</p>
 *
 * <p>Confined to the JavaFX Application Thread.</p>
 */
final class InlineEdits {

  /** The smallest width of the field of edition of a note, in pixels. */
  public static final double NOTE_EDITOR_WIDTH = 320;
  /** The smallest height of the field of edition of a note, in pixels. */
  public static final double NOTE_EDITOR_HEIGHT = 200;
  /** The key of the name of a rename, for the history. */
  private static final String ACTION_RENAME = "action.rename";
  /** The key of the name of the edition of a role, for the history. */
  private static final String ACTION_ROLE = "action.edit.role";
  /** The key of the name of the edition of a multiplicity, for the history. */
  private static final String ACTION_MULTIPLICITY = "action.edit.multiplicity";

  /**
   * Opens a field of edition over a rectangle of the diagram.
   */
  @FunctionalInterface
  interface Opener {

    /**
     * Places a field of edition over a rectangle of the diagram and gives it the focus.
     *
     * @param field the field, holding the current text.
     * @param bounds the rectangle, in the units of the diagram.
     * @param apply applies the text typed; a {@link ch.heig.sipa.slyum.model.uml.ModelException} keeps the field
     *     open.
     * @param actionKey the key of the name of the action, for the history.
     */
    void open(TextInputControl field, Rectangle bounds, Consumer<String> apply, String actionKey);

  }

  /** The view edited. */
  private final DiagramView view;
  /** Opens the fields of edition. */
  private final Opener opener;

  /**
   * Creates the editions of a view.
   *
   * @param view the view.
   * @param opener opens the fields of edition over the view.
   */
  InlineEdits(final DiagramView view, final Opener opener) {
    this.view = view;
    this.opener = opener;
  }

  /**
   * Opens the edition of what a hit found, if it has a text.
   *
   * @param hit the hit under the double-click.
   */
  @SuppressWarnings("java:S6878")
  void edit(final ClassDiagramFigures.Hit hit) {
    switch (hit) {
      case ClassDiagramFigures.EntityHit entity ->
          entity.line().filter(found -> found.index() != ClassifierFigure.STEREOTYPE)
                .ifPresent(found -> editEntityLine(entity.id(), found));
      case ClassDiagramFigures.LinkHit link -> editLink(link);
      case ClassDiagramFigures.MultiLabelHit label -> editMultiLabel(label);
      case ClassDiagramFigures.NoteHit note -> editNote(note.index());
      default -> {
        // The diamond and the lines of an n-ary association or of a note have no text.
      }
    }
  }

  /**
   * Opens the edition of a line of a classifier.
   *
   * @param id the identifier of the classifier.
   * @param line the line.
   */
  void editEntityLine(final int id, final ClassifierFigure.Line line) {
    final Classifier classifier = (Classifier) project().getModel().find(id).orElseThrow();
    if (line.index() == ClassifierFigure.NAME) {
      opener.open(new TextField(classifier.getName()), line.bounds(), text -> classifier.setName(Names.sanitize(text)),
                  ACTION_RENAME);
      return;
    }
    final Member member = classifier.getMembers().get(line.index());
    switch (member) {
      case Property property -> opener.open(new TextField(property.toEditText()), line.bounds(),
                                              property::setText, "action.edit.attribute");
      case Operation operation -> opener.open(new TextField(operation.toEditText()), line.bounds(), operation::setText,
                                        "action.edit.method");
      case Reception reception -> opener.open(new TextField(reception.toEditText()), line.bounds(), reception::setText,
                                              "action.edit.reception");
      case EnumerationLiteral value -> opener.open(new TextField(value.getName()), line.bounds(),
                                          text -> value.setName(Names.sanitize(text)), "action.edit.value");
    }
  }

  /**
   * Opens the edition of a label of a link: the name of an association or of a dependency, a role, a multiplicity.
   * Only the binary associations, those of the association classes (without name) and the dependencies have labels
   * (see {@link ClassDiagramFigures}), and a link of the figures is always an element of the model.
   *
   * @param link the link and its label.
   */
  private void editLink(final ClassDiagramFigures.LinkHit link) {
    if (link.label().isEmpty()) {
      return;
    }
    final LinkFigure.Label label = link.label().get();
    final Element element = project().getModel().find(link.id()).orElseThrow();
    if (element instanceof Binary binary) {
      editBinaryLabel(binary, label);
      return;
    }
    if (element instanceof AssociationClass associationClass) {
      editBinaryLabel(associationClass.getAssociation(), label);
      return;
    }
    final Dependency dependency = (Dependency) element;
    opener.open(new TextField(dependency.getLabel()), label.bounds(),
                text -> project().getModel().relabel(dependency, text), ACTION_RENAME);
  }

  /**
   * Opens the edition of a label of a binary association: its name, the name of a role, or a multiplicity.
   *
   * @param binary the association.
   * @param label the label, with the end of its role or multiplicity.
   */
  private void editBinaryLabel(final Binary binary, final LinkFigure.Label label) {
    if (label.kind() == LinkFigure.LabelKind.NAME) {
      opener.open(new TextField(binary.getName()), label.bounds(), binary::setName, ACTION_RENAME);
      return;
    }
    editRole(binary.getMemberEnds().get(label.end()), label);
  }

  /**
   * Opens the edition of a label of an n-ary association at one of its classifiers: the name of its role or its
   * multiplicity; the figures find only the labels of a role of the association.
   *
   * @param hit the association, the classifier of the role and the label.
   */
  private void editMultiLabel(final ClassDiagramFigures.MultiLabelHit hit) {
    final Multi multi = (Multi) project().getModel().find(hit.id()).orElseThrow();
    multi.getMemberEnds().stream().filter(role -> role.getEndType().getId() == hit.entityId()).findFirst()
         .ifPresent(role -> editRole(role, hit.label()));
  }

  /**
   * Opens the edition of a label of a role: its name or its multiplicity.
   *
   * @param role the role.
   * @param label the label: {@link LinkFigure.LabelKind#ROLE} or {@link LinkFigure.LabelKind#MULTIPLICITY}.
   */
  private void editRole(final Property role, final LinkFigure.Label label) {
    if (label.kind() == LinkFigure.LabelKind.ROLE) {
      opener.open(new TextField(role.getName()), label.bounds(), text -> role.setName(Names.sanitize(text)),
                  ACTION_ROLE);
      return;
    }
    opener.open(new TextField(role.getMultiplicity().toString()), label.bounds(),
                text -> role.setMultiplicity(Multiplicity.parse(text)), ACTION_MULTIPLICITY);
  }

  /**
   * Opens the edition of the text of a note, on several lines, over the note: at least {@value #NOTE_EDITOR_WIDTH} by
   * {@value #NOTE_EDITOR_HEIGHT} pixels, so that the text stays readable whatever the size of the note. The text is
   * that of every diagram that shows the note ({@link Project#setNoteText}).
   *
   * @param index the position of the note in the diagram.
   */
  void editNote(final int index) {
    final Note note = view.diagram().getNotes().get(index);
    final TextArea area = new TextArea(note.text());
    area.setWrapText(true);
    opener.open(area, view.figures().notes().get(index).bounds(), text -> project().setNoteText(note.id(), text),
                "action.edit.note");
    area.setPrefWidth(Math.max(area.getPrefWidth(), NOTE_EDITOR_WIDTH));
    area.setPrefHeight(Math.max(area.getPrefHeight(), NOTE_EDITOR_HEIGHT));
  }

  /**
   * Returns the project of the view.
   *
   * @return the project.
   */
  private Project project() {
    return view.project();
  }

}
