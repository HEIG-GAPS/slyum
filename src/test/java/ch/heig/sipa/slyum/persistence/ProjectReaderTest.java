package ch.heig.sipa.slyum.persistence;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.DiagramType;
import ch.heig.sipa.slyum.model.project.EdgeLayout;
import ch.heig.sipa.slyum.model.project.MultiLayout;
import ch.heig.sipa.slyum.model.project.NodeLayout;
import ch.heig.sipa.slyum.model.project.Note;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.uml.Abstraction;
import ch.heig.sipa.slyum.model.uml.AggregationKind;
import ch.heig.sipa.slyum.model.uml.AssociationClass;
import ch.heig.sipa.slyum.model.uml.Binary;
import ch.heig.sipa.slyum.model.uml.ClassDisplay;
import ch.heig.sipa.slyum.model.uml.ClassifierDisplay;
import ch.heig.sipa.slyum.model.uml.Constraint;
import ch.heig.sipa.slyum.model.uml.DataType;
import ch.heig.sipa.slyum.model.uml.Dependency;
import ch.heig.sipa.slyum.model.uml.Enumeration;
import ch.heig.sipa.slyum.model.uml.EnumerationLiteral;
import ch.heig.sipa.slyum.model.uml.Generalization;
import ch.heig.sipa.slyum.model.uml.GeneralizationSet;
import ch.heig.sipa.slyum.model.uml.Interface;
import ch.heig.sipa.slyum.model.uml.InterfaceRealization;
import ch.heig.sipa.slyum.model.uml.Multi;
import ch.heig.sipa.slyum.model.uml.Multiplicity;
import ch.heig.sipa.slyum.model.uml.Navigation;
import ch.heig.sipa.slyum.model.uml.Nesting;
import ch.heig.sipa.slyum.model.uml.Operation;
import ch.heig.sipa.slyum.model.uml.Parameter;
import ch.heig.sipa.slyum.model.uml.ParameterDirectionKind;
import ch.heig.sipa.slyum.model.uml.ParameterProperty;
import ch.heig.sipa.slyum.model.uml.ParametersView;
import ch.heig.sipa.slyum.model.uml.Port;
import ch.heig.sipa.slyum.model.uml.PrimitiveType;
import ch.heig.sipa.slyum.model.uml.Property;
import ch.heig.sipa.slyum.model.uml.Realization;
import ch.heig.sipa.slyum.model.uml.Reception;
import ch.heig.sipa.slyum.model.uml.Signal;
import ch.heig.sipa.slyum.model.uml.StandardStereotype;
import ch.heig.sipa.slyum.model.uml.Substitution;
import ch.heig.sipa.slyum.model.uml.TemplateBinding;
import ch.heig.sipa.slyum.model.uml.TemplateParameter;
import ch.heig.sipa.slyum.model.uml.TemplateParameterSubstitution;
import ch.heig.sipa.slyum.model.uml.Type;
import ch.heig.sipa.slyum.model.uml.UmlClass;
import ch.heig.sipa.slyum.model.uml.UmlModel;
import ch.heig.sipa.slyum.model.uml.UmlPackage;
import ch.heig.sipa.slyum.model.uml.Usage;
import ch.heig.sipa.slyum.model.uml.ViewEntity;
import ch.heig.sipa.slyum.model.uml.Visibility;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipInputStream;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link ProjectReader} and {@link ProjectWriter}: the format version 3.
 */
final class ProjectReaderTest {

  /** The start of a document of the format version 3, before its content. */
  private static final String START = "<?xml version=\"1.0\" encoding=\"UTF-8\"?><project xmlns=\""
                                      + ProjectFormat.NAMESPACE + "\" xmlns:uml=\"" + ProjectFormat.UML_NAMESPACE
                                      + "\" formatVersion=\"3\" name=\"P\">";
  /** Two classes, an n-ary association between them and a third one, an association and a class. */
  private static final String MODEL = "<model id=\"1\" notation=\"uml\" name=\"\">"
      + "<uml:class id=\"2\" name=\"A\" visibility=\"public\" abstract=\"false\"/>"
      + "<uml:class id=\"3\" name=\"B\" visibility=\"public\" abstract=\"false\"/>"
      + "<uml:class id=\"4\" name=\"C\" visibility=\"public\" abstract=\"false\"/>"
      + "<uml:class id=\"5\" name=\"D\" visibility=\"public\" abstract=\"false\"/>"
      + "<uml:association id=\"6\" name=\"\"><uml:memberEnd name=\"\" visibility=\"private\" type=\"2\"/>"
      + "<uml:memberEnd name=\"\" visibility=\"private\" type=\"3\"/></uml:association>"
      + "<uml:association id=\"7\" name=\"\"><uml:memberEnd name=\"\" visibility=\"private\" type=\"2\"/>"
      + "<uml:memberEnd name=\"\" visibility=\"private\" type=\"3\"/>"
      + "<uml:memberEnd name=\"\" visibility=\"private\" type=\"4\"/></uml:association>";
  /** The end of a model. */
  private static final String END = "</model>";
  /** The start of a diagram. */
  private static final String DIAGRAM = "<diagram name=\"D\" type=\"uml.class\" model=\"1\" open=\"true\""
                                        + " grid=\"10\">";
  /** A node of a classifier, with its compartments, for an element to give. */
  private static final String NODE = "<node element=\"%d\" x=\"0\" y=\"0\" width=\"10\" height=\"10\""
      + " color=\"#000000\"><uml:compartments useDefault=\"true\" attributes=\"true\" operations=\"true\""
      + " literals=\"DEFAULT\"/></node>";
  /** A bound used by the tests. */
  private static final int FIVE = 5;
  /** The identifier of the binary association of {@link #MODEL}. */
  private static final int BINARY = 6;
  /** The identifier of the n-ary association of {@link #MODEL}. */
  private static final int N_ARY = 7;
  /** The identifier of the generalization of {@link #testValidDocument()}. */
  private static final int GENERALIZATION = 8;
  /** Another bound used by the tests. */
  private static final double SIZE = 40;

  /**
   * Writes a project as an archive.
   *
   * @param project the project.
   *
   * @return the bytes of the archive.
   *
   * @throws IOException if it cannot be written.
   */
  private static byte[] bytes(final Project project) throws IOException {
    final ByteArrayOutputStream out = new ByteArrayOutputStream();
    ProjectFormat.write(project, out);
    return out.toByteArray();
  }

  /**
   * Returns the document of an archive.
   *
   * @param archive the archive.
   *
   * @return the text of {@code project.xml}.
   *
   * @throws IOException if it cannot be read.
   */
  private static String document(final byte[] archive) throws IOException {
    try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(archive))) {
      zip.getNextEntry();
      return new String(zip.readAllBytes(), StandardCharsets.UTF_8);
    }
  }

  /**
   * Returns the error of the reading of a document of the format version 3.
   *
   * @param content the content of the project.
   *
   * @return the error.
   */
  private static FormatError error(final String content) {
    return assertThrows(FileFormatException.class, () -> {
      try (InputStream in = Archives.archive(START + content + "</project>")) {
        ProjectFormat.read(in);
      }
    }).getError();
  }

  /**
   * Builds a project holding every element of the class diagram of UML 2.5.1, with their values other than the
   * defaults, in two models, a package, an n-ary association, an association class and notes.
   *
   * @return the project.
   */
  private static Project complete() {
    final Project project = new Project("Library");
    project.setDescription("All the elements");
    project.setAuthors("Ann");
    project.setTitleBlock(false);
    project.setDisplay(new ClassDisplay(ViewEntity.ONLY_ATTRIBUTES, ParametersView.NAME, false, false));
    final UmlModel model = project.getModel();
    model.setName("Main");
    final UmlPackage lending = model.add(new UmlPackage(model.nextId(), "lending"));
    final UmlClass book = new UmlClass(model.nextId(), "Book");
    book.setNamespace(lending);
    book.setAbstract(true);
    book.setActive(true);
    book.setVisibility(Visibility.PACKAGE);
    book.setTemplateParameters(List.of(new TemplateParameter("T", "Integer", "1"), new TemplateParameter("U")));
    final Property title = new Property("title", new Type("String"));
    title.setMultiplicity(Multiplicity.ZERO_OR_MORE);
    title.setOrdered(true);
    title.setUnique(false);
    title.setDefaultValue("\"x\"");
    title.setStatic(true);
    title.setReadOnly(true);
    title.setDerived(true);
    title.setDerivedUnion(true);
    title.setId(true);
    title.setAggregation(AggregationKind.COMPOSITION);
    title.setRedefined(List.of("name"));
    title.setSubsetted(List.of("all"));
    title.setConstraints(List.of("size > 0"));
    book.addAttribute(title);
    book.addAttribute(new Property("shared", new Type("int")));
    final Operation find = new Operation("find", new Type("Book"), Visibility.PROTECTED);
    find.setStatic(true);
    find.setAbstract(true);
    find.setQuery(true);
    find.setParametersView(ParametersView.TYPE);
    find.setParameters(List.of(new Parameter("key", new Type("int"), ParameterDirectionKind.INOUT,
                                             Multiplicity.ONE_OR_MORE, "0", EnumSet.allOf(ParameterProperty.class)),
                               new Parameter("plain", new Type("int"))));
    find.setResultMultiplicity(Multiplicity.OPTIONAL);
    find.setResultOrdered(true);
    find.setResultUnique(false);
    find.setRaisedExceptions(List.of(new Type("NotFound")));
    find.setRedefined(List.of("search"));
    find.setConstraints(List.of("pre: true"));
    book.addOperation(find);
    book.addOperation(Operation.constructor("Book", Visibility.PUBLIC));
    book.addOperation(new Operation("print", Type.VOID, Visibility.PUBLIC));
    final Reception ring = new Reception("Ring");
    ring.setVisibility(Visibility.PRIVATE);
    ring.setParameters(List.of(new Parameter("level", new Type("int"))));
    book.addReception(ring);
    final Port port = new Port("out", new Type("Sensor"));
    port.setMultiplicity(Multiplicity.ONE_OR_MORE);
    port.setService(false);
    port.setBehavior(true);
    port.setConjugated(true);
    book.addPort(port);
    model.add(book);
    final UmlClass novel = model.add(new UmlClass(model.nextId(), "Novel"));
    final Interface lendable = model.add(new Interface(model.nextId(), "Lendable"));
    final Interface shown = model.add(new Interface(model.nextId(), "Shown"));
    final DataType money = model.add(new DataType(model.nextId(), "Money"));
    final PrimitiveType integer = model.add(new PrimitiveType(model.nextId(), "Integer"));
    final Signal alarm = model.add(new Signal(model.nextId(), "Alarm"));
    alarm.addAttribute(new Property("level", new Type("int")));
    final Enumeration kind = model.add(new Enumeration(model.nextId(), "Kind"));
    kind.addLiteral(new EnumerationLiteral("PAPER"));
    kind.setTemplateParameters(List.of(new TemplateParameter("K")));
    final Binary borrows = model.add(new Binary(model.nextId(), AggregationKind.AGGREGATION, novel, book));
    borrows.setName("borrows");
    borrows.setNavigation(Navigation.FIRST_TO_SECOND);
    borrows.getFirst().setName("reader");
    borrows.getFirst().setVisibility(Visibility.PUBLIC);
    borrows.getSecond().setMultiplicity(Multiplicity.ZERO_OR_MORE);
    borrows.getSecond().setQualifiers(List.of(new Property("number", new Type("int"))));
    final Binary owns = model.add(new Binary(model.nextId(), AggregationKind.COMPOSITION, novel, money));
    final AssociationClass loan = model.add(new AssociationClass(model.nextId(), "Loan", novel, money));
    loan.getAssociation().setKind(AggregationKind.AGGREGATION);
    loan.getAssociation().getFirst().setName("lender");
    loan.getAssociation().getSecond().setMultiplicity(Multiplicity.ZERO_OR_MORE);
    final Multi sale = model.add(new Multi(model.nextId(), List.of(book, novel, money)));
    final Generalization extension = model.add(new Generalization(model.nextId(), novel, book));
    model.add(new Generalization(model.nextId(), integer, money));
    model.add(new InterfaceRealization(model.nextId(), novel, lendable));
    model.add(new Generalization(model.nextId(), shown, lendable));
    model.add(new Usage(model.nextId(), List.of(book), List.of(novel), StandardStereotype.CALL)).setName("calls");
    model.add(Abstraction.create(model.nextId(), List.of(book), List.of(money), StandardStereotype.TRACE));
    model.add(Abstraction.create(model.nextId(), List.of(book), List.of(money), null));
    model.add(new Usage(model.nextId(), book, money));
    model.add(new Realization(model.nextId(), List.of(book), List.of(money)));
    model.add(new Substitution(model.nextId(), List.of(novel), List.of(book)));
    model.add(new Dependency(model.nextId(), List.of(book, novel), List.of(money, integer))).setName("friend");
    model.add(new Nesting(model.nextId(), kind, book));
    final Constraint xor = model.add(new Constraint(model.nextId(), "xor", List.of(borrows, owns)));
    xor.setName("either");
    model.add(new Constraint(model.nextId(), "plain", List.of()));
    final GeneralizationSet set = model.add(new GeneralizationSet(model.nextId(), List.of(extension)));
    set.setName("kinds");
    set.setCovering(true);
    set.setDisjoint(true);
    set.setPowertype(kind);
    model.add(new GeneralizationSet(model.nextId(), List.of(extension)));
    model.add(new TemplateBinding(model.nextId(), novel, book,
                                  List.of(new TemplateParameterSubstitution("T", "Integer"))));
    final UmlModel archive = project.addModel(new UmlModel(2));
    archive.add(new UmlClass(archive.nextId(), "Old"));
    final Diagram overview = project.addDiagram(new Diagram("Overview"));
    overview.setVersion("1.0");
    overview.setOpen(false);
    overview.setGridSize(FIVE);
    final Rectangle box = new Rectangle(1, 2, SIZE, SIZE);
    overview.putNode(book.getId(), new NodeLayout(box, Rgb.WHITE, new ClassifierDisplay(
        false, true, false, ClassifierDisplay.EnumValues.VISIBLE)));
    overview.putNode(loan.getId(), new NodeLayout(box, Rgb.BLACK, ClassifierDisplay.DEFAULT));
    overview.putEdge(borrows.getId(), new EdgeLayout(Rgb.BLACK, List.of(new Point(1, 1), new Point(2, 2)), box,
                                                     List.of(box), List.of(box, box)));
    overview.putEdge(loan.getId(), EdgeLayout.of(Rgb.WHITE));
    overview.putEdge(Diagram.classLineKey(loan.getId()), new EdgeLayout(
        Rgb.BLACK, List.of(new Point(1, 1), new Point(2, 2)), null, List.of(), List.of()));
    overview.putMulti(sale.getId(), new MultiLayout(box, Rgb.BLACK, Map.of(book.getId(), EdgeLayout.of(Rgb.BLACK))));
    overview.addNote(new Note(project.nextId(), "A note", box, Rgb.WHITE,
                              List.of(new Note.Link(book.getId(), EdgeLayout.of(Rgb.BLACK)))));
    project.setSelectedDiagram(project.addDiagram(new Diagram("Archive", DiagramType.UML_CLASS, 2)));
    return project;
  }

  /**
   * A project holding every element of the class diagram of UML 2.5.1 is written in the format version 3 and read
   * back as it was: written again, it gives the same bytes.
   *
   * @throws IOException if the project cannot be written or read.
   */
  @Test
  @DisplayName("Format 3: every element of the class diagram is written and read back without loss")
  void testRoundTrip() throws IOException {
    final Project project = complete();
    final byte[] written = bytes(project);
    final Project read = ProjectFormat.read(new ByteArrayInputStream(written));
    final String text = document(written);
    final UmlModel model = read.getModel();
    final Operation constructor = ((UmlClass) model.getClassifiers().stream()
        .filter(classifier -> "Book".equals(classifier.getName())).findFirst().orElseThrow()).getOperations().get(1);
    assertAll(
        () -> assertArrayEquals(written, bytes(read)),
        () -> assertTrue(text.contains("formatVersion=\"3\"")),
        () -> assertTrue(text.contains("stereotype=\"StandardProfile::Create\"")),
        () -> assertTrue(text.contains("<uml:usage")),
        () -> assertTrue(text.contains("part=\"associationClass\"")),
        () -> assertEquals(2, read.getModels().size()),
        () -> assertEquals("Main", model.getName()),
        () -> assertEquals("lending", model.getClassifiers().getFirst().getNamespace().getName()),
        () -> assertTrue(constructor.isConstructor()),
        () -> assertEquals(project.getModel().getElements().size(), model.getElements().size()),
        () -> assertEquals(ViewEntity.ONLY_ATTRIBUTES, read.getDisplay().entities()),
        () -> assertFalse(read.hasTitleBlock()),
        () -> assertEquals("A note", read.getNotes().getFirst().text()),
        () -> assertEquals("Archive", read.getSelectedDiagram().orElseThrow().getName()),
        () -> assertTrue(text.contains("selectedDiagram=\"1\"")));
  }

  /**
   * A document of the format version 3 whose content breaks the format or the model is not a project: an unknown
   * notation or type of diagram, a reference to a missing element or to an element of another kind, a line or a
   * note of a diagram that does not match its element, a stereotype of no profile known.
   *
   * @param content the content of the project.
   */
  @ParameterizedTest
  @ValueSource(strings = {
      "<model id=\"1\" notation=\"merise\" name=\"\"/>",
      "<model id=\"1\" notation=\"uml\" name=\"\"><uml:generalization id=\"2\" specific=\"3\" general=\"4\"/></model>",
      MODEL + END + "<diagram name=\"D\" type=\"uml.sequence\" model=\"1\" open=\"true\" grid=\"10\"/>",
      MODEL + END + "<diagram name=\"D\" type=\"uml.class\" model=\"9\" open=\"true\" grid=\"10\"/>",
      MODEL + END + DIAGRAM + "<node element=\"6\" x=\"0\" y=\"0\" width=\"1\" height=\"1\" color=\"#000000\"/>"
          + "</diagram>",
      MODEL + END + DIAGRAM + "<node element=\"2\" x=\"0\" y=\"0\" width=\"1\" height=\"1\" color=\"#000000\"/>"
          + "</diagram>",
      MODEL + END + DIAGRAM + "<edge element=\"6\" end=\"2\" color=\"#000000\"/></diagram>",
      MODEL + END + DIAGRAM + "<edge element=\"7\" end=\"5\" color=\"#000000\"/></diagram>",
      MODEL + END + DIAGRAM + "<edge element=\"7\" color=\"#000000\"/></diagram>",
      MODEL + END + DIAGRAM + "<edge element=\"2\" part=\"associationClass\" color=\"#000000\"/></diagram>",
      MODEL + END + DIAGRAM + "<edge element=\"2\" color=\"#000000\"/></diagram>",
      MODEL + END + DIAGRAM + "<edge element=\"6\" part=\"other\" color=\"#000000\"/></diagram>",
      MODEL + END + DIAGRAM + "<note ref=\"9\" x=\"0\" y=\"0\" width=\"1\" height=\"1\" color=\"#000000\"/></diagram>",
      MODEL + END + "<note id=\"9\"><text>N</text></note>" + DIAGRAM
          + "<note ref=\"9\" x=\"0\" y=\"0\" width=\"1\" height=\"1\" color=\"#000000\">"
          + "<link element=\"2\" color=\"#000000\"/></note></diagram>",
      MODEL + END + "<note id=\"2\"><text>N</text></note>",
      MODEL + END + "<note id=\"9\"><text>N</text><link element=\"99\"/></note>",
      MODEL + "<uml:usage id=\"8\" name=\"\" stereotype=\"Other::Call\"><uml:client ref=\"2\"/>"
          + "<uml:supplier ref=\"3\"/></uml:usage>" + END,
      "<model id=\"1\" notation=\"uml\" name=\"\"><uml:class id=\"2\" name=\"A\" visibility=\"public\""
          + " abstract=\"false\"><uml:operation name=\"a\" visibility=\"public\" stereotype=\"StandardProfile::Call\"/>"
          + "</uml:class>" + END,
      MODEL + "<uml:usage id=\"8\" name=\"\" stereotype=\"StandardProfile::Unknown\"><uml:client ref=\"2\"/>"
          + "<uml:supplier ref=\"3\"/></uml:usage>" + END})
  @DisplayName("Format 3: a document that breaks the format or the model is not a project")
  void testRejected(final String content) {
    assertEquals(FormatError.NOT_A_PROJECT, error(content));
  }

  /**
   * A valid document of the format version 3 is read: a node of a classifier and of an n-ary association, the lines
   * of the association, a note placed with the route of one of its links; the elements may come in any order.
   *
   * @throws IOException if the document cannot be read.
   */
  @Test
  @DisplayName("Format 3: the elements are read in any order, a note placed with its links")
  void testValidDocument() throws IOException {
    final String content = "<model id=\"1\" notation=\"uml\" name=\"\">"
        + "<uml:generalization id=\"8\" specific=\"3\" general=\"2\"/>" + MODEL.substring(MODEL.indexOf("<uml:"))
        + END + "<note id=\"9\"><text>N</text><link element=\"2\"/><link element=\"3\"/></note>" + DIAGRAM
        + NODE.formatted(2) + "<node element=\"7\" x=\"0\" y=\"0\" width=\"1\" height=\"1\" color=\"#000000\"/>"
        + "<edge element=\"7\" end=\"2\" color=\"#000000\"/><edge element=\"6\" color=\"#000000\"/>"
        + "<note ref=\"9\" x=\"0\" y=\"0\" width=\"1\" height=\"1\" color=\"#000000\">"
        + "<link element=\"2\" color=\"#ffffff\"/></note></diagram>";
    final Project project;
    try (InputStream in = Archives.archive(START + content + "</project>")) {
      project = ProjectFormat.read(in);
    }
    final Diagram diagram = project.getDiagrams().getFirst();
    final Note note = diagram.getNotes().getFirst();
    assertAll(
        () -> assertInstanceOf(Generalization.class, project.getModel().find(GENERALIZATION).orElseThrow()),
        () -> assertEquals(1, diagram.multi(N_ARY).orElseThrow().lines().size()),
        () -> assertTrue(diagram.edge(BINARY).isPresent()),
        () -> assertEquals(Rgb.WHITE, note.links().getFirst().route().color()),
        () -> assertEquals(Rgb.BLACK, note.links().getLast().route().color()),
        () -> assertEquals(ClassDisplay.DEFAULT, project.getDisplay()));
  }

  /**
   * The format version is read with or without sign and leading zeros; a version too long is newer than any, a
   * version that is not a number or zero is left to the schema.
   */
  @Test
  @DisplayName("Format: the format version is read before the validation of the document")
  void testVersion() {
    final XmlNode other = new XmlNode("other", Map.of("formatVersion", "3"), "", List.of());
    assertAll(
        () -> assertEquals(ProjectFormat.FORMAT_VERSION, ProjectFormat.version(node("+003"))),
        () -> assertEquals(Integer.MAX_VALUE, ProjectFormat.version(node("12345678901"))),
        () -> assertEquals(0, ProjectFormat.version(node("x"))),
        () -> assertEquals(0, ProjectFormat.version(node("000"))),
        () -> assertEquals(0, ProjectFormat.version(other)),
        () -> assertEquals(0, ProjectFormat.version(new XmlNode("project", Map.of(), "", List.of()))));
  }

  /**
   * Returns the root of a project of a format version.
   *
   * @param version the text of the version.
   *
   * @return the root.
   */
  private static XmlNode node(final String version) {
    return new XmlNode("project", Map.of("formatVersion", version), "", List.of());
  }

  /**
   * A document nested more deeply than the reader accepts is too large, even when it is well formed.
   */
  @Test
  @DisplayName("Format: a document nested too deeply is too large")
  void testTooDeep() {
    final String nested = "<a>".repeat(XmlNode.MAX_DEPTH + 1) + "</a>".repeat(XmlNode.MAX_DEPTH + 1);
    assertEquals(FormatError.TOO_LARGE, assertThrows(FileFormatException.class, () -> {
      try (InputStream in = Archives.archive(nested)) {
        ProjectFormat.read(in);
      }
    }).getError());
  }

  /**
   * A note of the project that no diagram shows is written and read back, with its links, in the default size and
   * colour of a note when a diagram shows it again.
   *
   * @throws IOException if the project cannot be written or read.
   */
  @Test
  @DisplayName("Format 3: a note that no diagram shows stays in the project")
  void testHiddenNote() throws IOException {
    final Project project = new Project("Library");
    final UmlClass book = project.getModel().add(new UmlClass(project.getModel().nextId(), "Book"));
    project.addNote(new Note(project.nextId(), "Hidden", new Rectangle(0, 0, 1, 1), Rgb.BLACK,
                             List.of(new Note.Link(book.getId(), EdgeLayout.of(Rgb.BLACK)))));
    final Note read = ProjectFormat.read(new ByteArrayInputStream(bytes(project))).getNotes().getFirst();
    assertAll(
        () -> assertEquals("Hidden", read.text()),
        () -> assertEquals(Note.DEFAULT_SIZE, read.bounds().size()),
        () -> assertEquals(Note.DEFAULT_COLOR, read.color()),
        () -> assertEquals(List.of(book.getId()), read.links().stream().map(Note.Link::elementId).toList()));
  }

  /**
   * The diagram selected is a position among the diagrams of the project: a position beyond them is not a project.
   */
  @Test
  @DisplayName("Format 3: the diagram selected is one of the diagrams of the project")
  void testSelectedOutside() {
    final String document = START.replace("name=\"P\">", "name=\"P\" selectedDiagram=\"1\">") + MODEL + END + DIAGRAM
                            + "</diagram></project>";
    assertEquals(FormatError.NOT_A_PROJECT, assertThrows(FileFormatException.class, () -> {
      try (InputStream in = Archives.archive(document)) {
        ProjectFormat.read(in);
      }
    }).getError());
  }

}
