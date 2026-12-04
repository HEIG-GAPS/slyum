package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.model.uml14.ModelException;
import ch.heig.sipa.slyum.model.uml14.ValidationError;
import ch.heig.sipa.slyum.persistence.FileFormatException;
import ch.heig.sipa.slyum.persistence.FormatError;
import ch.heig.sipa.slyum.update.UpdateError;
import ch.heig.sipa.slyum.update.UpdateException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.util.Locale;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Tests of {@link Messages}: the texts, their arguments, their mnemonics, and the messages of the errors in every
 * language.
 */
final class MessagesTest {

  /**
   * Provides the locales of the application.
   *
   * @return the four locales.
   */
  static Stream<Locale> locales() {
    return Stream.of(Languages.FRENCH, Languages.GERMAN, Languages.ITALIAN, Languages.ENGLISH);
  }

  /**
   * Every error of the model, of the files and of the update has a message in every language.
   *
   * @param locale the locale.
   */
  @ParameterizedTest
  @MethodSource("locales")
  @DisplayName("Every error code has a message in every language")
  void testErrors(final Locale locale) {
    final Messages messages = new Messages(locale);
    for (final ValidationError error : ValidationError.values()) {
      assertFalse(messages.error(new ModelException(error)).isBlank(), error.name());
    }
    for (final FormatError error : FormatError.values()) {
      assertFalse(messages.error(new FileFormatException(error)).isBlank(), error.name());
    }
    for (final UpdateError error : UpdateError.values()) {
      assertFalse(messages.error(new UpdateException(error)).isBlank(), error.name());
    }
  }

  /**
   * The errors are explained according to their kind.
   */
  @Test
  @DisplayName("The errors are explained according to their kind")
  void testKinds() {
    final Messages messages = new Messages(Languages.FRENCH);
    assertAll(
        () -> assertEquals("Un nom ne peut être ni vide ni contenir d’espaces.",
                           messages.error(new ModelException(ValidationError.INVALID_NAME))),
        () -> assertEquals("Le fichier est trop grand pour être un projet Slyum.",
                           messages.error(new FileFormatException(FormatError.TOO_LARGE))),
        () -> assertEquals(messages.get("error.update.UNAVAILABLE"),
                           messages.error(new UpdateException(UpdateError.UNAVAILABLE))),
        () -> assertEquals(messages.get("error.io"), messages.error(new IOException("disk"))),
        () -> assertEquals(messages.get("error.unexpected"), messages.error(new IllegalStateException())));
  }

  /**
   * The texts take their arguments, lose their mnemonic on request, and the bundle is of the locale.
   */
  @Test
  @DisplayName("The texts take their arguments and lose their mnemonic in plain form")
  void testTexts() {
    final Messages french = new Messages(Languages.FRENCH);
    final Messages german = new Messages(Languages.GERMAN);
    assertAll(
        () -> assertEquals("Slyum 6.0.0 est disponible", french.get("update.offer.title", "6.0.0")),
        () -> assertEquals("Aid_e", french.get("menu.help")),
        () -> assertEquals("Aide", french.plain("menu.help")),
        () -> assertEquals("Check for updates…", new Messages(Languages.ENGLISH).plain("menu.help.update")),
        () -> assertEquals(Languages.GERMAN, german.locale()),
        () -> assertEquals("_Hilfe", german.bundle().getString("menu.help")));
  }

}
