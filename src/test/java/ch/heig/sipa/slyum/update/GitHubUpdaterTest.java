package ch.heig.sipa.slyum.update;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpRequest;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CancellationException;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link GitHubUpdater} on a fake network ({@link FakeHttpClient}): check of the latest release, download and
 * check of the installer, failures.
 */
final class GitHubUpdaterTest {

  /** The repository of the tests. */
  private static final URI REPOSITORY = URI.create("https://example.org/slyum/");
  /** The checksum file of the latest release. */
  private static final URI SUMS = REPOSITORY.resolve("releases/latest/download/SHA256SUMS");
  /** The files of the release 1.2.0. */
  private static final URI FILES = REPOSITORY.resolve("releases/download/slyum-1.2.0/");
  /** The name of the installer of macOS Apple Silicon, version 1.2.0. */
  private static final String INSTALLER = "slyum-1.2.0-macos-aarch64.dmg";
  /** The content of the installer. */
  private static final byte[] CONTENT = "fictitious installer".getBytes(StandardCharsets.US_ASCII);
  /** The notes of the release. */
  private static final byte[] NOTES = "### Added\n- Something new.\n".getBytes(StandardCharsets.UTF_8);
  /** The feed of the releases. */
  private static final URI FEED = REPOSITORY.resolve("releases.atom");
  /** The files of the pre-release 1.3.0-rc.1. */
  private static final URI RC_FILES = REPOSITORY.resolve("releases/download/slyum-1.3.0-rc.1/");
  /** The name of the installer of macOS Apple Silicon, version 1.3.0-rc.1. */
  private static final String RC_INSTALLER = "slyum-1.3.0-rc.1-macos-aarch64.dmg";
  /** The largest installer accepted by the tests, in bytes. */
  private static final long MAX = 64;

  /** The folder of the downloads. */
  @TempDir
  private Path folder;
  /** The fake network. */
  private final FakeHttpClient client = new FakeHttpClient();

  /**
   * Returns the checksum file of the release 1.2.0, as written by {@code sha256sum}.
   *
   * @param installer the content of the installer of macOS Apple Silicon.
   *
   * @return the content of the file.
   */
  private static byte[] sums(final byte[] installer) {
    final String text = GitHubUpdater.sha256(installer) + "  " + INSTALLER + "\n"
                        + GitHubUpdater.sha256(new byte[] {1}) + " *slyum-1.2.0-windows-x64.msi\n"
                        + GitHubUpdater.sha256(NOTES) + "  release-notes.md\n";
    return text.getBytes(StandardCharsets.US_ASCII);
  }

  /**
   * Publishes the release 1.2.0 on the fake network.
   *
   * @return the fake network.
   */
  private FakeHttpClient published() {
    return client.answer(SUMS, FakeHttpClient.Answer.ok(sums(CONTENT)))
                 .answer(FILES.resolve("release-notes.md"), FakeHttpClient.Answer.ok(NOTES))
                 .answer(FILES.resolve(INSTALLER), FakeHttpClient.Answer.ok(CONTENT));
  }

  /**
   * Returns a feed of the releases, as GitHub publishes it, with the links of some releases.
   *
   * @param versions the versions of the releases, newest first.
   *
   * @return the content of the feed.
   */
  private static byte[] feed(final String... versions) {
    final StringBuilder text = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<feed>\n"
                                                 + "  <link rel=\"alternate\" href=\"" + REPOSITORY
                                                 + "releases\"/>\n");
    for (final String version : versions) {
      text.append("  <entry>\n    <id>tag:github.com,2008:Repository/1/slyum-").append(version).append("</id>\n")
          .append("    <link rel=\"alternate\" type=\"text/html\" href=\"").append(REPOSITORY)
          .append("releases/tag/slyum-").append(version).append("\"/>\n  </entry>\n");
    }
    return text.append("</feed>\n").toString().getBytes(StandardCharsets.UTF_8);
  }

  /**
   * Publishes the release 1.2.0 and the pre-release 1.3.0-rc.1, with their feed, on the fake network.
   */
  private void prereleased() {
    final String sums = GitHubUpdater.sha256(CONTENT) + "  " + RC_INSTALLER + "\n"
                        + GitHubUpdater.sha256(NOTES) + "  release-notes.md\n";
    published().answer(FILES.resolve("SHA256SUMS"), FakeHttpClient.Answer.ok(sums(CONTENT)))
               .answer(FEED, FakeHttpClient.Answer.ok(feed("1.3.0-rc.1", "1.2.0", "1.2.0-beta.1", "1.1.0")))
               .answer(RC_FILES.resolve("SHA256SUMS"),
                       FakeHttpClient.Answer.ok(sums.getBytes(StandardCharsets.US_ASCII)))
               .answer(RC_FILES.resolve("release-notes.md"), FakeHttpClient.Answer.ok(NOTES));
  }

  /**
   * Returns the update of an application.
   *
   * @param version the version of the application.
   * @param target its platform, or {@code null}.
   *
   * @return the update.
   */
  private GitHubUpdater updater(final String version, final Target target) {
    return new GitHubUpdater(client, REPOSITORY, Version.parse(version), target, folder.resolve("updates"), MAX);
  }

  /**
   * Returns the release 1.2.0 found by an application 1.1.0 on macOS Apple Silicon.
   *
   * @return the release.
   *
   * @throws Exception if it is not found.
   */
  private Release release() throws Exception {
    return updater("1.1.0", Target.MACOS_AARCH64).check().orElseThrow();
  }

  /**
   * A newer release is found, with its notes and the installer of the platform, through HTTPS only.
   *
   * @throws Exception if the check fails.
   */
  @Test
  @DisplayName("Update: a newer release is proposed with its notes and the installer of the platform")
  void testNewer() throws Exception {
    published();
    final Release release = release();
    assertAll(
        () -> assertEquals(Version.parse("1.2.0"), release.version()),
        () -> assertEquals("### Added\n- Something new.\n", release.notes()),
        () -> assertEquals(FILES.resolve(INSTALLER), release.installer()),
        () -> assertEquals(INSTALLER, release.fileName()),
        () -> assertEquals(GitHubUpdater.sha256(CONTENT), release.sha256()),
        () -> assertTrue(client.requests().stream().allMatch(request -> "https".equals(request.uri().getScheme()))),
        () -> assertTrue(client.requests().stream().allMatch(request -> "GET".equals(request.method()))));
  }

  /**
   * Nothing is proposed when the application is up to date, newer, a development version, or when no installer is
   * published for its platform; a development version or an unknown platform asks nothing to the network.
   */
  @Test
  @DisplayName("Update: nothing is proposed to an application up to date or without installer")
  void testUpToDate() {
    published();
    assertAll(
        () -> assertEquals(Optional.empty(), updater("1.2.0", Target.MACOS_AARCH64).check()),
        () -> assertEquals(Optional.empty(), updater("2.0.0", Target.MACOS_AARCH64).check()),
        () -> assertEquals(Optional.empty(), updater("1.1.0", Target.LINUX_X64_RPM).check()));
    final int requests = client.requests().size();
    assertAll(
        () -> assertEquals(Optional.empty(), updater("1.1.0-SNAPSHOT", Target.MACOS_AARCH64).check()),
        () -> assertEquals(Optional.empty(), updater("1.1.0", null).check()),
        () -> assertEquals(requests, client.requests().size()));
  }

  /**
   * A pre-release is offered the newest release or pre-release of the feed, with the installer of its platform; a
   * release is never offered a pre-release.
   *
   * @throws Exception if the check fails.
   */
  @Test
  @DisplayName("Update: a pre-release is offered the newer pre-releases and releases, a release only the releases")
  void testPrerelease() throws Exception {
    prereleased();
    final Release release = updater("1.3.0-beta.2", Target.MACOS_AARCH64).check().orElseThrow();
    assertAll(
        () -> assertEquals(Version.parse("1.3.0-rc.1"), release.version()),
        () -> assertEquals(RC_FILES.resolve(RC_INSTALLER), release.installer()),
        () -> assertEquals(RC_INSTALLER, release.fileName()),
        () -> assertEquals(GitHubUpdater.sha256(CONTENT), release.sha256()),
        () -> assertEquals("### Added\n- Something new.\n", release.notes()),
        () -> assertEquals(Optional.empty(), updater("1.2.0", Target.MACOS_AARCH64).check()),
        () -> assertEquals(Optional.empty(), updater("1.3.0-rc.1", Target.MACOS_AARCH64).check()),
        () -> assertEquals(Optional.empty(), updater("1.3.0-alpha.1", Target.LINUX_X64_RPM).check()));
  }

  /**
   * A pre-release is offered the release of its version once it is published; a feed without release offers
   * nothing.
   *
   * @throws Exception if the check fails.
   */
  @Test
  @DisplayName("Update: a pre-release is offered the release of its version")
  void testPrereleaseToRelease() throws Exception {
    published().answer(FILES.resolve("SHA256SUMS"), FakeHttpClient.Answer.ok(sums(CONTENT)))
               .answer(FEED, FakeHttpClient.Answer.ok(feed("1.2.0", "1.2.0-rc.1")));
    final Release release = updater("1.2.0-rc.1", Target.MACOS_AARCH64).check().orElseThrow();
    client.answer(FEED, FakeHttpClient.Answer.ok(feed()));
    assertAll(
        () -> assertEquals(Version.parse("1.2.0"), release.version()),
        () -> assertEquals(FILES.resolve(INSTALLER), release.installer()),
        () -> assertEquals(Optional.empty(), updater("1.2.0-rc.1", Target.MACOS_AARCH64).check()));
  }

  /**
   * The check of a pre-release fails when the feed cannot be read or is too large.
   */
  @Test
  @DisplayName("Update: the check of a pre-release fails without feed or with a feed too large")
  void testPrereleaseFailures() {
    final GitHubUpdater updater = updater("1.0.0-beta.1", Target.MACOS_AARCH64);
    client.answer(FEED, FakeHttpClient.Answer.ok(new byte[GitHubUpdater.MAX_FEED + 1]));
    final UpdateException large = assertThrows(UpdateException.class, updater::check);
    client.unreachable(FEED);
    final UpdateException unreachable = assertThrows(UpdateException.class, updater::check);
    assertAll(
        () -> assertEquals(UpdateError.UNAVAILABLE, unreachable.getError()),
        () -> assertEquals(UpdateError.UNAVAILABLE, large.getError()));
  }

  /**
   * The check deletes the installers of a previous update; it fails if they cannot be deleted.
   *
   * @throws Exception if a file cannot be written.
   */
  @Test
  @DisplayName("Update: the installers of a previous update are deleted at the next check")
  void testClean() throws Exception {
    final Path updates = Files.createDirectories(folder.resolve("updates"));
    final Path old = Files.writeString(updates.resolve("slyum-1.1.0-macos-aarch64.dmg"), "old");
    assertEquals(Optional.empty(), updater("1.1.0", null).check());
    assertFalse(Files.exists(old));
    Files.writeString(Files.createDirectories(updates.resolve("folder")).resolve("file"), "x");
    assertThrows(IOException.class, () -> updater("1.1.0", null).check());
  }

  /**
   * Any failure of the network, or a published file without the expected form, makes the check fail.
   */
  @Test
  @DisplayName("Update: the check fails without network or with unexpected files")
  void testCheckFailures() {
    final List<Executable> cases = new ArrayList<>();
    cases.add(network -> network.unreachable(SUMS));
    cases.add(network -> { });
    cases.add(network -> network.answer(SUMS, FakeHttpClient.Answer.ok("x".getBytes(StandardCharsets.UTF_8))));
    cases.add(network -> network.answer(SUMS, FakeHttpClient.Answer.ok(new byte[GitHubUpdater.MAX_TEXT + 1])));
    cases.add(network -> network.answer(SUMS, new FakeHttpClient.Answer(FakeHttpClient.OK, sums(CONTENT), null,
                                                                        true)));
    cases.add(network -> network.answer(SUMS, FakeHttpClient.Answer.ok(sums(CONTENT))));
    cases.add(network -> network.answer(SUMS, FakeHttpClient.Answer.ok(sums(CONTENT)))
                                .answer(FILES.resolve("release-notes.md"), FakeHttpClient.Answer.ok(CONTENT)));
    for (final Executable failure : cases) {
      final FakeHttpClient network = new FakeHttpClient();
      final GitHubUpdater updater = new GitHubUpdater(network, REPOSITORY, Version.parse("1.1.0"),
                                                      Target.MACOS_AARCH64, folder, MAX);
      failure.run(network);
      final UpdateException error = assertThrows(UpdateException.class, updater::check);
      assertEquals(UpdateError.UNAVAILABLE, error.getError());
    }
  }

  /**
   * Prepares a fake network for a failing check.
   */
  @FunctionalInterface
  private interface Executable {

    /**
     * Prepares the fake network.
     *
     * @param network the fake network.
     */
    void run(FakeHttpClient network);

  }

  /**
   * The installer is downloaded into the folder of the downloads, with its progress, and checked.
   *
   * @throws Exception if the download fails.
   */
  @Test
  @DisplayName("Update: the installer is downloaded with its progress and checked against its digest")
  void testDownload() throws Exception {
    published();
    final List<long[]> progress = new ArrayList<>();
    final Path installer = updater("1.1.0", Target.MACOS_AARCH64)
        .download(release(), (done, total) -> progress.add(new long[] {done, total}), () -> false);
    final long files;
    try (Stream<Path> listed = Files.list(installer.getParent())) {
      files = listed.count();
    }
    assertAll(
        () -> assertEquals(folder.resolve("updates").resolve(INSTALLER), installer),
        () -> assertArrayEquals(CONTENT, Files.readAllBytes(installer)),
        () -> assertArrayEquals(new long[] {CONTENT.length, CONTENT.length}, progress.getLast()),
        () -> assertEquals(1, files));
  }

  /**
   * Without a size announced, the progress has no total.
   *
   * @throws Exception if the download fails.
   */
  @Test
  @DisplayName("Update: the progress of a download without announced size has no total")
  void testUnknownSize() throws Exception {
    published().answer(FILES.resolve(INSTALLER), new FakeHttpClient.Answer(FakeHttpClient.OK, CONTENT, null, false));
    final List<Long> totals = new ArrayList<>();
    updater("1.1.0", Target.MACOS_AARCH64).download(release(), (done, total) -> totals.add(total), () -> false);
    assertEquals(List.of(-1L), totals);
  }

  /**
   * A download that fails, is too large, does not match its digest or is cancelled leaves no file.
   *
   * @throws Exception if the release is not found.
   */
  @Test
  @DisplayName("Update: a damaged, too large, broken or cancelled download leaves no file")
  void testDownloadFailures() throws Exception {
    published();
    final Release release = release();
    final GitHubUpdater updater = updater("1.1.0", Target.MACOS_AARCH64);
    final Updater.Progress none = (done, total) -> { };
    final byte[] large = new byte[(int) MAX + 1];
    final Map<UpdateError, FakeHttpClient.Answer> failures = Map.of(
        UpdateError.UNAVAILABLE, new FakeHttpClient.Answer(FakeHttpClient.OK, CONTENT, null, true));
    for (final Map.Entry<UpdateError, FakeHttpClient.Answer> failure : failures.entrySet()) {
      client.answer(release.installer(), failure.getValue());
      assertEquals(failure.getKey(), assertThrows(UpdateException.class,
                                                  () -> updater.download(release, none, () -> false)).getError());
    }
    final List<FakeHttpClient.Answer> damaged = List.of(
        FakeHttpClient.Answer.ok(large), new FakeHttpClient.Answer(FakeHttpClient.OK, large, null, false),
        FakeHttpClient.Answer.ok("another installer".getBytes(StandardCharsets.US_ASCII)));
    for (final FakeHttpClient.Answer answer : damaged) {
      client.answer(release.installer(), answer);
      assertEquals(UpdateError.DAMAGED, assertThrows(UpdateException.class,
                                                     () -> updater.download(release, none, () -> false)).getError());
    }
    client.answer(release.installer(), FakeHttpClient.Answer.ok(CONTENT));
    assertThrows(CancellationException.class, () -> updater.download(release, none, () -> true));
    client.answer(release.installer(), new FakeHttpClient.Answer(FakeHttpClient.NOT_FOUND, new byte[0], null, false));
    assertEquals(UpdateError.UNAVAILABLE, assertThrows(UpdateException.class,
                                                       () -> updater.download(release, none, () -> false)).getError());
    try (Stream<Path> files = Files.list(folder.resolve("updates"))) {
      assertEquals(0, files.count());
    }
  }

  /**
   * The repository must be reached through HTTPS.
   */
  @Test
  @DisplayName("Update: the releases are read through HTTPS only")
  void testHttps() {
    final URI insecure = URI.create("http://example.org/");
    final Version version = Version.parse("1.0.0");
    assertThrows(IllegalArgumentException.class,
                 () -> new GitHubUpdater(client, insecure, version, null, folder, MAX));
  }

  /**
   * The update of the running application uses its version and the public repository. The check itself is not run:
   * with the version of a release, it would reach GitHub, which a test must never do (see {@link #testUpToDate()} for a
   * development version).
   */
  @Test
  @DisplayName("Update: the update of the application uses its version and the public repository")
  void testOf() {
    final GitHubUpdater updater = GitHubUpdater.of(folder);
    assertAll(
        () -> assertEquals(Version.current(), updater.current()),
        () -> assertEquals("https", GitHubUpdater.REPOSITORY_URI.getScheme()));
  }

  /**
   * An unknown digest algorithm is a programming error.
   */
  @Test
  @DisplayName("An unknown digest algorithm is a programming error")
  void testDigest() {
    assertThrows(IllegalStateException.class, () -> GitHubUpdater.digest("NO-SUCH-ALGORITHM"));
  }

  /**
   * A file is accepted only when a digest is published and equal to the one computed.
   */
  @Test
  @DisplayName("Update: a file is accepted only when its digest is published and equal")
  void testSameDigest() {
    assertAll(
        () -> assertTrue(GitHubUpdater.sameDigest("ab12", "ab12")),
        () -> assertFalse(GitHubUpdater.sameDigest("ab12", "cd34")),
        () -> assertFalse(GitHubUpdater.sameDigest("ab12", null)));
  }

  /**
   * The requests have a time-out.
   *
   * @throws Exception if the check fails.
   */
  @Test
  @DisplayName("Update: every request has a time-out")
  void testTimeout() throws Exception {
    published();
    updater("1.1.0", Target.MACOS_AARCH64).download(release(), (done, total) -> { }, () -> false);
    assertTrue(client.requests().stream().map(HttpRequest::timeout).allMatch(Optional::isPresent));
  }

}
