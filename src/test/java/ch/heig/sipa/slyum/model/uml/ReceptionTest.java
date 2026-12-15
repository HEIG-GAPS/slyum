package ch.heig.sipa.slyum.model.uml;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link Reception}, {@link Port} and of the active classes.
 */
final class ReceptionTest {

  /** The changes reported by {@link #testPort()}: the port added and its seven values. */
  private static final int PORT_CHANGES = 8;
  /** The model of the test. */
  private final UmlModel model = new UmlModel();
  /** A class of the model. */
  private final UmlClass alarm = model.add(new UmlClass(model.nextId(), "Alarm"));

  /**
   * A reception is public, without parameter by default; its changes are reported as changes of its class, and its
   * copy keeps its values without class.
   */
  @Test
  @DisplayName("Reception: a reception declares a signal received by its class")
  void testReception() {
    final Reception ring = new Reception("Ring");
    ring.setName("Fire");
    final RecordingListener listener = new RecordingListener();
    model.addListener(listener);
    alarm.addReception(ring);
    ring.setVisibility(Visibility.PROTECTED);
    ring.setParameters(List.of(new Parameter("level", new Type("int"))));
    final Reception copy = ring.copy();
    final String event = RecordingListener.changed(alarm);
    assertAll(
        () -> assertEquals("Fire", copy.getName()),
        () -> assertEquals(Visibility.PROTECTED, copy.getVisibility()),
        () -> assertEquals(1, copy.getParameters().size()),
        () -> assertNull(copy.getOwner()),
        () -> assertSame(alarm, ring.getOwner()),
        () -> assertEquals(List.of(ring), alarm.getReceptions()),
        () -> assertEquals(List.of(event, event, event), listener.take()),
        () -> assertThrows(IllegalArgumentException.class, () -> alarm.addReception(ring)),
        () -> assertThrows(ModelException.class, () -> ring.setName("two words")),
        () -> assertThrows(NullPointerException.class, () -> ring.setVisibility(null)),
        () -> assertTrue(alarm.removeReception(ring)),
        () -> assertFalse(alarm.removeReception(ring)),
        () -> assertNull(ring.getOwner()));
  }

  /**
   * A port is a public service port of multiplicity one by default; its values change, are reported and copied.
   */
  @Test
  @DisplayName("Port: a port is a public service port of multiplicity one by default")
  void testPort() {
    final Port port = new Port("in", new Type("Sensor"));
    final boolean[] defaults = {port.isService(), port.isBehavior(), port.isConjugated()};
    final Visibility visibility = port.getVisibility();
    final RecordingListener listener = new RecordingListener();
    model.addListener(listener);
    alarm.addPort(port);
    port.setName("out");
    port.setType(new Type("Bell"));
    port.setVisibility(Visibility.PRIVATE);
    port.setMultiplicity(Multiplicity.ZERO_OR_MORE);
    port.setService(false);
    port.setBehavior(true);
    port.setConjugated(true);
    final Port copy = port.copy();
    assertAll(
        () -> assertTrue(defaults[0]),
        () -> assertFalse(defaults[1]),
        () -> assertFalse(defaults[2]),
        () -> assertEquals(Visibility.PUBLIC, visibility),
        () -> assertEquals("out", copy.getName()),
        () -> assertEquals(new Type("Bell"), copy.getType()),
        () -> assertEquals(Visibility.PRIVATE, copy.getVisibility()),
        () -> assertEquals(Multiplicity.ZERO_OR_MORE, copy.getMultiplicity()),
        () -> assertFalse(copy.isService()),
        () -> assertTrue(copy.isBehavior()),
        () -> assertTrue(copy.isConjugated()),
        () -> assertEquals(List.of(port), alarm.getPorts()),
        () -> assertEquals(PORT_CHANGES, listener.take().size()),
        () -> assertThrows(IllegalArgumentException.class, () -> alarm.addPort(port)),
        () -> assertThrows(NullPointerException.class, () -> new Port("p", null)),
        () -> assertThrows(NullPointerException.class, () -> port.setMultiplicity(null)),
        () -> assertTrue(alarm.removePort(port)),
        () -> assertFalse(alarm.removePort(port)));
  }

  /**
   * A class is passive by default; it becomes active, and its copy, or the association class it becomes, keeps whether
   * it is active, its receptions and its ports; a change without class is reported to nobody.
   */
  @Test
  @DisplayName("Class: an active class, its receptions and its ports are copied")
  void testActiveClass() {
    final boolean passive = alarm.isActive();
    alarm.setActive(true);
    alarm.addReception(new Reception("Ring"));
    alarm.addPort(new Port("in", new Type("Sensor")));
    final UmlClass copy = alarm.copy(model.nextId());
    final UmlClass a = model.add(new UmlClass(model.nextId(), "A"));
    final UmlClass b = model.add(new UmlClass(model.nextId(), "B"));
    final AssociationClass attached = model.attach(alarm, model.add(new Binary(model.nextId(), AggregationKind.NONE,
                                                                               a, b)));
    final Reception alone = new Reception("Alone");
    alone.setName("Lonely");
    final Port free = new Port("free", new Type("T"));
    free.setService(false);
    assertAll(
        () -> assertFalse(passive),
        () -> assertTrue(copy.isActive()),
        () -> assertEquals("Ring", copy.getReceptions().getFirst().getName()),
        () -> assertEquals("in", copy.getPorts().getFirst().getName()),
        () -> assertTrue(attached.isActive()),
        () -> assertEquals(1, attached.getPorts().size()),
        () -> assertEquals("Lonely", alone.getName()),
        () -> assertFalse(free.isService()));
  }

}
