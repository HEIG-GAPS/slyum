package ch.heig.sipa.slyum.persistence;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Builds the archives and the documents of the tests of the project format.
 *
 * <p>Stateless, safe for concurrent use.</p>
 */
final class Archives {

  /** The display of a project, valid. */
  static final String DISPLAY = "<display entities=\"ALL\" parameters=\"TYPE_AND_NAME\" enumValues=\"true\""
                                + " types=\"true\"/>";

  /**
   * Prevents the instantiation of this utility class.
   */
  private Archives() {
  }

  /**
   * Returns a document of a project.
   *
   * @param version the format version, as written in the document.
   * @param content the elements after the root element opened.
   *
   * @return the document.
   */
  static String document(final String version, final String content) {
    return "<?xml version=\"1.0\" encoding=\"UTF-8\"?><project xmlns=\"" + ProjectFormat.NAMESPACE
           + "\" formatVersion=\"" + version + "\" name=\"Library\">" + content + "</project>";
  }

  /**
   * Returns a document of a project of the format version 2, the last one of the alphas, with its display.
   *
   * @param model the elements of the model.
   * @param diagrams the diagrams.
   *
   * @return the document.
   */
  static String project(final String model, final String diagrams) {
    return document(String.valueOf(ProjectFormat.LEGACY_VERSION),
                    DISPLAY + "<model>" + model + "</model>" + diagrams);
  }

  /**
   * Returns an archive.
   *
   * @param entries the names and the contents of the entries, alternately.
   *
   * @return the bytes of the archive.
   *
   * @throws IOException if the archive cannot be written.
   */
  static byte[] zip(final String... entries) throws IOException {
    final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
      for (int index = 0; index < entries.length; index += 2) {
        zip.putNextEntry(new ZipEntry(entries[index]));
        zip.write(entries[index + 1].getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
      }
    }
    return bytes.toByteArray();
  }

  /**
   * Returns an archive holding a document as {@value ProjectFormat#PROJECT_ENTRY}, as a stream.
   *
   * @param document the document.
   *
   * @return the stream of the archive.
   *
   * @throws IOException if the archive cannot be written.
   */
  static InputStream archive(final String document) throws IOException {
    return new ByteArrayInputStream(zip(ProjectFormat.PROJECT_ENTRY, document));
  }

}
