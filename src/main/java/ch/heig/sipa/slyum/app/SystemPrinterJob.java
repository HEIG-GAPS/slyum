package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.geometry.Dimension;
import javafx.print.PageLayout;
import javafx.print.PageOrientation;
import javafx.print.Printer;
import javafx.print.PrinterJob;
import javafx.scene.Node;
import javafx.stage.Window;

import java.util.Optional;

/**
 * A job of JavaFX seen as a job of the printing, created by the {@link SystemPrinter}: every method delegates to the
 * {@link PrinterJob}, except the page setup, which the printer keeps for its next jobs.
 *
 * <p>Confined to the JavaFX Application Thread.</p>
 */
final class SystemPrinterJob implements Printing.Job {

  // *******************************************************************************************************************
  // Attributes
  // *******************************************************************************************************************

  /** The job of JavaFX. */
  private final PrinterJob fxJob;
  /** The printer that created the job, which keeps the page setup accepted by the user. */
  private final SystemPrinter printer;

  // *******************************************************************************************************************
  // Construction & Initialization
  // *******************************************************************************************************************

  /**
   * Wraps a job of JavaFX.
   *
   * @param fxJob the job of JavaFX.
   * @param printer the printer that created the job.
   */
  SystemPrinterJob(final PrinterJob fxJob, final SystemPrinter printer) {
    this.fxJob = fxJob;
    this.printer = printer;
  }

  // *******************************************************************************************************************
  // Job
  // *******************************************************************************************************************

  /**
   * Tells whether the user chose a page setup in the application.
   *
   * @return {@code true} if a page setup was chosen.
   */
  @Override
  public boolean pageSetUp() {
    return printer.pageSetUp();
  }

  /**
   * Names the job.
   *
   * @param name the name, shown by the queue of the printer.
   */
  @Override
  public void name(final String name) {
    fxJob.getJobSettings().setJobName(name);
  }

  /**
   * Sets the orientation of the page, on the paper of the job with the default margins.
   *
   * @param orientation the orientation.
   */
  @Override
  public void orient(final PageOrientation orientation) {
    fxJob.getJobSettings().setPageLayout(fxJob.getPrinter().createPageLayout(
        fxJob.getJobSettings().getPageLayout().getPaper(), orientation, Printer.MarginType.DEFAULT));
  }

  /**
   * Shows the page setup dialog of the system and keeps the page setup accepted for the next jobs; a cancelled
   * dialog keeps the page setup chosen before.
   *
   * @param owner the owner window.
   *
   * @return {@code true} if the user accepted the page setup.
   */
  @Override
  public boolean showPageSetupDialog(final Window owner) {
    final boolean accepted = fxJob.showPageSetupDialog(owner);
    Optional.of(fxJob.getJobSettings().getPageLayout()).filter(layout -> accepted).ifPresent(printer::keep);
    return accepted;
  }

  /**
   * Shows the print dialog of the system.
   *
   * @param owner the owner window.
   *
   * @return {@code true} if the user chose to print.
   */
  @Override
  public boolean showPrintDialog(final Window owner) {
    return fxJob.showPrintDialog(owner);
  }

  /**
   * Returns the printable area of the page of the job.
   *
   * @return its size, in points.
   */
  @Override
  public Dimension printableArea() {
    final PageLayout layout = fxJob.getJobSettings().getPageLayout();
    return new Dimension(layout.getPrintableWidth(), layout.getPrintableHeight());
  }

  /**
   * Prints a page.
   *
   * @param page the page.
   *
   * @return {@code true} if the page was printed.
   */
  @Override
  public boolean printPage(final Node page) {
    return fxJob.printPage(page);
  }

  /**
   * Ends the job.
   *
   * @return {@code true} if the job was sent to the printer.
   */
  @Override
  public boolean endJob() {
    return fxJob.endJob();
  }

  /**
   * Cancels the job.
   */
  @Override
  public void cancelJob() {
    fxJob.cancelJob();
  }

}
