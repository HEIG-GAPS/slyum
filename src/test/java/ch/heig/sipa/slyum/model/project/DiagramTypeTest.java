package ch.heig.sipa.slyum.model.project;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Tests of {@link DiagramType}: the types of diagram implemented, their notation and their identifiers.
 */
final class DiagramTypeTest {

  /**
   * The class diagram of UML 1.4 is the only type, and the default one.
   */
  @Test
  @DisplayName("Diagram type: the class diagram of UML 1.4 is the only type available and the default")
  void testClassDiagram() {
    assertAll(
        () -> assertEquals(List.of(DiagramType.UML14_CLASS), List.of(DiagramType.values())),
        () -> assertSame(DiagramType.UML14_CLASS, DiagramType.DEFAULT),
        () -> assertSame(Notation.UML_14, DiagramType.UML14_CLASS.notation()),
        () -> assertEquals("uml14.class", DiagramType.UML14_CLASS.id()));
  }

  /**
   * The identifier of every type gives the type back.
   *
   * @param type the type.
   */
  @ParameterizedTest
  @EnumSource(DiagramType.class)
  @DisplayName("Diagram type: the identifier of a type, its notation then its kind, gives the type back")
  void testFromId(final DiagramType type) {
    assertAll(
        () -> assertEquals(Optional.of(type), DiagramType.fromId(type.id())),
        () -> assertEquals(type.notation().id(), type.id().substring(0, type.id().indexOf('.'))));
  }

  /**
   * An identifier that is not the one of a type gives nothing.
   *
   * @param id the identifier.
   */
  @ParameterizedTest
  @ValueSource(strings = {"", "uml14", "uml14.sequence", "merise.mcd", "UML14.CLASS"})
  @DisplayName("Diagram type: an unknown identifier gives no type")
  void testUnknown(final String id) {
    assertEquals(Optional.empty(), DiagramType.fromId(id));
  }

}
