/**
 * Slyum, the editor of modelling diagrams designed for teaching: today the class diagrams of UML 1.4.
 *
 * <p>The packages {@code model} (projects and UML model), {@code history} (undo and redo), {@code geometry},
 * {@code render} (drawing surface and figures of the diagrams), {@code persistence} (project format, import of the
 * files of Slyum 5.x, settings) and {@code update} (automatic update from the releases on GitHub) hold the logic,
 * without any dependency on JavaFX; the package {@code app} holds the JavaFX user interface.</p>
 */
module ch.heig.sipa.slyum {
  requires java.logging;
  requires java.net.http;
  requires java.xml;
  requires org.apache.fontbox;
  requires org.apache.pdfbox;
  requires org.commonmark;
  requires javafx.controls;
  requires javafx.fxml;

  exports ch.heig.sipa.slyum.geometry;
  exports ch.heig.sipa.slyum.history;
  exports ch.heig.sipa.slyum.model.project;
  exports ch.heig.sipa.slyum.model.uml14;
  exports ch.heig.sipa.slyum.persistence;
  exports ch.heig.sipa.slyum.persistence.legacy;
  exports ch.heig.sipa.slyum.render;
  exports ch.heig.sipa.slyum.render.export;
  exports ch.heig.sipa.slyum.render.uml14;
  exports ch.heig.sipa.slyum.update;
  exports ch.heig.sipa.slyum.app to javafx.graphics;
  opens ch.heig.sipa.slyum.app to javafx.fxml;
}
