package ch.heig.sipa.slyum.render.uml;

import ch.heig.sipa.slyum.geometry.Doubles;
import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.EdgeLayout;
import ch.heig.sipa.slyum.model.project.MultiLayout;
import ch.heig.sipa.slyum.model.project.NodeLayout;
import ch.heig.sipa.slyum.model.project.Note;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.uml.Association;
import ch.heig.sipa.slyum.model.uml.AssociationClass;
import ch.heig.sipa.slyum.model.uml.Binary;
import ch.heig.sipa.slyum.model.uml.UmlModel;
import ch.heig.sipa.slyum.model.uml.Dependency;
import ch.heig.sipa.slyum.model.uml.Realization;
import ch.heig.sipa.slyum.model.uml.Specialization;
import ch.heig.sipa.slyum.model.uml.Substitution;
import ch.heig.sipa.slyum.model.uml.Classifier;
import ch.heig.sipa.slyum.model.uml.Generalization;
import ch.heig.sipa.slyum.model.uml.Nesting;
import ch.heig.sipa.slyum.model.uml.Multi;
import ch.heig.sipa.slyum.model.uml.Navigation;
import ch.heig.sipa.slyum.model.uml.Relationship;
import ch.heig.sipa.slyum.model.uml.Property;
import ch.heig.sipa.slyum.model.uml.Element;
import ch.heig.sipa.slyum.render.LineStyle;
import ch.heig.sipa.slyum.render.Painter;
import ch.heig.sipa.slyum.render.TextMeasurer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * The figures of a class diagram, laid out from the project: one per classifier shown, per link, per n-ary
 * association and per note. The canvas of the application draws them and finds what the pointer is on; the exports
 * draw them on their own surface, so that an export looks exactly like the screen.
 *
 * <p>The line of an association class is laid out after the links, from the point of its association closest to
 * the first point of its route (the middle of the association without route): the user slides it along the
 * association.</p>
 *
 * <p><b>Order of drawing</b> (and reverse order of the hit test, but for the lines of the notes, found last): the
 * links, the classifiers, the diamonds of the n-ary associations, the lines of the notes, the notes.</p>
 *
 * <p><b>Notation of the links</b> (UML 2.5.1, §2.2 of AGENTS.md): an association is a solid line, with an arrow at a
 * navigable end and a diamond at the aggregate (first end) of an aggregation or a composition; a generalization a
 * solid line with a triangle at the parent, dashed for a realization (a class towards an interface); an inner class a
 * solid line with a circled plus at the enclosing classifier; a dependency a dashed line with an arrow at the
 * supplier; the line of an association class and of a note is dashed.</p>
 *
 * <p><b>Dashes</b>: as Slyum 5.x, long dashes for the dependencies and the realizations, medium for the line of an
 * association class, short for the lines of the notes ({@link LineStyle}).</p>
 *
 * <p><b>Crossings</b> ({@link #jump}): as Slyum 5.x, a line jumps over each line of the same style (solid or dashes)
 * drawn before it, but a generalization over another generalization, so that the generalizations sharing a parent
 * stay joined.</p>
 *
 * <p>Immutable, safe for concurrent use once laid out.</p>
 */
public final class ClassDiagramFigures {

  /** The size of a diamond of an n-ary association placed automatically. */
  public static final double DIAMOND = 30;
  /** The factor of the half of a size. */
  private static final double HALF = 0.5;

  /**
   * What is at a point of the diagram.
   */
  public sealed interface Hit {

    /**
     * Returns the identifier of the element of the model hit.
     *
     * @return the identifier of the classifier or of the relation, or -1 for a note or the line of a note.
     */
    int elementId();

  }

  /**
   * A classifier, and the line of text under the point, if any.
   *
   * @param id the identifier of the classifier.
   * @param line the line of text, or nothing.
   */
  public record EntityHit(int id, Optional<ClassifierFigure.Line> line) implements Hit {

    /**
     * Returns the identifier of the element of the model hit.
     *
     * @return the identifier of the classifier.
     */
    @Override
    public int elementId() {
      return id;
    }

  }

  /**
   * A link: a relation, the line of an association class or of an n-ary association, and the label under the point,
   * if any.
   *
   * @param id the identifier of the relation or of the association class.
   * @param label the label, or nothing.
   */
  public record LinkHit(int id, Optional<LinkFigure.Label> label) implements Hit {

    /**
     * Returns the identifier of the element of the model hit.
     *
     * @return the identifier of the relation or of the association class.
     */
    @Override
    public int elementId() {
      return id;
    }

  }

  /**
   * The diamond of an n-ary association.
   *
   * @param id the identifier of the association.
   */
  public record MultiHit(int id) implements Hit {

    /**
     * Returns the identifier of the element of the model hit.
     *
     * @return the identifier of the association.
     */
    @Override
    public int elementId() {
      return id;
    }

  }

  /**
   * A label at the end of a line of an n-ary association, next to a classifier: the name of the role of the
   * classifier or its multiplicity (issue 126 of GitLab).
   *
   * @param id the identifier of the association.
   * @param entityId the identifier of the classifier of the role.
   * @param label the label.
   */
  public record MultiLabelHit(int id, int entityId, LinkFigure.Label label) implements Hit {

    /**
     * Returns the identifier of the element of the model hit.
     *
     * @return the identifier of the association.
     */
    @Override
    public int elementId() {
      return id;
    }

  }

  /**
   * A note.
   *
   * @param index the position of the note in the diagram.
   */
  public record NoteHit(int index) implements Hit {

    /**
     * Returns the identifier of the element of the model hit.
     *
     * @return -1: a note is not an element of the model.
     */
    @Override
    public int elementId() {
      return -1;
    }

  }

  /**
   * The line of a note, attaching it to an element.
   *
   * @param note the position of the note in the diagram.
   * @param link the position of the line among the lines of the note.
   */
  public record NoteLineHit(int note, int link) implements Hit {

    /**
     * Returns the identifier of the element of the model hit.
     *
     * @return -1: the line of a note is not an element of the model.
     */
    @Override
    public int elementId() {
      return -1;
    }

  }

  /**
   * The key of the line of a note.
   *
   * @param note the position of the note in the diagram.
   * @param link the position of the line among the lines of the note ({@link Note#links()}).
   */
  public record NoteLine(int note, int link) implements Comparable<NoteLine> {

    /** The order of the keys: by note, then by line. */
    private static final Comparator<NoteLine> ORDER = Comparator.comparingInt(NoteLine::note)
                                                                .thenComparingInt(NoteLine::link);

    /**
     * Compares this key with another one, by note then by line.
     *
     * @param other the other key.
     *
     * @return a negative number, zero or a positive number if this key comes before, with or after the other one.
     */
    @Override
    public int compareTo(final NoteLine other) {
      return ORDER.compare(this, other);
    }

  }

  /** The style of the diagram. */
  private final DiagramStyle style;
  /** The step of the grid of the diagram, followed by the sizes of the figures and the ends of the links. */
  private final double grid;
  /** The figures of the classifiers, by identifier. */
  private final Map<Integer, ClassifierFigure> entities = new LinkedHashMap<>();
  /** The figures of the links, by identifier of the relation or of the association class. */
  private final Map<Integer, LinkFigure> links = new LinkedHashMap<>();
  /** The figures of the lines of the n-ary associations, by identifier of the association. */
  private final Map<Integer, List<LinkFigure>> multiLines = new LinkedHashMap<>();
  /** The classifiers of the lines of the n-ary associations, by association, in the order of the lines. */
  private final Map<Integer, List<Integer>> multiEnds = new LinkedHashMap<>();
  /** The diamonds of the n-ary associations, by identifier. */
  private final Map<Integer, Rectangle> diamonds = new LinkedHashMap<>();
  /** The figures of the notes, in order. */
  private final List<NoteFigure> notes = new ArrayList<>();
  /** The figures of the lines of the notes, by note and line; a line to an element not shown has no figure. */
  private final Map<NoteLine, LinkFigure> noteLines = new LinkedHashMap<>();
  /** The identifiers of the generalizations laid out, which do not jump over each other. */
  private final Set<Integer> inheritances = new HashSet<>();

  /**
   * A line drawn, over which the lines drawn after it jump.
   *
   * @param route the route of the line.
   * @param style its style.
   * @param inheritance {@code true} for a generalization.
   */
  private record Drawn(List<Point> route, LineStyle style, boolean inheritance) {
  }

  /**
   * Creates the figures.
   *
   * @param style the style of the diagram.
   * @param grid the step of the grid of the diagram, zero for none.
   */
  private ClassDiagramFigures(final DiagramStyle style, final double grid) {
    this.style = style;
    this.grid = grid;
  }

  /**
   * Lays out the figures of a diagram.
   *
   * @param project the project of the diagram.
   * @param diagram the diagram.
   * @param style the style of the drawing.
   * @param measurer the measure of the texts.
   *
   * @return the figures.
   */
  public static ClassDiagramFigures layout(final Project project, final Diagram diagram, final DiagramStyle style,
                                           final TextMeasurer measurer) {
    final ClassDiagramFigures figures = new ClassDiagramFigures(style, diagram.getGridSize());
    final UmlModel model = project.modelOf(diagram);
    for (final Map.Entry<Integer, NodeLayout> node : diagram.getNodes().entrySet()) {
      model.find(node.getKey(), Classifier.class).ifPresent(
          entity -> figures.entities.put(entity.getId(), ClassifierFigure.layout(entity, node.getValue(),
                                                                             project.getDisplay(), style, measurer,
                                                                             figures.grid)));
    }
    for (final Map.Entry<Integer, MultiLayout> multi : diagram.getMultis().entrySet()) {
      model.find(multi.getKey()).filter(Multi.class::isInstance).map(Multi.class::cast)
           .ifPresent(association -> figures.multi(association, multi.getValue(), measurer));
    }
    for (final boolean classLines : new boolean[] {false, true}) {
      for (final Map.Entry<Integer, EdgeLayout> edge : diagram.getEdges().entrySet()) {
        if (edge.getKey() < 0 == classLines) {
          model.find(Math.abs(edge.getKey())).ifPresent(
              element -> figures.link(edge.getKey(), element, edge.getValue(), measurer));
        }
      }
    }
    final List<Note> diagramNotes = diagram.getNotes();
    for (int index = 0; index < diagramNotes.size(); index++) {
      final NoteFigure figure = NoteFigure.layout(diagramNotes.get(index), style, measurer, figures.grid);
      figures.notes.add(figure);
      final List<Note.Link> links = figure.note().links();
      for (int link = 0; link < links.size(); link++) {
        final EdgeLayout route = links.get(link).route();
        final NoteLine key = new NoteLine(index, link);
        figures.bounds(links.get(link).elementId(), route.points()).ifPresent(target -> figures.noteLines.put(
            key, LinkFigure.layout(route, figure.bounds(), target, figures.grid, LineStyle.DASHED,
                                   ends(Ends.NONE, Ends.NONE),
                                   LinkFigure.Texts.NONE, style.font(), measurer)));
      }
    }
    figures.jump();
    return figures;
  }

  /**
   * Makes every line jump over the lines drawn before it, in the order of drawing: the lines of the n-ary
   * associations, the links, the lines of the notes.
   */
  private void jump() {
    final List<Drawn> drawn = new ArrayList<>();
    multiLines.values().forEach(lines -> lines.replaceAll(line -> over(line, false, drawn)));
    links.replaceAll((id, link) -> over(link, inheritances.contains(id), drawn));
    noteLines.replaceAll((key, line) -> over(line, false, drawn));
  }

  /**
   * Makes a line jump over the lines drawn before it of the same style, with the radius of the style of the drawing,
   * then adds it to them.
   *
   * @param line the line.
   * @param inheritance {@code true} for a generalization, which does not jump over a generalization.
   * @param drawn the lines drawn before it; receives this one.
   *
   * @return the line with its jumps.
   */
  private LinkFigure over(final LinkFigure line, final boolean inheritance, final List<Drawn> drawn) {
    final List<List<Point>> under = drawn.stream()
                                         .filter(other -> other.style() == line.style()
                                                          && !(inheritance && other.inheritance()))
                                         .map(Drawn::route).toList();
    drawn.add(new Drawn(line.points(), line.style(), inheritance));
    return line.over(under, style.jumps());
  }

  /**
   * Lays out an n-ary association: its diamond, at the centre of its classifiers when it has no place yet, and its
   * lines with the roles and multiplicities at the classifiers.
   *
   * @param multi the association.
   * @param layout its layout.
   * @param measurer the measure of the texts.
   */
  private void multi(final Multi multi, final MultiLayout layout, final TextMeasurer measurer) {
    final List<Rectangle> ends = multi.getClassifiers().stream().map(entity -> entities.get(entity.getId()))
                                      .filter(Objects::nonNull).map(ClassifierFigure::bounds).toList();
    Rectangle diamond = layout.bounds();
    if (Doubles.isZero(diamond.width()) && !ends.isEmpty()) {
      final Point centre = Rectangle.union(ends).center();
      diamond = new Rectangle(centre.x() - DIAMOND * HALF, centre.y() - DIAMOND * HALF, DIAMOND, DIAMOND);
    }
    diamonds.put(multi.getId(), diamond);
    final List<LinkFigure> lines = new ArrayList<>();
    final List<Integer> lineEnds = new ArrayList<>();
    for (final Property role : multi.getMemberEnds()) {
      final ClassifierFigure figure = entities.get(role.getEndType().getId());
      if (figure == null) {
        continue;
      }
      lineEnds.add(role.getEndType().getId());
      final EdgeLayout line = layout.lines().getOrDefault(role.getEndType().getId(), EdgeLayout.of(layout.color()));
      final EdgeLayout atEntity = line.withLabels(null, endLast(line.roles()), endLast(line.multiplicities()));
      lines.add(LinkFigure.layout(atEntity, diamond, figure.bounds(), grid, LineStyle.SOLID,
                                  ends(Ends.NONE, Ends.NONE),
                                  new LinkFigure.Texts("", List.of("", role.toEndText()),
                                                       List.of("", role.getMultiplicity().toString())),
                                  style.font(), measurer));
    }
    multiLines.put(multi.getId(), lines);
    multiEnds.put(multi.getId(), lineEnds);
  }

  /**
   * Moves the place of the single label of the end of a line of an n-ary association to its second end.
   *
   * @param placed the places left by the user, at most one.
   *
   * @return an empty list, or a list whose second place is the one left by the user.
   */
  private static List<Rectangle> endLast(final List<Rectangle> placed) {
    return placed.isEmpty() ? List.of() : List.of(Rectangle.EMPTY, placed.getFirst());
  }

  /**
   * Lays out a link: a relation between two classifiers, the line of the association of an association class shown
   * (its key, its identifier), or its dashed line, from the line of its association to its class (its key,
   * {@link Diagram#classLineKey}), laid out once the lines of the associations are.
   *
   * @param key the key of the link in the diagram.
   * @param element the relation or the association class.
   * @param edge its layout.
   * @param measurer the measure of the texts.
   */
  private void link(final int key, final Element element, final EdgeLayout edge, final TextMeasurer measurer) {
    if (key < 0) {
      classLine(key, element, edge, measurer);
      return;
    }
    if (element instanceof AssociationClass associationClass) {
      if (entities.containsKey(key)) {
        relationLine(associationClass.getAssociation(), true, edge, measurer);
      }
      return;
    }
    if (element instanceof Relationship relationship) {
      relationLine(relationship, false, edge, measurer);
    }
  }

  /**
   * Lays out the dashed line of an association class, from the line of its association, laid out before, to its
   * class; nothing when the line of the association is not drawn.
   *
   * @param key the key of the dashed line ({@link Diagram#classLineKey}).
   * @param element the association class.
   * @param edge the layout of the dashed line.
   * @param measurer the measure of the texts.
   */
  private void classLine(final int key, final Element element, final EdgeLayout edge, final TextMeasurer measurer) {
    // The line of the association is laid out only with its class shown.
    final Optional<Rectangle> line = Optional.ofNullable(links.get(element.getId()))
                                             .map(figure -> around(attachment(figure, edge.points(), true)));
    line.ifPresent(start -> links.put(key, LinkFigure.layout(
        edge, start, entities.get(element.getId()).bounds(), grid, LineStyle.MEDIUM_DASHED,
        ends(Ends.NONE, Ends.NONE), LinkFigure.Texts.NONE, style.font(), measurer)));
  }

  /**
   * Lays out the line of a relation between two classifiers shown, or of the association of an association class,
   * which has no name of its own; an n-ary association has its diamond instead.
   *
   * @param relationship the relation.
   * @param associationClass {@code true} for the association of an association class.
   * @param edge its layout.
   * @param measurer the measure of the texts.
   */
  private void relationLine(final Relationship relationship, final boolean associationClass, final EdgeLayout edge,
                            final TextMeasurer measurer) {
    if (relationship instanceof Multi) {
      return;
    }
    final ClassifierFigure source = entities.get(relationship.getSource().getId());
    final ClassifierFigure target = entities.get(relationship.getTarget().getId());
    if (source == null || target == null) {
      return;
    }
    if (relationship instanceof Specialization) {
      inheritances.add(relationship.getId());
    }
    final LinkFigure.Texts texts = texts(relationship);
    links.put(relationship.getId(), LinkFigure.layout(edge, source.bounds(), target.bounds(), grid,
                                                      styleOf(relationship), endsOf(relationship),
                                                      associationClass ? new LinkFigure.Texts(
                                                          "", texts.roles(), texts.multiplicities(), false) : texts,
                                                      style.font(), measurer));
  }


  /**
   * Returns the style of the line of a relation: long dashes for a dependency of any kind, the realization of an
   * interface by a class included (UML 2.5.1, §7.7.4), solid otherwise, a generalization between two interfaces
   * included.
   *
   * @param relationship the relation.
   *
   * @return the style of its line.
   */
  static LineStyle styleOf(final Relationship relationship) {
    return relationship instanceof Dependency ? LineStyle.LONG_DASHED : LineStyle.SOLID;
  }

  /**
   * Returns the ends of a relation.
   *
   * @param relationship the relation.
   *
   * @return the end at the source and the end at the target.
   */
  static Ends[] endsOf(final Relationship relationship) {
    return switch (relationship) {
      case Binary binary -> ends(firstEnd(binary),
                                 binary.getNavigation() == Navigation.FIRST_TO_SECOND ? Ends.ARROW : Ends.NONE);
      case Generalization _ -> ends(Ends.NONE, Ends.TRIANGLE);
      case Nesting _ -> ends(Ends.NONE, Ends.ANCHOR);
      case Substitution _ -> ends(Ends.NONE, Ends.ARROW);
      case Realization _ -> ends(Ends.NONE, Ends.TRIANGLE);
      case Dependency _ -> ends(Ends.NONE, Ends.ARROW);
      case Association _ -> ends(Ends.NONE, Ends.NONE);
    };
  }

  /**
   * Returns the end of a binary association at its first classifier: the diamond of an aggregation or of a
   * composition, otherwise the arrow of a navigation towards the first classifier.
   *
   * @param binary the association.
   *
   * @return the end at the first classifier.
   */
  private static Ends firstEnd(final Binary binary) {
    return switch (binary.getKind()) {
      case AGGREGATION -> Ends.HOLLOW_DIAMOND;
      case COMPOSITION -> Ends.FILLED_DIAMOND;
      case NONE -> binary.getNavigation() == Navigation.SECOND_TO_FIRST ? Ends.ARROW : Ends.NONE;
    };
  }

  /**
   * Returns the texts of the labels of a relation.
   *
   * @param relationship the relation.
   *
   * @return the name, the roles and the multiplicities of an association, the label of a dependency, nothing else.
   */
  static LinkFigure.Texts texts(final Relationship relationship) {
    return switch (relationship) {
      case Binary binary -> new LinkFigure.Texts(binary.getName(),
                                                 binary.getMemberEnds().stream().map(Property::toEndText).toList(),
                                                 binary.getMemberEnds().stream()
                                                       .map(role -> role.getMultiplicity().toString()).toList(),
                                                 true);
      case Dependency dependency -> new LinkFigure.Texts(dependency.getLabel(), List.of(), List.of(), true);
      default -> LinkFigure.Texts.NONE;
    };
  }

  /**
   * Returns the pair of the ends of a link.
   *
   * @param start the end at the first point.
   * @param end the end at the last point.
   *
   * @return both ends.
   */
  private static Ends[] ends(final Ends start, final Ends end) {
    return new Ends[] {start, end};
  }

  /**
   * Returns the point of a link where a line is attached: the line of an association class, or of a note.
   *
   * @param link the figure of the link.
   * @param route the route of the line, possibly empty; its end at the link keeps its place, brought back on the
   *              link, so that the user can slide it along the link.
   * @param atFirst {@code true} if the line is attached by its first point, {@code false} by its last one.
   *
   * @return the point of the link closest to the end of the route, or the middle of the link without route.
   */
  private static Point attachment(final LinkFigure link, final List<Point> route, final boolean atFirst) {
    if (route.isEmpty()) {
      return LinkFigure.middle(link.points());
    }
    return link.nearest(atFirst ? route.getFirst() : route.getLast());
  }

  /**
   * Returns an empty rectangle at a point: the end of a link attached to a point (the middle of an association).
   *
   * @param point the point.
   *
   * @return the rectangle of size zero.
   */
  private static Rectangle around(final Point point) {
    return new Rectangle(point.x(), point.y(), 0, 0);
  }

  /**
   * Returns the bounds of the figure of an element, as the end of a line of a note.
   *
   * @param id the identifier of the element.
   * @param route the route of the line of the note, possibly empty: a line attached to a link keeps the place of its
   *              last point, brought back on the link.
   *
   * @return the bounds of the classifier, of the diamond, or around the point of the link closest to the last point
   *     of the route (its middle without route); nothing if not shown.
   */
  private Optional<Rectangle> bounds(final int id, final List<Point> route) {
    if (entities.containsKey(id)) {
      return Optional.of(entities.get(id).bounds());
    }
    if (diamonds.containsKey(id)) {
      return Optional.of(diamonds.get(id));
    }
    return Optional.ofNullable(links.get(id)).map(link -> around(attachment(link, route, false)));
  }

  /**
   * Returns the figures of the classifiers.
   *
   * @return the figures by identifier, unmodifiable.
   */
  public Map<Integer, ClassifierFigure> entities() {
    return Map.copyOf(entities);
  }

  /**
   * Returns the figures of the links.
   *
   * @return the figures by identifier of the relation or of the association class, unmodifiable.
   */
  public Map<Integer, LinkFigure> links() {
    return Map.copyOf(links);
  }

  /**
   * Returns the figures of the lines of the notes.
   *
   * @return the figures by note and line, unmodifiable; a line to an element not shown has none.
   */
  public Map<NoteLine, LinkFigure> noteLines() {
    return Map.copyOf(noteLines);
  }

  /**
   * Returns the figures of the notes.
   *
   * @return the figures, in the order of the notes of the diagram, unmodifiable.
   */
  public List<NoteFigure> notes() {
    return List.copyOf(notes);
  }

  /**
   * Returns the figures of the lines of the n-ary associations, from their diamond to their classifiers, with the
   * labels of the roles at the classifiers.
   *
   * @return the lines by identifier of the association, in the order of its roles shown, unmodifiable.
   */
  public Map<Integer, List<LinkFigure>> multiLines() {
    final Map<Integer, List<LinkFigure>> copy = new LinkedHashMap<>();
    multiLines.forEach((id, lines) -> copy.put(id, List.copyOf(lines)));
    return Collections.unmodifiableMap(copy);
  }

  /**
   * Returns the diamonds of the n-ary associations.
   *
   * @return their bounds by identifier, unmodifiable.
   */
  public Map<Integer, Rectangle> diamonds() {
    return Map.copyOf(diamonds);
  }

  /**
   * Returns the smallest rectangle holding every figure, labels included.
   *
   * @return the bounds of the drawing, or {@link Rectangle#EMPTY} for an empty diagram.
   */
  public Rectangle bounds() {
    final List<Rectangle> all = new ArrayList<>();
    entities.values().forEach(figure -> all.add(figure.bounds()));
    all.addAll(diamonds.values());
    notes.forEach(figure -> all.add(figure.bounds()));
    final List<LinkFigure> allLinks = new ArrayList<>(links.values());
    multiLines.values().forEach(allLinks::addAll);
    allLinks.addAll(noteLines.values());
    for (final LinkFigure link : allLinks) {
      link.points().forEach(point -> all.add(around(point)));
      link.labels().forEach(label -> all.add(label.bounds()));
    }
    return Rectangle.union(all);
  }

  /**
   * Draws every figure, in the order of the diagram.
   *
   * @param painter the surface.
   */
  public void paint(final Painter painter) {
    multiLines.values().forEach(lines -> lines.forEach(line -> line.paint(painter, style)));
    links.values().forEach(link -> link.paint(painter, style));
    entities.values().forEach(entity -> entity.paint(painter, style));
    diamonds.values().forEach(diamond -> {
      final List<Point> shape = diamondOf(diamond);
      painter.setFill(style.background());
      painter.fillPolygon(shape);
      painter.setStroke(style.border(), Ends.LINE_WIDTH, LineStyle.SOLID);
      painter.strokePolygon(shape);
    });
    noteLines.values().forEach(link -> link.paint(painter, style));
    notes.forEach(note -> note.paint(painter, style));
  }

  /**
   * Returns the corners of a diamond inscribed in a rectangle.
   *
   * @param bounds the rectangle.
   *
   * @return the top, right, bottom and left corners.
   */
  static List<Point> diamondOf(final Rectangle bounds) {
    final Point centre = bounds.center();
    return List.of(new Point(centre.x(), bounds.y()), new Point(bounds.maxX(), centre.y()),
                   new Point(centre.x(), bounds.maxY()), new Point(bounds.x(), centre.y()));
  }

  /**
   * Finds the figure at a point: the one drawn last first, except the lines of the notes, found last so that the links
   * and labels they cross or touch stay reachable.
   *
   * @param point a point of the diagram.
   *
   * @return what is at the point, or nothing (the background).
   */
  public Optional<Hit> hit(final Point point) {
    return noteAt(point).or(() -> diamondAt(point)).or(() -> entityAt(point)).or(() -> linkAt(point))
                        .or(() -> multiLineAt(point)).or(() -> noteLineAt(point));
  }

  /**
   * Finds the note at a point, the one drawn last first.
   *
   * @param point a point of the diagram.
   *
   * @return the note whose rectangle holds the point, or nothing.
   */
  private Optional<Hit> noteAt(final Point point) {
    for (int index = notes.size() - 1; index >= 0; index--) {
      if (notes.get(index).bounds().contains(point)) {
        return Optional.of(new NoteHit(index));
      }
    }
    return Optional.empty();
  }

  /**
   * Finds the diamond of an n-ary association at a point, the one drawn last first.
   *
   * @param point a point of the diagram.
   *
   * @return the association whose diamond holds the point, or nothing.
   */
  private Optional<Hit> diamondAt(final Point point) {
    for (final Map.Entry<Integer, Rectangle> diamond : reversed(diamonds)) {
      if (diamond.getValue().contains(point)) {
        return Optional.of(new MultiHit(diamond.getKey()));
      }
    }
    return Optional.empty();
  }

  /**
   * Finds the classifier at a point, the one drawn last first, with the line of its texts under the point.
   *
   * @param point a point of the diagram.
   *
   * @return the classifier whose rectangle holds the point, or nothing.
   */
  private Optional<Hit> entityAt(final Point point) {
    for (final Map.Entry<Integer, ClassifierFigure> entity : reversed(entities)) {
      if (entity.getValue().bounds().contains(point)) {
        return Optional.of(new EntityHit(entity.getKey(), entity.getValue().lineAt(point)));
      }
    }
    return Optional.empty();
  }

  /**
   * Finds the link at a point, the one drawn last first: on one of its labels or near its route.
   *
   * @param point a point of the diagram.
   *
   * @return the link with the label under the point if any, or nothing.
   */
  private Optional<Hit> linkAt(final Point point) {
    for (final Map.Entry<Integer, LinkFigure> link : reversed(links)) {
      final Optional<LinkFigure.Label> label = link.getValue().labelAt(point);
      if (label.isPresent() || link.getValue().contains(point)) {
        return Optional.of(new LinkHit(link.getKey(), label));
      }
    }
    return Optional.empty();
  }

  /**
   * Finds the n-ary association one of whose lines passes at a point, or one of whose labels holds it, the one drawn
   * last first.
   *
   * @param point a point of the diagram.
   *
   * @return the label of the association ({@link MultiLabelHit}), the association, or nothing.
   */
  private Optional<Hit> multiLineAt(final Point point) {
    for (final Map.Entry<Integer, List<LinkFigure>> multi : reversed(multiLines)) {
      final List<LinkFigure> lines = multi.getValue();
      for (int index = 0; index < lines.size(); index++) {
        final Optional<LinkFigure.Label> label = lines.get(index).labelAt(point);
        if (label.isPresent()) {
          return Optional.of(new MultiLabelHit(multi.getKey(), multiEnds.get(multi.getKey()).get(index),
                                               label.get()));
        }
      }
      if (lines.stream().anyMatch(line -> line.contains(point))) {
        return Optional.of(new MultiHit(multi.getKey()));
      }
    }
    return Optional.empty();
  }

  /**
   * Finds the line of a note at a point, the one drawn last first.
   *
   * @param point a point of the diagram.
   *
   * @return the line, by note and position, or nothing.
   */
  private Optional<Hit> noteLineAt(final Point point) {
    for (final Map.Entry<NoteLine, LinkFigure> line : new ArrayList<>(noteLines.entrySet()).reversed()) {
      if (line.getValue().contains(point)) {
        return Optional.of(new NoteLineHit(line.getKey().note(), line.getKey().link()));
      }
    }
    return Optional.empty();
  }

  /**
   * Returns the entries of a map in reverse order.
   *
   * @param map the map, in the order of drawing.
   * @param <V> the type of the values.
   *
   * @return its entries, the last drawn first.
   */
  private static <V> List<Map.Entry<Integer, V>> reversed(final Map<Integer, V> map) {
    return new ArrayList<>(map.entrySet()).reversed();
  }

}
