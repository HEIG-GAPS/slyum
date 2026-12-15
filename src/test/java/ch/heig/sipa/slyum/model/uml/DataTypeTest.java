package ch.heig.sipa.slyum.model.uml;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link DataType}, {@link PrimitiveType} and {@link Signal}, and of the kinds a generalization joins.
 */
final class DataTypeTest {

  /** The model of the test. */
  private final UmlModel model = new UmlModel();

  /**
   * A data type, a primitive type and a signal show their keyword; their copies keep their members and their
   * template parameters.
   */
  @Test
  @DisplayName("Data type: a data type, a primitive type and a signal show their keyword and are copied")
  void testKeywords() {
    final DataType money = new DataType(model.nextId(), "Money");
    money.addAttribute(new Property("amount", new Type("Integer")));
    money.setTemplateParameters(List.of(new TemplateParameter("C")));
    final PrimitiveType integer = new PrimitiveType(model.nextId(), "Integer");
    final Signal alarm = new Signal(model.nextId(), "Alarm");
    alarm.addAttribute(new Property("level", new Type("Integer")));
    final DataType moneyCopy = money.copy(model.nextId());
    final Signal alarmCopy = alarm.copy(model.nextId());
    assertAll(
        () -> assertEquals("dataType", money.getStereotype()),
        () -> assertEquals("primitive", integer.getStereotype()),
        () -> assertEquals("signal", alarm.getStereotype()),
        () -> assertEquals("amount", moneyCopy.getAttributes().getFirst().getName()),
        () -> assertEquals(List.of(new TemplateParameter("C")), moneyCopy.getTemplateParameters()),
        () -> assertInstanceOf(PrimitiveType.class, integer.copy(model.nextId())),
        () -> assertEquals("level", alarmCopy.getAttributes().getFirst().getName()));
  }

  /**
   * A signal has attributes only: an operation is refused (UML 2.5.1, §10.3).
   */
  @Test
  @DisplayName("Signal: a signal has no operation")
  void testSignalOperation() {
    final Signal alarm = new Signal(model.nextId(), "Alarm");
    final Operation ring = new Operation("ring", Type.VOID, Visibility.PUBLIC);
    final ModelException refused = assertThrows(ModelException.class, () -> alarm.addOperation(ring));
    assertAll(
        () -> assertEquals(ValidationError.SIGNAL_OPERATION, refused.getError()),
        () -> assertTrue(alarm.getOperations().isEmpty()),
        () -> assertThrows(NullPointerException.class, () -> alarm.addOperation(null, 0)));
  }

  /**
   * A classifier specializes a classifier of its kind only (UML 2.5.1, {@code specialize_type}): a data type another
   * data type, a primitive type included, a signal another signal.
   */
  @Test
  @DisplayName("Generalization: a data type or a signal specializes a classifier of its kind only")
  void testKinds() {
    final DataType money = new DataType(model.nextId(), "Money");
    final PrimitiveType integer = new PrimitiveType(model.nextId(), "Integer");
    final Signal alarm = new Signal(model.nextId(), "Alarm");
    final Signal fire = new Signal(model.nextId(), "Fire");
    final UmlClass book = new UmlClass(model.nextId(), "Book");
    final int id = model.nextId();
    assertAll(
        () -> assertSame(money, new Generalization(id, integer, money).getGeneral()),
        () -> assertSame(alarm, new Generalization(id, fire, alarm).getGeneral()),
        () -> assertEquals(ValidationError.GENERALIZATION_KINDS,
                           assertThrows(ModelException.class, () -> new Generalization(id, alarm, money)).getError()),
        () -> assertEquals(ValidationError.GENERALIZATION_KINDS,
                           assertThrows(ModelException.class, () -> new Generalization(id, book, money)).getError()));
  }

}
