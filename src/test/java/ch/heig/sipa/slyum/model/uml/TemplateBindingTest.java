package ch.heig.sipa.slyum.model.uml;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link TemplateParameter}, {@link TemplateParameterSubstitution} and {@link TemplateBinding}.
 */
final class TemplateBindingTest {

  /** The model of the test. */
  private final UmlModel model = new UmlModel();
  /** A template class of the model. */
  private final UmlClass list = model.add(new UmlClass(model.nextId(), "List"));
  /** A class of the model bound to the template. */
  private final UmlClass books = model.add(new UmlClass(model.nextId(), "Books"));

  /**
   * A classifier with parameters is a template; a parameter is a classifier parameter by default, its texts stripped;
   * the change is reported.
   */
  @Test
  @DisplayName("Template: a classifier with parameters is a template")
  void testParameters() {
    final RecordingListener listener = new RecordingListener();
    model.addListener(listener);
    list.setTemplateParameters(List.of(new TemplateParameter("T"), new TemplateParameter("n", " int ", " 10 ")));
    final Enumeration kinds = new Enumeration(model.nextId(), "Kinds");
    kinds.setTemplateParameters(List.of(new TemplateParameter("K")));
    assertAll(
        () -> assertEquals(new TemplateParameter("T", "", ""), list.getTemplateParameters().getFirst()),
        () -> assertEquals("int", list.getTemplateParameters().getLast().type()),
        () -> assertEquals("10", list.getTemplateParameters().getLast().defaultValue()),
        () -> assertEquals(List.of(RecordingListener.changed(list)), listener.take()),
        () -> assertEquals(kinds.getTemplateParameters(), kinds.copy(model.nextId()).getTemplateParameters()),
        () -> assertTrue(books.getTemplateParameters().isEmpty()),
        () -> assertThrows(ModelException.class, () -> new TemplateParameter("two words")),
        () -> assertThrows(NullPointerException.class, () -> new TemplateParameter("T", null, "")),
        () -> assertThrows(NullPointerException.class, () -> new TemplateParameter("T", "", null)));
  }

  /**
   * A binding substitutes parameters of its template only, by values not blank; it is removed with its classifiers
   * and follows a class that becomes an association class.
   */
  @Test
  @DisplayName("Template: a binding substitutes the parameters of its template only")
  void testBinding() {
    list.setTemplateParameters(List.of(new TemplateParameter("T")));
    final TemplateParameterSubstitution book = new TemplateParameterSubstitution("T", " Book ");
    final TemplateBinding binding = model.add(new TemplateBinding(model.nextId(), books, list, List.of(book)));
    final RecordingListener listener = new RecordingListener();
    model.addListener(listener);
    binding.setSubstitutions(List.of(new TemplateParameterSubstitution("T", "Item")));
    final UmlClass other = model.add(new UmlClass(model.nextId(), "Other"));
    final AssociationClass attached = model.attach(books, model.add(new Binary(model.nextId(), AggregationKind.NONE,
                                                                               other, list)));
    final Classifier bound = binding.getBound();
    final List<Element> removed = model.remove(list);
    final List<TemplateParameterSubstitution> unknown = List.of(new TemplateParameterSubstitution("U", "X"));
    final TemplateBinding outside = new TemplateBinding(model.nextId(), new UmlClass(model.nextId(), "X"), other,
                                                        List.of());
    assertAll(
        () -> assertEquals("Book", book.actual()),
        () -> assertEquals("Books - List", new TemplateBinding(model.nextId(), books, list, List.of()).getName()),
        () -> assertSame(list, binding.getTemplate()),
        () -> assertEquals("Item", binding.getSubstitutions().getFirst().actual()),
        () -> assertEquals(List.of(RecordingListener.changed(binding)), listener.take().subList(0, 1)),
        () -> assertSame(attached, bound),
        () -> assertTrue(removed.contains(binding)),
        () -> assertEquals(ValidationError.TEMPLATE_BINDING, assertThrows(ModelException.class,
            () -> binding.setSubstitutions(unknown)).getError()),
        () -> assertThrows(IllegalArgumentException.class, () -> new TemplateParameterSubstitution("T", " ")),
        () -> assertThrows(NullPointerException.class, () -> new TemplateParameterSubstitution("T", null)),
        () -> assertEquals(ValidationError.UNKNOWN_ELEMENT, assertThrows(ModelException.class,
            () -> model.add(outside)).getError()));
  }

  /**
   * A binding follows its template when it becomes an association class, and is removed with its bound classifier.
   */
  @Test
  @DisplayName("Template: a binding follows its template and is removed with its bound classifier")
  void testTemplateReplaced() {
    final TemplateBinding binding = model.add(new TemplateBinding(model.nextId(), books, list, List.of()));
    final UmlClass a = model.add(new UmlClass(model.nextId(), "A"));
    final UmlClass b = model.add(new UmlClass(model.nextId(), "B"));
    final AssociationClass attached = model.attach(list, model.add(new Binary(model.nextId(), AggregationKind.NONE,
                                                                               a, b)));
    final Classifier template = binding.getTemplate();
    final List<Element> removed = model.remove(books);
    assertAll(
        () -> assertSame(attached, template),
        () -> assertSame(books, binding.getBound()),
        () -> assertTrue(removed.contains(binding)));
  }

}
