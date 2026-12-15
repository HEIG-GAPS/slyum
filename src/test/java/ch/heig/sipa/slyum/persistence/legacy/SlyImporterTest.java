package ch.heig.sipa.slyum.persistence.legacy;

import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.DiagramType;
import ch.heig.sipa.slyum.model.project.EdgeLayout;
import ch.heig.sipa.slyum.model.project.MultiLayout;
import ch.heig.sipa.slyum.model.project.NodeLayout;
import ch.heig.sipa.slyum.model.project.Note;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.uml.AggregationKind;
import ch.heig.sipa.slyum.model.uml.AssociationClass;
import ch.heig.sipa.slyum.model.uml.Classifier;
import ch.heig.sipa.slyum.model.uml.Property;
import ch.heig.sipa.slyum.model.uml.Binary;
import ch.heig.sipa.slyum.model.uml.ClassDisplay;
import ch.heig.sipa.slyum.model.uml.UmlClass;
import ch.heig.sipa.slyum.model.uml.UmlModel;
import ch.heig.sipa.slyum.model.uml.Dependency;
import ch.heig.sipa.slyum.model.uml.ClassifierDisplay;
import ch.heig.sipa.slyum.model.uml.Enumeration;
import ch.heig.sipa.slyum.model.uml.EnumerationLiteral;
import ch.heig.sipa.slyum.model.uml.Nesting;
import ch.heig.sipa.slyum.model.uml.InterfaceRealization;
import ch.heig.sipa.slyum.model.uml.Interface;
import ch.heig.sipa.slyum.model.uml.Operation;
import ch.heig.sipa.slyum.model.uml.Multi;
import ch.heig.sipa.slyum.model.uml.Multiplicity;
import ch.heig.sipa.slyum.model.uml.Navigation;
import ch.heig.sipa.slyum.model.uml.ParametersView;
import ch.heig.sipa.slyum.model.uml.ViewEntity;
import ch.heig.sipa.slyum.model.uml.Visibility;
import ch.heig.sipa.slyum.persistence.FileFormatException;
import ch.heig.sipa.slyum.persistence.FormatError;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link SlyImporter}: the content of a file written as Slyum 5.x writes it, the corrections, and the
 * rejection of the files that are not projects of Slyum.
 */
final class SlyImporterTest {

  /** The file written as Slyum 5.1.2 writes a project. */
  private static final String FILE_5X = "2023-04-12_5.1.2-all-elements_handwritten.sly";
  /** The name given to a diagram not named by its file. */
  private static final String DEFAULT_DIAGRAM = "Diagram";
  /** The identifier of the class Customer. */
  private static final int CUSTOMER = 1;
  /** The identifier of the interface Payable. */
  private static final int PAYABLE = 2;
  /** The identifier of the enumeration Status. */
  private static final int STATUS = 3;
  /** The identifier of the abstract class Order. */
  private static final int ORDER = 4;
  /** The identifier of the association class Line. */
  private static final int LINE = 6;
  /** The identifier of the class Item. */
  private static final int ITEM = 7;
  /** The identifier of the association "contains". */
  private static final int CONTAINS = 10;
  /** The identifier of the composition. */
  private static final int COMPOSITION = 11;
  /** The identifier of the n-ary association. */
  private static final int SALE = 12;
  /** The identifier of the generalization. */
  private static final int GENERALIZATION = 13;
  /** The identifier of the inner class. */
  private static final int INNER = 14;
  /** The identifier of the dependency. */
  private static final int DEPENDENCY = 15;
  /** The grid of the first view. */
  private static final int GRID = 20;
  /** The bounds of Customer in the first view. */
  private static final Rectangle CUSTOMER_BOUNDS = new Rectangle(20, 20, 150, 80);
  /** The colour of Status in the first view: light grey. */
  private static final Rgb LIGHT_GREY = Rgb.fromArgb(-3355444);
  /** The colour of the note: yellow. */
  private static final Rgb YELLOW = Rgb.fromArgb(-256);
  /** The number of elements kept by the import of the document with errors: four classifiers, one association. */
  private static final int KEPT_ELEMENTS = 5;
  /** The default value of the constant MAX. */
  private static final String MAX_VALUE = "10";

  /**
   * Imports the file written as Slyum 5.x writes it.
   *
   * @return the result of the import.
   *
   * @throws IOException if the file cannot be read.
   * @throws URISyntaxException if the file has no valid address.
   */
  private static SlyImporter.Result import5x() throws IOException, URISyntaxException {
    return SlyImporter.read(Path.of(Objects.requireNonNull(SlyImporterTest.class.getResource(FILE_5X)).toURI()),
                            DEFAULT_DIAGRAM);
  }

  /**
   * Imports a document given as text.
   *
   * @param xml the document.
   *
   * @return the result of the import.
   *
   * @throws IOException if the document cannot be imported.
   */
  private static SlyImporter.Result importText(final String xml) throws IOException {
    try (InputStream in = new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8))) {
      return SlyImporter.read(in, "Project", DEFAULT_DIAGRAM);
    }
  }

  /**
   * Returns the corrections of an import, without the creation of a diagram for a file without view.
   *
   * @param result the result of the import.
   *
   * @return the other notices, in order.
   */
  private static List<Notice> corrections(final SlyImporter.Result result) {
    return result.notices().stream().filter(notice -> notice.kind() != Notice.Kind.LAYOUT_CREATED).toList();
  }

  /**
   * The project, its description and its display are read from {@code diagramElements}.
   *
   * @throws Exception if the file cannot be read.
   */
  @Test
  @DisplayName("Format 5.x: the name, the description and the display of the project are imported")
  void testProject() throws Exception {
    final Project project = import5x().project();
    assertAll(
        () -> assertEquals("Shop", project.getName()),
        () -> assertEquals("A fictitious shop", project.getDescription()),
        () -> assertEquals(new ClassDisplay(ViewEntity.ONLY_ATTRIBUTES, ParametersView.NAME, false, false),
                           project.getDisplay()));
  }

  /**
   * The classifiers and their members are imported, constructors and constants included.
   *
   * @throws Exception if the file cannot be read.
   */
  @Test
  @DisplayName("Format 5.x: the classifiers and their members are imported")
  void testClassifiers() throws Exception {
    final UmlModel model = import5x().project().getModel();
    final UmlClass customer = (UmlClass) model.find(CUSTOMER).orElseThrow();
    final Property max = customer.getAttributes().get(1);
    final Operation constructor = customer.getOperations().getFirst();
    final Operation total = ((UmlClass) model.find(ORDER).orElseThrow()).getOperations().getFirst();
    assertAll(
        () -> assertEquals("Customer", customer.getName()),
        () -> assertEquals(Visibility.PRIVATE, customer.getAttributes().getFirst().getVisibility()),
        () -> assertTrue(max.isStatic() && max.isReadOnly()),
        () -> assertEquals(MAX_VALUE, max.getDefaultValue()),
        () -> assertTrue(constructor.isConstructor()),
        () -> assertEquals("«Create» + Customer (name : String) : Customer",
                           constructor.toText(ParametersView.DEFAULT)),
        () -> assertEquals(ParametersView.TYPE_AND_NAME, customer.getOperations().get(1).getParametersView()),
        () -> assertInstanceOf(Interface.class, model.find(PAYABLE).orElseThrow()),
        () -> assertEquals(List.of("NEW", "PAID"), ((Enumeration) model.find(STATUS).orElseThrow()).getLiterals()
            .stream().map(EnumerationLiteral::getName).toList()),
        () -> assertTrue(total.isAbstract()),
        () -> assertEquals(Visibility.PACKAGE, ((UmlClass) model.find(ITEM).orElseThrow()).getVisibility()));
  }

  /**
   * The relations are imported with their ends, kinds and navigabilities.
   *
   * @throws Exception if the file cannot be read.
   */
  @Test
  @DisplayName("Format 5.x: the associations, generalizations, inner classes and dependencies are imported")
  void testRelations() throws Exception {
    final UmlModel model = import5x().project().getModel();
    final AssociationClass line = (AssociationClass) model.find(LINE).orElseThrow();
    final Binary contains = line.getAssociation();
    assertAll(
        () -> assertTrue(model.find(CONTAINS).isEmpty(), "the association is merged into its association class"),
        () -> assertEquals("", contains.getName(), "the association class has one name"),
        () -> assertEquals(Navigation.FIRST_TO_SECOND, contains.getNavigation()),
        () -> assertEquals("-order", contains.getFirst().toEndText()),
        () -> assertEquals(Multiplicity.ONE_OR_MORE, contains.getSecond().getMultiplicity()),
        () -> assertEquals(AggregationKind.COMPOSITION, ((Binary) model.find(COMPOSITION).orElseThrow()).getKind()),
        () -> assertEquals(Multi.MIN_ENDS, ((Multi) model.find(SALE).orElseThrow()).getMemberEnds().size()),
        () -> assertInstanceOf(InterfaceRealization.class, model.find(GENERALIZATION).orElseThrow()),
        () -> assertInstanceOf(Nesting.class, model.find(INNER).orElseThrow()),
        () -> assertEquals("uses", ((Dependency) model.find(DEPENDENCY).orElseThrow()).getLabel()));
  }

  /**
   * The views become diagrams with the places, colours and routes of their elements; the elements missing from the
   * model are left out.
   *
   * @throws Exception if the file cannot be read.
   */
  @Test
  @DisplayName("Format 5.x: the views become UML class diagrams with their nodes, links, n-ary associations, notes")
  void testViews() throws Exception {
    final List<Diagram> diagrams = import5x().project().getDiagrams();
    final Diagram overview = diagrams.getFirst();
    final NodeLayout customer = overview.node(CUSTOMER).orElseThrow();
    final EdgeLayout contains = overview.edge(LINE).orElseThrow();
    final MultiLayout sale = overview.multi(SALE).orElseThrow();
    final Note note = overview.getNotes().getFirst();
    assertAll(
        () -> assertEquals("Overview", overview.getName()),
        () -> assertEquals(DiagramType.UML_CLASS, overview.getType()),
        () -> assertEquals(GRID, overview.getGridSize()),
        () -> assertEquals(CUSTOMER_BOUNDS, customer.bounds()),
        () -> assertEquals(new ClassifierDisplay(false, true, false, ClassifierDisplay.EnumValues.DEFAULT),
                           customer.display()),
        () -> assertEquals(LIGHT_GREY, overview.node(STATUS).orElseThrow().color()),
        () -> assertEquals(ClassifierDisplay.EnumValues.VISIBLE, overview.node(STATUS).orElseThrow().display()
            .enumValues()),
        () -> assertFalse(overview.shows(PAYABLE)),
        () -> assertEquals(2, contains.points().size()),
        () -> assertEquals(2, contains.roles().size()),
        () -> assertEquals(2, contains.multiplicities().size()),
        () -> assertTrue(overview.edge(Diagram.classLineKey(LINE)).orElseThrow().roles().isEmpty()),
        () -> assertNull(overview.edge(Diagram.classLineKey(LINE)).orElseThrow().label()),
        () -> assertTrue(overview.edge(CONTAINS).isEmpty()),
        () -> assertFalse(overview.getEdges().containsKey(SALE)),
        () -> assertEquals(List.of(CUSTOMER), List.copyOf(sale.lines().keySet())),
        () -> assertEquals("Prices include\nthe VAT", note.text()),
        () -> assertEquals(YELLOW, note.color()),
        () -> assertEquals(1, note.links().size()),
        () -> assertEquals(DEFAULT_DIAGRAM, diagrams.get(1).getName()),
        () -> assertFalse(diagrams.get(1).isOpen()),
        () -> assertEquals(Diagram.DEFAULT_GRID, diagrams.get(1).getGridSize()),
        () -> assertEquals(0, diagrams.get(1).node(PAYABLE).orElseThrow().bounds().width()),
        () -> assertTrue(diagrams.get(1).getMultis().isEmpty()));
  }

  /**
   * The file of 5.x is imported with one change of UML 2.5.1 only: the name of the association of its association
   * class is dropped, an association class having one name.
   *
   * @throws Exception if the file cannot be read.
   */
  @Test
  @DisplayName("Format 5.x: a valid file is imported with the changes of UML 2.5.1 only")
  void testNoNotice() throws Exception {
    assertEquals(List.of(new Notice(Notice.Kind.ASSOCIATION_NAME_DROPPED, "Line", List.of("contains"))),
                 import5x().notices());
  }

  /**
   * The names holding spaces are corrected, the types that are not valid replaced, and the elements referring to
   * missing elements or breaking a rule of UML left out; each correction is reported.
   *
   * @throws IOException if the document cannot be imported.
   */
  @Test
  @DisplayName("Import: the invalid names and types are corrected and the broken elements left out, with a notice")
  void testCorrections() throws IOException {
    final SlyImporter.Result result = importText("""
        <classDiagram>
          <diagramElements name=" " defaultViewMethods="DEFAULT" defaultViewEntities="UNKNOWN">
            <entity id="1" name="My class" entityType="CLASS">
              <attribute name="an attribute" type="int []" visibility="WRONG"/>
              <attribute name="other" type="[]"/>
              <method name="run" returnType="void" visibility="PUBLIC" isAbstract="true">
                <variable name="p" type="int"/>
              </method>
            </entity>
            <entity id="2" name="" entityType="INTERFACE"/>
            <entity id="3" name="Values" entityType="ENUM"><EnumValue>A B</EnumValue></entity>
            <entity id="4" name="Orphan" entityType="ASSOCIATION_CLASS"><associationClassID>99</associationClassID>
            </entity>
            <association id="5" direction="true" aggregation="AGGREGATE">
              <role componentId="1" name="a role"><multiplicity><min>3</min><max>1</max></multiplicity></role>
              <role componentId="2"/>
            </association>
            <association id="6" aggregation="NONE"><role componentId="1"/><role componentId="77"/></association>
            <association id="7" aggregation="NONE"><role componentId="1"/></association>
            <inheritance id="8"><child>2</child><parent>1</parent></inheritance>
            <inheritance id="9"><child>3</child><parent>1</parent></inheritance>
            <inheritance id="10"><child>1</child><parent>88</parent></inheritance>
            <dependency id="11"><source>1</source><target>66</target></dependency>
          </diagramElements>
        </classDiagram>
        """);
    final UmlModel model = result.project().getModel();
    final UmlClass entity = (UmlClass) model.find(1).orElseThrow();
    final List<Notice.Kind> kinds = result.notices().stream().map(Notice::kind).toList();
    final Binary binary = model.elementsOf(Binary.class).getFirst();
    assertAll(
        () -> assertEquals("Project", result.project().getName()),
        () -> assertEquals(ClassDisplay.DEFAULT, result.project().getDisplay()),
        () -> assertEquals("My_class", entity.getName()),
        () -> assertEquals("an_attribute", entity.getAttributes().getFirst().getName()),
        () -> assertEquals("int[]", entity.getAttributes().getFirst().getType().text()),
        () -> assertEquals(Visibility.PRIVATE, entity.getAttributes().getFirst().getVisibility()),
        () -> assertEquals("void", entity.getAttributes().get(1).getType().text()),
        () -> assertFalse(entity.getOperations().getFirst().isAbstract()),
        () -> assertTrue(model.getClassifiers().stream().anyMatch(item -> "Unnamed".equals(item.getName()))),
        () -> assertEquals("A_B", model.elementsOf(Enumeration.class).getFirst().getLiterals().getFirst().getName()),
        () -> assertTrue(model.getClassifiers().stream().anyMatch(item -> "Orphan".equals(item.getName()))),
        () -> assertTrue(model.elementsOf(AssociationClass.class).isEmpty()),
        () -> assertEquals(Navigation.FIRST_TO_SECOND, binary.getNavigation()),
        () -> assertEquals(AggregationKind.AGGREGATION, binary.getKind()),
        () -> assertEquals(Multiplicity.ONE, binary.getFirst().getMultiplicity()),
        () -> assertEquals(KEPT_ELEMENTS, model.getElements().size()),
        () -> assertTrue(kinds.contains(Notice.Kind.NAME_CORRECTED)),
        () -> assertTrue(kinds.contains(Notice.Kind.TYPE_CORRECTED)),
        () -> assertTrue(kinds.contains(Notice.Kind.ELEMENT_SKIPPED)),
        () -> assertTrue(kinds.contains(Notice.Kind.LAYOUT_CREATED)));
  }

  /**
   * A file without view gets a diagram showing every classifier and relation.
   *
   * @throws IOException if the document cannot be imported.
   */
  @Test
  @DisplayName("Import: a file without view gets a UML class diagram showing every element")
  void testLayout() throws IOException {
    final Project project = importText("""
        <classDiagram name="Old">
          <entity id="1" name="A" entityType="CLASS"/>
          <entity id="2" name="B" entityType="CLASS"/>
          <entity id="3" name="C" entityType="CLASS"/>
          <entity id="5" name="D" entityType="ASSOCIATION_CLASS"><associationClassID>4</associationClassID></entity>
          <association id="4" aggregation="NONE"><role componentId="1"/><role componentId="2"/></association>
          <association id="6" aggregation="MULTI"><role componentId="1"/><role componentId="2"/>
            <role componentId="3"/></association>
        </classDiagram>
        """).project();
    final Diagram diagram = project.getDiagrams().getFirst();
    assertAll(
        () -> assertEquals("Old", project.getName()),
        () -> assertEquals(DEFAULT_DIAGRAM, diagram.getName()),
        () -> assertEquals(DiagramType.UML_CLASS, diagram.getType()),
        () -> assertEquals(project.getModel().getClassifiers().size(), diagram.getNodes().size()),
        () -> assertFalse(diagram.shows(2 + 2)),
        () -> assertTrue(diagram.edge(2 + 2 + 1).isPresent()),
        () -> assertTrue(diagram.edge(Diagram.classLineKey(2 + 2 + 1)).isPresent()),
        () -> assertTrue(diagram.multi(2 + 2 + 2).isPresent()));
  }

  /**
   * The files that are not projects of Slyum are rejected with a code.
   */
  @Test
  @DisplayName("Import: a file that is not a project of Slyum is rejected")
  void testReject() {
    assertAll(
        () -> assertEquals(FormatError.NOT_A_PROJECT,
                           assertThrows(FileFormatException.class, () -> importText("<other/>")).getError()),
        () -> assertEquals(FormatError.NOT_WELL_FORMED,
                           assertThrows(FileFormatException.class, () -> importText("<classDiagram>")).getError()),
        () -> assertEquals(FormatError.NOT_WELL_FORMED,
                           assertThrows(FileFormatException.class, () -> importText("")).getError()),
        () -> assertEquals(FormatError.NOT_A_PROJECT, assertThrows(FileFormatException.class,
            () -> importText("<classDiagram><entity id=\"x\" name=\"A\"/></classDiagram>")).getError()));
  }

  /**
   * The external entities and the DTDs are never read (XXE).
   */
  @Test
  @DisplayName("Security: the DTDs and external entities of a file are never read (XXE)")
  void testXxe() {
    final String xml = """
        <?xml version="1.0"?>
        <!DOCTYPE classDiagram [<!ENTITY secret SYSTEM "file:///etc/passwd">]>
        <classDiagram name="&secret;"/>
        """;
    assertThrows(FileFormatException.class, () -> importText(xml));
  }

  /**
   * A file larger than the limit is rejected before being read.
   *
   * @param folder a temporary folder.
   *
   * @throws IOException if the file cannot be written.
   */
  @Test
  @DisplayName("Security: a file larger than the limit is rejected")
  void testTooLarge(@TempDir final Path folder) throws IOException {
    final Path file = folder.resolve("large.sly");
    try (RandomAccessFile large = new RandomAccessFile(file.toFile(), "rw")) {
      large.setLength(SlyImporter.MAX_SIZE + 1);
    }
    assertEquals(FormatError.TOO_LARGE,
                 assertThrows(FileFormatException.class, () -> SlyImporter.read(file, DEFAULT_DIAGRAM)).getError());
  }

  /**
   * A project is named after its file when the file does not name it.
   *
   * @param folder a temporary folder.
   *
   * @throws IOException if the file cannot be written.
   */
  @Test
  @DisplayName("Import: a project not named by its file is named after the file")
  void testFileName(@TempDir final Path folder) throws IOException {
    final Path file = Files.writeString(folder.resolve("Library.sly"),
                                        "<classDiagram><entity id=\"1\" name=\"A\"/></classDiagram>");
    final Path noExtension = Files.writeString(folder.resolve("Archive"),
                                               "<classDiagram><entity id=\"1\" name=\"A\"/></classDiagram>");
    assertAll(
        () -> assertEquals("Library", SlyImporter.read(file, DEFAULT_DIAGRAM).project().getName()),
        () -> assertEquals("Archive", SlyImporter.read(noExtension, DEFAULT_DIAGRAM).project().getName()));
  }

  /**
   * Blank names in the file leave the project named by the caller.
   *
   * @throws IOException if the document cannot be imported.
   */
  @Test
  @DisplayName("Import: blank names in the file leave the name given by the caller")
  void testBlankName() throws IOException {
    assertEquals("Project", importText("<classDiagram name=\" \"><diagramElements name=\"\"/></classDiagram>")
        .project().getName());
  }

  /**
   * An association whose end is not a classifier is skipped; one of three ends not marked as n-ary becomes n-ary.
   *
   * @throws IOException if the document cannot be imported.
   */
  @Test
  @DisplayName("Import: an end that is not a classifier is skipped, three ends make an n-ary association")
  void testAssociationEnds() throws IOException {
    final SlyImporter.Result result = importText("""
        <classDiagram>
          <entity id="1" name="A"/><entity id="2" name="B"/><entity id="3" name="C"/>
          <association id="4"><role componentId="1"/><role componentId="5"/></association>
          <association id="5" aggregation="NONE"><role componentId="1"/><role componentId="2"/></association>
          <association id="6" aggregation="AGGREGATE"><role componentId="1"/><role componentId="2"/>
            <role componentId="3"/></association>
        </classDiagram>
        """);
    final UmlModel model = result.project().getModel();
    assertAll(
        () -> assertTrue(model.find(2 + 2).isEmpty()),
        () -> assertInstanceOf(Binary.class, model.find(2 + 2 + 1).orElseThrow()),
        () -> assertInstanceOf(Multi.class, model.find(2 + 2 + 2).orElseThrow()),
        () -> assertTrue(result.notices().contains(new Notice(Notice.Kind.ELEMENT_SKIPPED, "4"))));
  }

  /**
   * A generalization or a dependency with a missing end, or a generalization of an enumeration, is skipped.
   *
   * @throws IOException if the document cannot be imported.
   */
  @Test
  @DisplayName("Import: a relation with a missing end, or a generalization of an enumeration, is skipped")
  void testMissingEnd() throws IOException {
    final SlyImporter.Result result = importText("""
        <classDiagram>
          <entity id="1" name="A"/><entity id="2" name="E" entityType="ENUM"/>
          <inheritance id="3"><child>1</child><parent>9</parent></inheritance>
          <inheritance id="4"><child>2</child><parent>1</parent></inheritance>
          <inheritance id="5"><child>1</child><parent>2</parent></inheritance>
          <inheritance id="8"><child>9</child><parent>1</parent></inheritance>
          <dependency id="6"><source>1</source><target>9</target></dependency>
          <dependency id="7"><source>9</source><target>1</target></dependency>
        </classDiagram>
        """);
    assertAll(
        () -> assertEquals(2, result.project().getModel().getElements().size()),
        () -> assertEquals(List.of("3", "4", "5", "8", "6", "7"),
                           result.notices().stream().filter(notice -> notice.kind() == Notice.Kind.ELEMENT_SKIPPED)
                                 .map(Notice::subject).toList()));
  }

  /**
   * A composition whose whole has an upper bound above one becomes a shared aggregation, with a notice (UML 2.5.1,
   * {@code multiplicity_of_composite}, decided by the maintainer on 2026-12-11); a composition whose whole has an upper
   * bound of one, or without multiplicity, stays a composition.
   *
   * @throws IOException if the document cannot be imported.
   */
  @Test
  @DisplayName("Conversion: a composition whose whole has an upper bound above one becomes an aggregation")
  void testCompositionCorrected() throws IOException {
    final SlyImporter.Result result = importText("""
        <classDiagram>
          <entity id="1" name="Order"/><entity id="2" name="Line"/>
          <association id="3" aggregation="COMPOSE">
            <role componentId="1"><multiplicity><min>0</min><max>2147483647</max></multiplicity></role>
            <role componentId="2"><multiplicity><min>1</min><max>2147483647</max></multiplicity></role>
          </association>
          <association id="4" aggregation="COMPOSE">
            <role componentId="1"><multiplicity><min>1</min><max>1</max></multiplicity></role>
            <role componentId="2"/>
          </association>
          <association id="5" aggregation="COMPOSE"><role componentId="1"/><role componentId="2"/></association>
        </classDiagram>
        """);
    final UmlModel model = result.project().getModel();
    final Binary corrected = (Binary) model.find(2 + 1).orElseThrow();
    assertAll(
        () -> assertEquals(AggregationKind.AGGREGATION, corrected.getKind()),
        () -> assertEquals(Multiplicity.ZERO_OR_MORE, corrected.getFirst().getMultiplicity()),
        () -> assertEquals(Multiplicity.ONE_OR_MORE, corrected.getSecond().getMultiplicity()),
        () -> assertEquals(AggregationKind.COMPOSITION, ((Binary) model.find(2 + 2).orElseThrow()).getKind()),
        () -> assertEquals(AggregationKind.COMPOSITION, ((Binary) model.find(2 + 2 + 1).orElseThrow()).getKind()),
        () -> assertEquals(List.of(new Notice(Notice.Kind.COMPOSITION_CORRECTED, "Order – Line")),
                           corrections(result)));
  }

  /**
   * A generalization that makes an end of the association of an association class specialize it is left out, with a
   * notice (UML 2.5.1, {@code cannot_be_defined}, decided by the maintainer on 2026-12-11); the association class is
   * kept.
   *
   * @throws IOException if the document cannot be imported.
   */
  @Test
  @DisplayName("Conversion: a generalization of an end towards its association class is left out")
  void testSpecializedEndSkipped() throws IOException {
    final SlyImporter.Result result = importText("""
        <classDiagram>
          <entity id="1" name="Person"/><entity id="2" name="Company"/>
          <entity id="4" name="Job" entityType="ASSOCIATION_CLASS"><associationClassID>3</associationClassID></entity>
          <association id="3" aggregation="NONE"><role componentId="1"/><role componentId="2"/></association>
          <inheritance id="5"><child>1</child><parent>4</parent></inheritance>
        </classDiagram>
        """);
    final UmlModel model = result.project().getModel();
    assertAll(
        () -> assertInstanceOf(AssociationClass.class, model.find(2 + 2).orElseThrow()),
        () -> assertTrue(model.find(2 + 2 + 1).isEmpty()),
        () -> assertEquals(List.of(new Notice(Notice.Kind.GENERALIZATION_SKIPPED, "Person → Job")),
                           corrections(result)));
  }

  /**
   * A classifier nested in two classes keeps the first nesting, the second one left out with a notice (a classifier
   * has one owner, decided by the maintainer on 2026-12-11).
   *
   * @throws IOException if the document cannot be imported.
   */
  @Test
  @DisplayName("Conversion: a classifier nested in two classes keeps the first nesting")
  void testSecondNestingSkipped() throws IOException {
    final SlyImporter.Result result = importText("""
        <classDiagram>
          <entity id="1" name="Entry"/><entity id="2" name="Map"/><entity id="3" name="Table"/>
          <inheritance id="4" innerClass="true"><child>1</child><parent>2</parent></inheritance>
          <inheritance id="5" innerClass="true"><child>1</child><parent>3</parent></inheritance>
        </classDiagram>
        """);
    final UmlModel model = result.project().getModel();
    assertAll(
        () -> assertEquals(Optional.of(model.find(2).orElseThrow()), model.nestingOf(model.find(1).orElseThrow()
            instanceof Classifier entry ? entry : null)),
        () -> assertTrue(model.find(2 + 2 + 1).isEmpty()),
        () -> assertEquals(List.of(new Notice(Notice.Kind.NESTING_SKIPPED, "Entry → Table")), corrections(result)));
  }

  /**
   * A route of a single point lets the diagram route the link; a view of an unknown relation is ignored.
   *
   * @throws IOException if the document cannot be imported.
   */
  @Test
  @DisplayName("Import: a route of a single point is routed by the diagram, an unknown relation is ignored")
  void testSinglePoint() throws IOException {
    final Diagram diagram = importText("""
        <classDiagram>
          <diagramElements>
            <entity id="1" name="A"/><entity id="2" name="B"/>
            <dependency id="3"><source>1</source><target>2</target></dependency>
          </diagramElements>
          <umlView>
            <relationView relationId="3"><line><point><x>5</x><y>5</y></point></line></relationView>
            <relationView relationId="9"><line/></relationView>
          </umlView>
        </classDiagram>
        """).project().getDiagrams().getFirst();
    assertAll(
        () -> assertTrue(diagram.edge(2 + 1).orElseThrow().points().isEmpty()),
        () -> assertEquals(1, diagram.getEdges().size()));
  }

}
