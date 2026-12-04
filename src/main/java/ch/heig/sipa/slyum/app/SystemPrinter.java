package ch.heig.sipa.slyum.app;

import javafx.print.PageLayout;
import javafx.print.PrinterJob;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * The printer of the system, through {@link PrinterJob} of JavaFX: the production value of
 * {@link Dialogs.Natives#printer()}, replaced in the tests (the headless tests have no printer).
 *
 * <p>Each job is created on the default printer of the system; the page setup accepted by the user is kept by this
 * printer and given to its next jobs, as Slyum 5.x kept it for the whole application. Every method only delegates to
 * JavaFX, the logic of the printing being in {@link Printing}.</p>
 *
 * <p>Confined to the JavaFX Application Thread.</p>
 */
final class SystemPrinter implements Supplier<Optional<Printing.Job>> {

  // *******************************************************************************************************************
  // Attributes
  // *******************************************************************************************************************

  /** The page setup accepted by the user, given to the next jobs; nothing before the first page setup. */
  private Optional<PageLayout> chosen = Optional.empty();

  // *******************************************************************************************************************
  // Construction & Initialization
  // *******************************************************************************************************************

  /**
   * Creates the printer of the system, without page setup chosen.
   */
  SystemPrinter() {
    // The page setup is chosen later by the user.
  }

  // *******************************************************************************************************************
  // Printer
  // *******************************************************************************************************************

  /**
   * Creates a job on the default printer of the system, with the page setup chosen before, if any.
   *
   * @return the job, or nothing if the system has no printer.
   */
  @Override
  public Optional<Printing.Job> get() {
    return Optional.ofNullable(PrinterJob.createPrinterJob()).map(this::wrap);
  }

  /**
   * Wraps a job of JavaFX, after giving it the page setup chosen before.
   *
   * @param job the job of JavaFX.
   *
   * @return the job of the printing.
   */
  private Printing.Job wrap(final PrinterJob job) {
    chosen.ifPresent(job.getJobSettings()::setPageLayout);
    return new SystemPrinterJob(job, this);
  }

  // *******************************************************************************************************************
  // Page setup
  // *******************************************************************************************************************

  /**
   * Tells whether the user chose a page setup in the application.
   *
   * @return {@code true} if a page setup was chosen.
   */
  boolean pageSetUp() {
    return chosen.isPresent();
  }

  /**
   * Keeps the page setup accepted by the user, given to the next jobs.
   *
   * @param layout the page setup accepted.
   */
  void keep(final PageLayout layout) {
    chosen = Optional.of(layout);
  }

}
