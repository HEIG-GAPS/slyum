/**
 * The exports of a diagram: vector documents (SVG, EPS, PDF) drawn through the {@code Painter} of the figures, so that
 * an export looks exactly like the screen (AGENTS.md §3), and the encoding of the pixels of a picture as PNG or JPEG.
 *
 * <p>Pure Java: no JavaFX, no AWT, no Swing in this package; the PDF documents are written with PDFBox. The texts are
 * measured by the {@code TextMeasurer} given by the caller (JavaFX in the application, a fixed measure in the tests).
 * </p>
 */
package ch.heig.sipa.slyum.render.export;
