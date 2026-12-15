package ch.heig.sipa.slyum.persistence;

import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.DiagramType;
import ch.heig.sipa.slyum.model.project.Note;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.uml.AggregationKind;
import ch.heig.sipa.slyum.model.uml.AssociationClass;
import ch.heig.sipa.slyum.model.uml.Binary;
import ch.heig.sipa.slyum.model.uml.UmlClass;
import ch.heig.sipa.slyum.persistence.legacy.Notice;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link LegacyProjectReader}: the documents valid against the schema whose content breaks the rules of the
 * model.
 */
final class LegacyProjectReaderTest {

  /** Two classes, 1 and 2. */
  private static final String CLASSES = "<class id=\"1\" name=\"A\" visibility=\"PUBLIC\" abstract=\"1\"/>"
                                        + "<class id=\"2\" name=\"B\" visibility=\"PUBLIC\" abstract=\"0\"/>";
  /** A role of an association. */
  private static final String ROLE = "<role entity=\"%d\" name=\"\" visibility=\"PRIVATE\" lower=\"1\" upper=\"*\"/>";

  /**
   * Reads a document.
   *
   * @param document the document.
   *
   * @return the project.
   *
   * @throws IOException if the document is rejected.
   */
  private static Project read(final String document) throws IOException {
    try (InputStream in = Archives.archive(document)) {
      return ProjectFormat.read(in);
    }
  }

  /**
   * Returns the error of a document rejected.
   *
   * @param model the elements of the model.
   * @param diagrams the diagrams.
   *
   * @return the code of the error.
   */
  private static FormatError error(final String model, final String diagrams) {
    return assertThrows(FileFormatException.class, () -> read(Archives.project(model, diagrams))).getError();
  }

  /**
   * Returns the roles of an association.
   *
   * @param ids the identifiers of the classifiers at the ends.
   *
   * @return the elements of the roles.
   */
  private static String roles(final int... ids) {
    final StringBuilder roles = new StringBuilder();
    for (final int id : ids) {
      roles.append(ROLE.formatted(id));
    }
    return roles.toString();
  }

  /**
   * The booleans of the schema may be written 1 and 0.
   *
   * @throws IOException if the document cannot be read.
   */
  @Test
  @DisplayName("Reader: the booleans may be written 1 and 0, as the schema allows")
  void testBoolean() throws IOException {
    final Project project = read(Archives.project(CLASSES, ""));
    final List<UmlClass> classes = project.getModel().elementsOf(UmlClass.class);
    assertAll(
        () -> assertTrue(classes.getFirst().isAbstract()),
        () -> assertFalse(classes.getLast().isAbstract()));
  }

  /**
   * The authors, the title block and the version of a diagram are read, written and read again; without them, a
   * project has no authors and a title block, a diagram no version.
   *
   * @throws IOException if a document cannot be read or written.
   */
  @Test
  @DisplayName("Format: the authors, the title block and the version of a diagram are kept, with their defaults")
  void testTitleBlock() throws IOException {
    final String diagram = "<diagram name=\"A\" version=\"1.2\" open=\"true\" grid=\"10\"/>";
    final Project bare = read(Archives.project(CLASSES, "<diagram name=\"A\" open=\"true\" grid=\"10\"/>"));
    final Project read = read(Archives.project(CLASSES, diagram)
                                      .replace("name=\"Library\">",
                                               "name=\"Library\" authors=\"A. Fictitious\" titleBlock=\" 0 \">"));
    final java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
    ProjectFormat.write(read, out);
    final Project again = ProjectFormat.read(new java.io.ByteArrayInputStream(out.toByteArray()));
    final java.io.ByteArrayOutputStream bareOut = new java.io.ByteArrayOutputStream();
    ProjectFormat.write(bare, bareOut);
    final Project bareAgain = ProjectFormat.read(new java.io.ByteArrayInputStream(bareOut.toByteArray()));
    assertAll(
        () -> assertEquals("", bare.getAuthors()),
        () -> assertTrue(bare.hasTitleBlock()),
        () -> assertEquals("", bare.getDiagrams().getFirst().getVersion()),
        () -> assertEquals("A. Fictitious", read.getAuthors()),
        () -> assertFalse(read.hasTitleBlock()),
        () -> assertEquals("1.2", read.getDiagrams().getFirst().getVersion()),
        () -> assertEquals("A. Fictitious", again.getAuthors()),
        () -> assertFalse(again.hasTitleBlock()),
        () -> assertEquals("1.2", again.getDiagrams().getFirst().getVersion()),
        () -> assertTrue(bareAgain.hasTitleBlock()),
        () -> assertEquals("", bareAgain.getAuthors()));
  }

  /**
   * The type of a diagram is read; a diagram without type is a UML class diagram, and the identifier written by Slyum
   * 6.0.0-alpha.1, {@code uml14.class}, is still read as a UML class diagram.
   *
   * @throws IOException if the document cannot be read.
   */
  @Test
  @DisplayName("Reader: a type is read, uml14.class of the alpha and a missing type are UML class diagrams")
  void testDiagramType() throws IOException {
    final Project project = read(Archives.project(CLASSES, "<diagram name=\"A\" type=\" uml.class \" open=\"true\""
                                                           + " grid=\"10\"/><diagram name=\"B\" open=\"true\""
                                                           + " grid=\"10\"/><diagram name=\"C\" type=\"uml14.class\""
                                                           + " open=\"true\" grid=\"10\"/>"));
    assertEquals(List.of(DiagramType.UML_CLASS, DiagramType.UML_CLASS, DiagramType.UML_CLASS),
                 project.getDiagrams().stream().map(Diagram::getType).toList());
  }

  /**
   * A type of diagram unknown to this version, or not of the form of an identifier, is not a project.
   */
  @Test
  @DisplayName("Reader: a diagram of an unknown or malformed type is not a project")
  void testUnknownDiagramType() {
    final String diagram = "<diagram name=\"D\" type=\"%s\" open=\"true\" grid=\"10\"/>";
    assertAll(
        () -> assertEquals(FormatError.NOT_A_PROJECT, error(CLASSES, diagram.formatted("uml.sequence"))),
        () -> assertEquals(FormatError.NOT_A_PROJECT, error(CLASSES, diagram.formatted("merise.mcd"))),
        () -> assertEquals(FormatError.NOT_A_PROJECT, error(CLASSES, diagram.formatted("UML 1.4"))),
        () -> assertEquals(FormatError.NOT_A_PROJECT, error(CLASSES, diagram.formatted(""))));
  }

  /**
   * A reference to a missing element is not a project.
   */
  @Test
  @DisplayName("Reader: a dangling reference is not a project")
  void testDanglingReference() {
    final String diagram = "<diagram name=\"D\" open=\"true\" grid=\"10\"><edge element=\"9\" color=\"#000000\"/>"
                           + "</diagram>";
    assertAll(
        () -> assertEquals(FormatError.NOT_A_PROJECT,
                           error(CLASSES + "<inheritance id=\"3\" child=\"1\" parent=\"9\"/>", "")),
        () -> assertEquals(FormatError.NOT_A_PROJECT, error(CLASSES, diagram)));
  }

  /**
   * A reference to an element of the wrong kind is not a project.
   */
  @Test
  @DisplayName("Reader: a reference to an element of the wrong kind is not a project")
  void testWrongKind() {
    final String binary = "<binary id=\"3\" name=\"\" kind=\"NONE\" navigation=\"BIDIRECTIONAL\">" + roles(1, 2)
                          + "</binary>";
    assertEquals(FormatError.NOT_A_PROJECT,
                 error(CLASSES + binary + "<inheritance id=\"4\" child=\"3\" parent=\"1\"/>", ""));
  }

  /**
   * A binary association with three ends is not a project.
   */
  @Test
  @DisplayName("Reader: a binary association with three ends is not a project")
  void testBinaryEnds() {
    final String third = "<class id=\"3\" name=\"C\" visibility=\"PUBLIC\" abstract=\"false\"/>";
    assertEquals(FormatError.NOT_A_PROJECT,
                 error(CLASSES + third + "<binary id=\"4\" name=\"\" kind=\"NONE\" navigation=\"BIDIRECTIONAL\">"
                       + roles(1, 2, 2 + 1) + "</binary>", ""));
  }

  /**
   * A line of an n-ary association to a classifier it does not involve is not a project.
   */
  @Test
  @DisplayName("Reader: a line of an n-ary association to a classifier it does not involve is not a project")
  void testMultiLine() {
    final String more = "<class id=\"3\" name=\"C\" visibility=\"PUBLIC\" abstract=\"false\"/>"
                        + "<class id=\"4\" name=\"D\" visibility=\"PUBLIC\" abstract=\"false\"/>";
    final String multi = "<multi id=\"5\" name=\"\">" + roles(1, 2, 2 + 1) + "</multi>";
    final String diagram = "<diagram name=\"D\" open=\"true\" grid=\"10\"><multi element=\"5\" x=\"0\" y=\"0\""
                           + " width=\"0\" height=\"0\" color=\"#000000\"><line entity=\"4\" color=\"#000000\"/>"
                           + "</multi></diagram>";
    assertEquals(FormatError.NOT_A_PROJECT, error(CLASSES + more + multi, diagram));
  }

  /**
   * An attribute required by the schema but missing (the document is not checked against the schema here) is not a
   * project.
   */
  @Test
  @DisplayName("Reader: a missing required attribute is not a project")
  void testMissingAttribute() {
    final XmlNode display = new XmlNode("display", Map.of(), "", List.of());
    final XmlNode root = new XmlNode("project", Map.of("formatVersion", "1", "name", "P"), "", List.of(display));
    assertEquals(FormatError.NOT_A_PROJECT,
                 assertThrows(FileFormatException.class, () -> LegacyProjectReader.read(root)).getError());
  }

  /**
   * A document of an alpha breaking a rule of UML 2.5.1 that the alphas did not check is corrected, never rejected
   * (decided by the maintainer on 2026-12-11): a composition whose whole has an upper bound above one becomes a shared
   * aggregation, the other ones stay compositions; a generalization that makes an end of the association of an
   * association class specialize it is left out, with its links in the diagrams.
   *
   * @throws IOException if the document cannot be read.
   */
  @Test
  @DisplayName("Conversion: an alpha breaking a rule of UML 2.5.1 is corrected when it is read")
  void testUml251Corrections() throws IOException {
    final String binary = "<binary id=\"%d\" name=\"\" kind=\"COMPOSITION\" navigation=\"BIDIRECTIONAL\">"
                          + "<role entity=\"1\" name=\"\" visibility=\"PRIVATE\" lower=\"0\" upper=\"%s\"/>"
                          + "<role entity=\"2\" name=\"\" visibility=\"PRIVATE\" lower=\"0\" upper=\"*\"/></binary>";
    final String model = CLASSES + binary.formatted(2 + 1, "*") + binary.formatted(2 + 2, "1")
                          + "<associationClass id=\"5\" name=\"Job\" visibility=\"PUBLIC\" abstract=\"0\""
                          + " association=\"3\"/>"
                          + "<inheritance id=\"6\" child=\"1\" parent=\"5\"/>"
                          + "<inheritance id=\"7\" child=\"5\" parent=\"2\"/>";
    final String link = "<%s element=\"%d\" color=\"#000000\"/>";
    final String diagram = "<diagram name=\"D\" open=\"true\" grid=\"10\">" + link.formatted("edge", 2 + 2 + 2)
                           + link.formatted("edge", 2 + 2 + 2 + 1)
                           + "<note id=\"1\" x=\"0\" y=\"0\" width=\"60\" height=\"40\" color=\"#ffffcc\">"
                           + "<text>N</text>" + link.formatted("link", 2 + 2 + 2) + link.formatted("link", 1)
                           + "</note></diagram>";
    final Project project = read(Archives.project(model, diagram));
    final Diagram read = project.getDiagrams().getFirst();
    assertAll(
        () -> assertEquals(AggregationKind.AGGREGATION, ((AssociationClass) project.getModel().find(2 + 2 + 1)
            .orElseThrow()).getAssociation().getKind()),
        () -> assertTrue(project.getModel().find(2 + 1).isEmpty()),
        () -> assertEquals(AggregationKind.COMPOSITION, ((Binary) project.getModel().find(2 + 2).orElseThrow())
            .getKind()),
        () -> assertTrue(project.getModel().find(2 + 2 + 2).isEmpty()),
        () -> assertTrue(project.getModel().find(2 + 2 + 2 + 1).isPresent()),
        () -> assertTrue(read.edge(2 + 2 + 2).isEmpty()),
        () -> assertTrue(read.edge(2 + 2 + 2 + 1).isPresent()),
        () -> assertEquals(List.of(1), read.getNotes().getFirst().links().stream().map(Note.Link::elementId).toList()));
  }

  /**
   * A document of an alpha nesting a classifier twice, in an enumeration or in itself is corrected, never rejected
   * (decided by the maintainer on 2026-12-11): the nesting that breaks the ownership of the nested classifiers is left
   * out, with its line in the diagrams.
   *
   * @throws IOException if the document cannot be read.
   */
  @Test
  @DisplayName("Conversion: an alpha nesting a classifier in two classifiers keeps the first nesting")
  void testNestingCorrections() throws IOException {
    final String model = CLASSES + "<enumeration id=\"3\" name=\"E\"/>"
                         + "<innerClass id=\"4\" child=\"1\" parent=\"2\"/>"
                         + "<innerClass id=\"5\" child=\"1\" parent=\"2\"/>"
                         + "<innerClass id=\"6\" child=\"2\" parent=\"1\"/>"
                         + "<innerClass id=\"7\" child=\"2\" parent=\"3\"/>";
    final String diagram = "<diagram name=\"D\" open=\"true\" grid=\"10\"><edge element=\"5\" color=\"#000000\"/>"
                           + "</diagram>";
    final Project project = read(Archives.project(model, diagram));
    assertAll(
        () -> assertTrue(project.getModel().find(2 + 2).isPresent()),
        () -> assertTrue(project.getModel().find(2 + 2 + 1).isEmpty()),
        () -> assertTrue(project.getModel().find(2 + 2 + 2).isEmpty()),
        () -> assertTrue(project.getModel().find(2 + 2 + 2 + 1).isEmpty()),
        () -> assertTrue(project.getDiagrams().getFirst().edge(2 + 2 + 1).isEmpty()));
  }

  /**
   * A generalization breaking another rule of the model is not a project.
   */
  @Test
  @DisplayName("Reader: a circular generalization is not a project")
  void testInheritanceCycle() {
    assertEquals(FormatError.NOT_A_PROJECT, error(CLASSES + "<inheritance id=\"3\" child=\"1\" parent=\"2\"/>"
                                                  + "<inheritance id=\"4\" child=\"2\" parent=\"1\"/>", ""));
  }

  /**
   * A newer format version is rejected before the content is read, by the choice of the reader.
   */
  @Test
  @DisplayName("Reader: a newer format version is rejected before the content is read")
  void testVersion() {
    final String newer = String.valueOf(ProjectFormat.FORMAT_VERSION + 1);
    assertEquals(FormatError.UNSUPPORTED_VERSION, assertThrows(FileFormatException.class, () -> {
      try (InputStream in = Archives.archive(Archives.document(newer, "<invalid/>"))) {
        ProjectFormat.read(in);
      }
    }).getError());
  }


  /**
   * A note of a document of version 1, written by 6.0.0-alpha.1 to alpha.3, where a note belonged to its diagram, gets
   * an identifier of its own, above those of the elements; from version 2, a note keeps its identifier, shared by its
   * copies in the diagrams, unless an element has it: the identifiers being unique in the project, the note then gets
   * the next identifier above every identifier of the document, the same in every diagram; a note without identifier
   * is not a project (issue #116 of GitHub).
   *
   * @throws IOException if a document cannot be read.
   */
  @Test
  @DisplayName("Reader: the notes get identifiers unique in the project, those of version 2 keep theirs if free")
  void testNoteIds() throws IOException {
    final String note = "<note%s x=\"0\" y=\"0\" width=\"60\" height=\"40\" color=\"#ffffcc\">"
                        + "<text>%s</text></note>";
    final String twoNotes = "<diagram name=\"%s\" open=\"true\" grid=\"10\">" + note.formatted("%s", "First")
                            + note.formatted("%s", "Second") + "</diagram>";
    final Project first = read(Archives.document("1", Archives.DISPLAY + "<model>" + CLASSES + "</model>"
                                                      + twoNotes.formatted("A", "", "")
                                                      + twoNotes.formatted("B", "", "")));
    final Project second = read(Archives.project(CLASSES, twoNotes.formatted("A", " id=\"7\"", " id=\"3\"")
                                                          + twoNotes.formatted("B", " id=\"3\"", " id=\"8\"")));
    final Project clashing = read(Archives.project(CLASSES, twoNotes.formatted("A", " id=\"2\"", " id=\"3\"")
                                                            + twoNotes.formatted("B", " id=\"2\"", " id=\"8\"")));
    assertAll(
        () -> assertEquals("[9, 3]", clashing.getDiagrams().getFirst().getNotes().stream().map(Note::id).toList()
                                             .toString()),
        () -> assertEquals("[9, 8]", clashing.getDiagrams().getLast().getNotes().stream().map(Note::id).toList()
                                             .toString()),
        () -> assertEquals("[3, 4, 5, 6]", first.getDiagrams().stream()
                                                .flatMap(diagram -> diagram.getNotes().stream()).map(Note::id)
                                                .toList().toString()),
        () -> assertEquals("[3, 7, 8]", second.getNotes().stream().map(Note::id).toList().toString()),
        () -> assertEquals(FormatError.NOT_A_PROJECT, error(CLASSES, twoNotes.formatted("A", "", ""))),
        () -> assertEquals(FormatError.NOT_A_PROJECT,
                           error(CLASSES, twoNotes.formatted("A", " id=\"3\"", " id=\"3\""))));
  }

  /**
   * A document of the alphas is loaded converted, its version and the changes of the conversion of UML 1.4 to UML
   * 2.5.1 listed: a composition corrected, a generalization left out, the name of an association merged into its
   * association class dropped, a keyword of a dependency that UML 2.5.1 no longer has, an array of a classifier of
   * the model made a multiplicity; a document of the current version lists nothing.
   *
   * @throws IOException if a document cannot be read.
   */
  @Test
  @DisplayName("Conversion: the changes of an alpha converted to UML 2.5.1 are listed")
  void testNotices() throws IOException {
    final String role = "<role entity=\"%d\" name=\"\" visibility=\"PRIVATE\" lower=\"0\" upper=\"*\"/>";
    final String model = "<class id=\"1\" name=\"A\" visibility=\"PUBLIC\" abstract=\"0\">"
                         + "<attribute name=\"bs\" type=\"B[]\" visibility=\"PRIVATE\" static=\"0\" constant=\"0\""
                         + " default=\"\"/></class>"
                         + "<class id=\"2\" name=\"B\" visibility=\"PUBLIC\" abstract=\"0\"/>"
                         + "<binary id=\"3\" name=\"works\" kind=\"COMPOSITION\" navigation=\"BIDIRECTIONAL\">"
                         + role.formatted(1) + role.formatted(2) + "</binary>"
                         + "<associationClass id=\"4\" name=\"Job\" visibility=\"PUBLIC\" abstract=\"0\""
                         + " association=\"3\"/>"
                         + "<inheritance id=\"5\" child=\"1\" parent=\"4\"/>"
                         + "<dependency id=\"6\" source=\"1\" target=\"2\" label=\"«friend»\"/>";
    final ProjectFormat.Loaded loaded;
    try (InputStream in = Archives.archive(Archives.project(model, ""))) {
      loaded = ProjectFormat.load(in);
    }
    final ByteArrayOutputStream current = new ByteArrayOutputStream();
    ProjectFormat.write(loaded.project(), current);
    final ProjectFormat.Loaded again = ProjectFormat.load(new ByteArrayInputStream(current.toByteArray()));
    assertAll(
        () -> assertEquals(ProjectFormat.LEGACY_VERSION, loaded.formatVersion()),
        () -> assertTrue(loaded.converted()),
        () -> assertEquals(List.of(new Notice(Notice.Kind.COMPOSITION_CORRECTED, "A – B"),
                                   new Notice(Notice.Kind.ASSOCIATION_NAME_DROPPED, "Job", List.of("works")),
                                   new Notice(Notice.Kind.GENERALIZATION_SKIPPED, "A → Job"),
                                   new Notice(Notice.Kind.DEPENDENCY_CONVERTED, "A → B", List.of("«friend»", "friend")),
                                   new Notice(Notice.Kind.ARRAY_CONVERTED, "A.bs", List.of("B[]", "B [0..*]"))),
                           loaded.notices()),
        () -> assertFalse(again.converted()),
        () -> assertEquals(ProjectFormat.FORMAT_VERSION, again.formatVersion()),
        () -> assertEquals(List.of(), again.notices()));
  }

  /**
   * A note attached to a class and to its association keeps one line to their association class, the first one, the
   * same once the project is saved and opened again.
   *
   * @throws IOException if a document cannot be read or written.
   */
  @Test
  @DisplayName("Conversion: a note attached to a class and to its association keeps its first line")
  void testNoteOnBoth() throws IOException {
    final String link = "<link element=\"%d\" color=\"#000000\"><point x=\"%d\" y=\"1\"/>"
                        + "<point x=\"9\" y=\"9\"/></link>";
    final Project project = read(Archives.project(
        CLASSES + "<binary id=\"3\" name=\"\" kind=\"NONE\" navigation=\"BIDIRECTIONAL\">" + roles(1, 2)
        + "</binary><associationClass id=\"4\" name=\"C\" visibility=\"PUBLIC\" abstract=\"0\" association=\"3\"/>",
        "<diagram name=\"A\" open=\"true\" grid=\"10\"><note id=\"9\" x=\"0\" y=\"0\" width=\"10\" height=\"10\""
        + " color=\"#ffffff\"><text>Both</text>" + link.formatted(3, 1) + link.formatted(4, 2) + "</note></diagram>"));
    final List<Note.Link> links = project.getDiagrams().getFirst().getNotes().getFirst().links();
    final ByteArrayOutputStream out = new ByteArrayOutputStream();
    ProjectFormat.write(project, out);
    final Project again = ProjectFormat.read(new ByteArrayInputStream(out.toByteArray()));
    assertAll(
        () -> assertEquals(1, links.size()),
        () -> assertEquals(project.getModel().elementsOf(AssociationClass.class).getFirst().getId(),
                           links.getFirst().elementId()),
        () -> assertEquals(1, links.getFirst().route().points().getFirst().x()),
        () -> assertEquals(links, again.getDiagrams().getFirst().getNotes().getFirst().links()));
  }

}
