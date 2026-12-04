package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.geometry.Dimension;
import javafx.print.PageOrientation;
import javafx.scene.Node;
import javafx.stage.Window;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

/**
 * A printer of the system replaced for the tests: no printer at all, or a printer whose dialogs and jobs answer as the
 * test chose, recording what the printing asked (orientations, owners of the dialogs, pages, cancellations, ends).
 *
 * <p>By default, the printer exists, its dialogs are accepted, its pages are printed and its jobs sent, on a printable
 * area of an A4 page in portrait with margins of 0.75 inch (451 × 698 points).</p>
 *
 * <p>Confined to the test and the JavaFX Application Thread; the records may be read from the test thread.</p>
 */
final class FakePrinter implements Supplier<Optional<Printing.Job>> {

  /** The printable area of an A4 page in portrait with the default margins, in points. */
  static final Dimension A4 = new Dimension(451, 698);

  /** Whether the system has a printer. */
  private boolean available = true;
  /** Whether the page setup dialog is accepted. */
  private boolean setupAccepted = true;
  /** Whether the print dialog is accepted. */
  private boolean printAccepted = true;
  /** Whether a page is printed. */
  private boolean pagePrinted = true;
  /** Whether a job is sent. */
  private boolean jobSent = true;
  /** Whether the user chose a page setup. */
  private boolean pageSetUp;
  /** The printable area of the page. */
  private Dimension area = A4;
  /** The names given to the jobs. */
  private final List<String> names = new CopyOnWriteArrayList<>();
  /** The orientations given to the jobs. */
  private final List<PageOrientation> orientations = new CopyOnWriteArrayList<>();
  /** The owners of the dialogs shown. */
  private final List<Window> owners = new CopyOnWriteArrayList<>();
  /** The pages printed. */
  private final List<Node> pages = new CopyOnWriteArrayList<>();
  /** The events of the jobs: {@code "setup"}, {@code "print"}, {@code "cancel"}, {@code "end"}. */
  private final List<String> events = new CopyOnWriteArrayList<>();

  /**
   * Removes the printer of the system, or gives it back.
   *
   * @param exists {@code true} if the system has a printer.
   *
   * @return this printer.
   */
  FakePrinter available(final boolean exists) {
    this.available = exists;
    return this;
  }

  /**
   * Sets the answers of the dialogs.
   *
   * @param setup {@code true} if the page setup dialog is accepted.
   * @param print {@code true} if the print dialog is accepted.
   *
   * @return this printer.
   */
  FakePrinter accept(final boolean setup, final boolean print) {
    this.setupAccepted = setup;
    this.printAccepted = print;
    return this;
  }

  /**
   * Sets the answers of the printer.
   *
   * @param page {@code true} if a page is printed.
   * @param job {@code true} if a job is sent.
   *
   * @return this printer.
   */
  FakePrinter succeed(final boolean page, final boolean job) {
    this.pagePrinted = page;
    this.jobSent = job;
    return this;
  }

  /**
   * Tells whether the user chose a page setup.
   *
   * @param chosen {@code true} if a page setup was chosen.
   *
   * @return this printer.
   */
  FakePrinter pageSetUp(final boolean chosen) {
    this.pageSetUp = chosen;
    return this;
  }

  /**
   * Sets the printable area of the page.
   *
   * @param printable the printable area, in points.
   *
   * @return this printer.
   */
  FakePrinter area(final Dimension printable) {
    this.area = printable;
    return this;
  }

  /**
   * Returns the names given to the jobs.
   *
   * @return the names, in their order.
   */
  List<String> names() {
    return names;
  }

  /**
   * Returns the orientations given to the jobs.
   *
   * @return the orientations, in their order.
   */
  List<PageOrientation> orientations() {
    return orientations;
  }

  /**
   * Returns the owners of the dialogs shown.
   *
   * @return the owners, in their order.
   */
  List<Window> owners() {
    return owners;
  }

  /**
   * Returns the pages printed.
   *
   * @return the pages, in their order.
   */
  List<Node> pages() {
    return pages;
  }

  /**
   * Returns the events of the jobs.
   *
   * @return the events, in their order: {@code "setup"}, {@code "print"}, {@code "cancel"}, {@code "end"}.
   */
  List<String> events() {
    return events;
  }

  /**
   * Creates a job, unless the printer was removed.
   *
   * @return the job, or nothing.
   */
  @Override
  public Optional<Printing.Job> get() {
    return available ? Optional.of(new Job()) : Optional.empty();
  }

  /**
   * A job of the replaced printer, answering and recording as its printer says.
   */
  private final class Job implements Printing.Job {

    /**
     * Tells whether the user chose a page setup.
     *
     * @return the value set by the test.
     */
    @Override
    public boolean pageSetUp() {
      return pageSetUp;
    }

    /**
     * Records the name.
     *
     * @param name the name.
     */
    @Override
    public void name(final String name) {
      names.add(name);
    }

    /**
     * Records the orientation.
     *
     * @param orientation the orientation.
     */
    @Override
    public void orient(final PageOrientation orientation) {
      orientations.add(orientation);
    }

    /**
     * Records the page setup dialog and answers it.
     *
     * @param owner the owner window.
     *
     * @return the answer set by the test.
     */
    @Override
    public boolean showPageSetupDialog(final Window owner) {
      owners.add(owner);
      events.add("setup");
      return setupAccepted;
    }

    /**
     * Records the print dialog and answers it.
     *
     * @param owner the owner window.
     *
     * @return the answer set by the test.
     */
    @Override
    public boolean showPrintDialog(final Window owner) {
      owners.add(owner);
      events.add("print");
      return printAccepted;
    }

    /**
     * Returns the printable area set by the test.
     *
     * @return the area.
     */
    @Override
    public Dimension printableArea() {
      return area;
    }

    /**
     * Records a page.
     *
     * @param page the page.
     *
     * @return the answer set by the test.
     */
    @Override
    public boolean printPage(final Node page) {
      pages.add(page);
      return pagePrinted;
    }

    /**
     * Records the end of the job.
     *
     * @return the answer set by the test.
     */
    @Override
    public boolean endJob() {
      events.add("end");
      return jobSent;
    }

    /**
     * Records the cancellation of the job.
     */
    @Override
    public void cancelJob() {
      events.add("cancel");
    }

  }

}
