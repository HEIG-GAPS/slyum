package ch.heig.sipa.slyum.model.uml;

import java.util.List;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link Dependency} and of its kinds: {@link Usage}, {@link Abstraction}, {@link Realization},
 * {@link Substitution}.
 */
final class DependencyTest {

  /** The model of the test. */
  private final UmlModel model = new UmlModel();
  /** The client of the dependency. */
  private final UmlClass client = model.add(new UmlClass(model.nextId(), "Client"));
  /** The supplier of the dependency. */
  private final UmlClass supplier = model.add(new UmlClass(model.nextId(), "Supplier"));

  /**
   * A plain dependency goes from its client to its supplier, without keyword nor name; it needs a client and a
   * supplier.
   */
  @Test
  @DisplayName("Dependency: a dependency goes from its clients to its suppliers, without keyword by default")
  void testConstructor() {
    final Dependency dependency = new Dependency(model.nextId(), client, supplier);
    final int id = model.nextId();
    final List<Classifier> none = List.of();
    final List<Classifier> clients = List.of(client);
    final List<Classifier> suppliers = List.of(supplier);
    assertAll(
        () -> assertSame(client, dependency.getSource()),
        () -> assertSame(supplier, dependency.getTarget()),
        () -> assertEquals(List.of(client), dependency.getClients()),
        () -> assertEquals(List.of(supplier), dependency.getSuppliers()),
        () -> assertEquals(List.of(client, supplier), dependency.getClassifiers()),
        () -> assertEquals("", dependency.getKeyword()),
        () -> assertEquals("", dependency.getLabel()),
        () -> assertEquals("", dependency.getName()),
        () -> assertThrows(NullPointerException.class, () -> new Dependency(id, null, supplier)),
        () -> assertThrows(NullPointerException.class, () -> new Dependency(id, client, null)),
        () -> assertThrows(IllegalArgumentException.class, () -> new Dependency(id, none, suppliers)),
        () -> assertThrows(IllegalArgumentException.class, () -> new Dependency(id, clients, none)));
  }

  /**
   * The name, the client and the supplier are changed and the change notified.
   */
  @Test
  @DisplayName("Dependency: the name, the client and the supplier are changed")
  void testSetters() {
    final Dependency dependency = model.add(new Dependency(model.nextId(), client, supplier));
    final RecordingListener listener = new RecordingListener();
    model.addListener(listener);
    dependency.setName(" shows ");
    dependency.setSource(supplier);
    dependency.setTarget(client);
    final String event = RecordingListener.changed(dependency);
    assertAll(
        () -> assertEquals("shows", dependency.getName()),
        () -> assertEquals("shows", dependency.getLabel()),
        () -> assertSame(supplier, dependency.getSource()),
        () -> assertSame(client, dependency.getTarget()),
        () -> assertEquals(List.of(event, event, event), listener.take()),
        () -> assertThrows(NullPointerException.class, () -> dependency.setName(null)),
        () -> assertThrows(NullPointerException.class, () -> dependency.setSource(null)),
        () -> assertThrows(NullPointerException.class, () -> dependency.setTarget(null)));
  }

  /**
   * A dependency of a model links only classifiers of the model; a rejected change leaves it unchanged.
   */
  @Test
  @DisplayName("Dependency: the client and the supplier of a dependency of a model are elements of the model")
  void testUnknownElement() {
    final Dependency dependency = model.add(new Dependency(model.nextId(), client, supplier));
    final UmlClass outside = new UmlClass(model.nextId(), "Outside");
    final ModelException source = assertThrows(ModelException.class, () -> dependency.setSource(outside));
    final ModelException target = assertThrows(ModelException.class, () -> dependency.setTarget(outside));
    assertAll(
        () -> assertEquals(ValidationError.UNKNOWN_ELEMENT, source.getError()),
        () -> assertEquals(ValidationError.UNKNOWN_ELEMENT, target.getError()),
        () -> assertSame(client, dependency.getSource()),
        () -> assertSame(supplier, dependency.getTarget()));
  }

  /**
   * Reversing a dependency exchanges the clients and the suppliers.
   */
  @Test
  @DisplayName("Dependency: reversing a dependency exchanges the client and the supplier")
  void testReverse() {
    final Dependency dependency = new Usage(model.nextId(), client, supplier);
    dependency.reverse();
    assertAll(
        () -> assertSame(supplier, dependency.getSource()),
        () -> assertSame(client, dependency.getTarget()));
  }

  /**
   * A label gives the kind and the name of a dependency, as the conversion of AGENTS.md §2.2: a keyword of a kind or
   * of a stereotype of the standard profile, compared without guillemets nor case, gives the kind; any other text,
   * such as a keyword of UML 1.4 that UML 2.5.1 no longer defines, is the name.
   *
   * @param label the label read.
   * @param kind the simple name of the class of the dependency expected.
   * @param shown the label shown, the keyword in guillemets then the name.
   * @param name the name expected.
   */
  @ParameterizedTest(name = "{0}")
  @CsvSource(delimiter = '|', value = {
      "use|Usage|«use»|''", "«use» print|Usage|«use» print|print", "« Call »|Usage|«Call»|''",
      "create|Usage|«Create»|''", "instantiate|Usage|«Instantiate»|''", "send|Usage|«Send»|''",
      "responsibility|Usage|«Responsibility»|''", "abstraction|Abstraction|«abstraction»|''",
      "derive|Abstraction|«Derive»|''", "«refine»|Abstraction|«Refine»|''", "TRACE|Abstraction|«Trace»|''",
      "realize|Realization|''|''", "substitute|Substitution|«substitute»|''",
      "friend|Dependency|friend|friend", "«access»|Dependency|access|access", "«bind» T|Dependency|bind T|bind T",
      "''|Dependency|''|''", "< test|Dependency|< test|< test", "«use|Dependency|«use|«use"})
  @DisplayName("Dependency: a label gives the kind of a dependency and its name, as the conversion of UML 1.4")
  void testOf(final String label, final String kind, final String shown, final String name) {
    final Dependency dependency = Dependency.of(model.nextId(), client, supplier, label);
    assertAll(
        () -> assertEquals(kind, dependency.getClass().getSimpleName()),
        () -> assertEquals(shown, dependency.getLabel()),
        () -> assertEquals(name, dependency.getName()));
  }

  /**
   * The stereotypes of a usage and of an abstraction are those of their kind; a realization has no keyword.
   */
  @Test
  @DisplayName("Dependency: a usage and an abstraction take the stereotypes of their kind only")
  void testStereotypes() {
    final List<Classifier> clients = List.of(client);
    final List<Classifier> suppliers = List.of(supplier);
    final int id = model.nextId();
    final Usage call = new Usage(id, clients, suppliers, StandardStereotype.CALL);
    final Abstraction trace = Abstraction.create(id, clients, suppliers, StandardStereotype.TRACE);
    assertAll(
        () -> assertSame(StandardStereotype.CALL, call.getStereotype()),
        () -> assertSame(StandardStereotype.TRACE, trace.getStereotype()),
        () -> assertNull(new Usage(id, client, supplier).getStereotype()),
        () -> assertNull(new Realization(id, clients, suppliers).getStereotype()),
        () -> assertEquals("", new Realization(id, clients, suppliers).getKeyword()),
        () -> assertTrue(StandardStereotype.of("unknown").isEmpty()),
        () -> assertThrows(IllegalArgumentException.class,
                           () -> new Usage(id, clients, suppliers, StandardStereotype.DERIVE)),
        () -> assertThrows(IllegalArgumentException.class,
                           () -> Abstraction.create(id, clients, suppliers, StandardStereotype.SEND)));
  }

  /**
   * A new label renames a dependency of the same kind; a label of another kind replaces it under its identifier,
   * with its ends and its package, and the change is reported.
   */
  @Test
  @DisplayName("Dependency: a label of another kind replaces the dependency under its identifier")
  void testRelabel() {
    final UmlPackage library = model.add(new UmlPackage(model.nextId(), "library"));
    final Usage usage = model.add(new Usage(model.nextId(), client, supplier));
    usage.setNamespace(library);
    final Dependency renamed = model.relabel(usage, "«use» shows");
    final RecordingListener listener = new RecordingListener();
    model.addListener(listener);
    final Dependency replaced = model.relabel(usage, "«Call» print");
    assertAll(
        () -> assertSame(usage, renamed),
        () -> assertEquals("shows", usage.getName()),
        () -> assertInstanceOf(Usage.class, replaced),
        () -> assertEquals("«Call» print", replaced.getLabel()),
        () -> assertEquals(usage.getId(), replaced.getId()),
        () -> assertSame(replaced, model.find(usage.getId()).orElseThrow()),
        () -> assertSame(library, replaced.getNamespace()),
        () -> assertEquals(List.of(client), replaced.getClients()),
        () -> assertNull(usage.getModel()),
        () -> assertEquals(List.of(RecordingListener.changed(replaced)), listener.take()),
        () -> assertEquals(ValidationError.UNKNOWN_ELEMENT,
                           assertThrows(ModelException.class, () -> model.relabel(usage, "trace")).getError()));
  }

  /**
   * When a class becomes an association class, its dependencies follow it, as its other relations.
   */
  @Test
  @DisplayName("Dependency: the dependencies of a class follow it when it becomes an association class")
  void testAttachedClass() {
    final UmlClass other = model.add(new UmlClass(model.nextId(), "Other"));
    final Binary association = model.add(new Binary(model.nextId(), AggregationKind.NONE, supplier, other));
    final Dependency dependency = model.add(new Dependency(model.nextId(), client, supplier));
    final Dependency towards = model.add(new Dependency(model.nextId(), supplier, client));
    final AssociationClass attached = model.attach(client, association);
    assertAll(
        () -> assertSame(attached, dependency.getSource()),
        () -> assertSame(supplier, dependency.getTarget()),
        () -> assertSame(attached, towards.getTarget()));
  }

  /**
   * A dependency that changes its kind keeps its constraints, which leave the model with it.
   */
  @Test
  @DisplayName("Dependency: a constraint follows a dependency whose label changes its kind")
  void testRelabelConstrained() {
    final Usage usage = model.add(new Usage(model.nextId(), client, supplier));
    final Constraint constraint = model.add(new Constraint(model.nextId(), "xor", List.of(usage)));
    final Dependency replaced = model.relabel(usage, "«trace»");
    final List<Element> constrained = List.copyOf(constraint.getConstrainedElements());
    model.remove(replaced);
    assertAll(
        () -> assertEquals(1, constrained.size()),
        () -> assertSame(replaced, constrained.getFirst()),
        () -> assertTrue(model.elementsOf(Constraint.class).isEmpty()));
  }

}
