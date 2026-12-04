package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.model.uml14.ModelException;
import ch.heig.sipa.slyum.persistence.FileFormatException;
import ch.heig.sipa.slyum.update.UpdateException;

import java.io.IOException;
import java.text.MessageFormat;
import java.util.Locale;
import java.util.ResourceBundle;

/**
 * The texts of the user interface ({@code ch/heig/sipa/slyum/app/messages*.properties}) in the language of the
 * application, and the translation of the errors into messages for the user (AGENTS.md §12).
 *
 * <p><b>Errors</b> ({@link #error(Throwable)}): a value rejected by the model is explained by the key
 * {@code error.validation.<code>}, a rejected file by {@code error.format.<code>}, a failed update by
 * {@code error.update.<code>}, any other input or output problem by {@code error.io}; anything else by
 * {@code error.unexpected}. The messages never quote the content of the files.</p>
 *
 * <p>Immutable, safe for concurrent use.</p>
 */
final class Messages {

  /** The base name of the bundle of the texts of the user interface. */
  public static final String BUNDLE_NAME = "ch.heig.sipa.slyum.app.messages";

  /** The locale of the application. */
  private final Locale locale;
  /** The texts. */
  private final ResourceBundle bundle;

  /**
   * Loads the texts of a locale.
   *
   * @param locale the locale of the application ({@link Languages#resolve(Locale)}).
   */
  Messages(final Locale locale) {
    this.locale = locale;
    this.bundle = Languages.bundle(BUNDLE_NAME, locale);
  }

  /**
   * Returns the locale of the application.
   *
   * @return the locale.
   */
  Locale locale() {
    return locale;
  }

  /**
   * Returns the bundle of the texts, for the FXML views.
   *
   * @return the bundle.
   */
  ResourceBundle bundle() {
    return bundle;
  }

  /**
   * Returns a text, its arguments inserted.
   *
   * @param key the key of the text.
   * @param arguments the values of the placeholders {@code {0}}, {@code {1}}…
   *
   * @return the text.
   *
   * @throws java.util.MissingResourceException if the key is not in the bundle.
   */
  String get(final String key, final Object... arguments) {
    return new MessageFormat(bundle.getString(key), locale).format(arguments);
  }

  /**
   * Returns a text without its mnemonic: the text of a menu or a button used elsewhere (tooltip, title).
   *
   * @param key the key of the text.
   *
   * @return the text, without the underscore of its mnemonic.
   */
  String plain(final String key) {
    return get(key).replace("_", "");
  }

  /**
   * Explains an error to the user.
   *
   * @param error the error.
   *
   * @return the localized message.
   */
  String error(final Throwable error) {
    return switch (error) {
      case final ModelException rejected -> get("error.validation." + rejected.getError().name());
      case final FileFormatException rejected -> get("error.format." + rejected.getError().name());
      case final UpdateException failed -> get("error.update." + failed.getError().name());
      case IOException _ -> get("error.io");
      default -> get("error.unexpected");
    };
  }

}
