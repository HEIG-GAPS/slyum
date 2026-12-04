package ch.heig.sipa.slyum.update;

import java.util.Arrays;
import java.util.Comparator;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A version of the application, in the form {@code major.minor.patch} of semantic versioning, with an optional
 * qualifier: the version of {@code pom.xml}, of the installers and of the tags {@code slyum-X.Y.Z} of the releases.
 *
 * <p>Three kinds of versions (AGENTS.md, 7):</p>
 * <ul>
 *   <li>a <i>release</i>, without qualifier (e.g. {@code 6.0.0});</li>
 *   <li>a <i>pre-release</i>, with the qualifier {@code alpha.N}, {@code beta.N} or {@code rc.N} (e.g.
 *       {@code 6.0.0-beta.2}), published as a pre-release of GitHub: it looks for the newer releases and
 *       pre-releases;</li>
 *   <li>a <i>development</i> version, with any other qualifier (e.g. {@code 6.0.0-SNAPSHOT}), built from the sources
 *       and not installed by an installer: it never looks for an update.</li>
 * </ul>
 *
 * <p>The versions are ordered by major, minor, then patch number; for the same numbers, a development version comes
 * first, then the alpha, beta and release candidate pre-releases, ordered by their number, then the release (as the
 * precedence of semantic versioning).</p>
 *
 * <p>Immutable, safe for concurrent use.</p>
 *
 * @param major the major number, not negative.
 * @param minor the minor number, not negative.
 * @param patch the patch number, not negative.
 * @param qualifier the qualifier, without its leading hyphen, empty for a release.
 */
public record Version(int major, int minor, int patch, String qualifier) implements Comparable<Version> {

  // *******************************************************************************************************************
  // Constants
  // *******************************************************************************************************************

  /** The start of a version: an optional prefix of a tag ({@code slyum-} or {@code v}) and three numbers; an optional
   *  qualifier may follow, after a dash. */
  private static final Pattern NUMBERS = Pattern.compile(
      "(?:slyum-|v)?(?<major>\\d{1,9})\\.(?<minor>\\d{1,9})\\.(?<patch>\\d{1,9})");
  /**
   * The form of a qualifier: ASCII letters and digits, dots and dashes, as the identifiers of a semantic version; the
   * ranges are ASCII on purpose, a Unicode class would accept other letters and digits.
   */
  @SuppressWarnings("java:S5867")
  private static final Pattern QUALIFIER_FORM = Pattern.compile("[0-9A-Za-z.-]+");
  /** The separator of the qualifier. */
  private static final char DASH = '-';
  /** The form of the qualifier of a pre-release: its stage, then its number. */
  private static final Pattern PRERELEASE = Pattern.compile("(?<stage>alpha|beta|rc)\\.(?<number>\\d{1,9})");
  /** The stages of the pre-releases, in their order. */
  private static final String[] STAGES = {"alpha", "beta", "rc"};
  /** The rank of a release among the versions of the same numbers: after every pre-release. */
  private static final int RELEASE = 4;
  /** The resource holding the version of the application, written by Maven from {@code pom.xml}. */
  private static final String RESOURCE = "ch.heig.sipa.slyum.update.version";
  /** The order of the versions: numbers, then development, pre-releases and release. */
  private static final Comparator<Version> ORDER = Comparator.comparingInt(Version::major)
                                                             .thenComparingInt(Version::minor)
                                                             .thenComparingInt(Version::patch)
                                                             .thenComparingInt(Version::rank)
                                                             .thenComparingInt(Version::prereleaseNumber);

  // *******************************************************************************************************************
  // Construction & Initialization
  // *******************************************************************************************************************

  /**
   * Checks the version.
   *
   * @param major the major number.
   * @param minor the minor number.
   * @param patch the patch number.
   * @param qualifier the qualifier, empty for a release.
   *
   * @throws IllegalArgumentException if a number is negative.
   * @throws NullPointerException if the qualifier is {@code null}.
   */
  public Version {
    if (major < 0 || minor < 0 || patch < 0) {
      throw new IllegalArgumentException("A version number cannot be negative.");
    }
    Objects.requireNonNull(qualifier, "qualifier");
  }

  /**
   * Reads a version, e.g. {@code 6.0.0}, {@code slyum-6.0.0} (a tag), {@code v4.0.0} (an old tag),
   * {@code 6.0.0-alpha.1} (a pre-release) or {@code 6.0.0-SNAPSHOT}.
   *
   * @param text the version.
   *
   * @return the version.
   *
   * @throws IllegalArgumentException if the text is not a version.
   */
  public static Version parse(final String text) {
    final Matcher matcher = NUMBERS.matcher(text);
    if (!matcher.lookingAt()) {
      throw new IllegalArgumentException("Not a version: " + text);
    }
    return new Version(Integer.parseInt(matcher.group("major")), Integer.parseInt(matcher.group("minor")),
                       Integer.parseInt(matcher.group("patch")), qualifier(text, matcher.end()));
  }

  /**
   * Reads the qualifier that follows the numbers of a version: nothing, or a dash then a {@link #QUALIFIER_FORM}.
   *
   * @param text the version.
   * @param end the index of the end of the numbers in the text.
   *
   * @return the qualifier, empty if the text ends with the numbers.
   *
   * @throws IllegalArgumentException if the rest of the text is not a qualifier.
   */
  private static String qualifier(final String text, final int end) {
    if (end == text.length()) {
      return "";
    }
    final String qualifier = text.substring(end + 1);
    if (text.charAt(end) != DASH || !QUALIFIER_FORM.matcher(qualifier).matches()) {
      throw new IllegalArgumentException("Not a version: " + text);
    }
    return qualifier;
  }

  /**
   * Returns the version of the running application, written into its resources by Maven from {@code pom.xml}.
   *
   * @return the version of the application.
   */
  public static Version current() {
    return parse(ResourceBundle.getBundle(RESOURCE).getString("version"));
  }

  // *******************************************************************************************************************
  // Getters & Setters
  // *******************************************************************************************************************

  /**
   * Tells whether this version is a pre-release: {@code alpha.N}, {@code beta.N} or {@code rc.N}.
   *
   * @return {@code true} for a pre-release.
   */
  public boolean prerelease() {
    return PRERELEASE.matcher(qualifier).matches();
  }

  /**
   * Tells whether this version is a development version: a qualifier that is not the one of a pre-release.
   *
   * @return {@code true} for a development version, which never looks for an update.
   */
  public boolean development() {
    return !qualifier.isEmpty() && !prerelease();
  }

  // *******************************************************************************************************************
  // Methods
  // *******************************************************************************************************************

  /**
   * Compares two versions: by major, minor, then patch number; then development, pre-releases and release.
   *
   * @param other the other version.
   *
   * @return a negative number, zero or a positive number if this version is older, the same or newer.
   */
  @Override
  public int compareTo(final Version other) {
    return ORDER.compare(this, other);
  }

  /**
   * Tells whether this version is newer than another one.
   *
   * @param other the other version.
   *
   * @return {@code true} if this version comes after the other one.
   */
  public boolean isNewerThan(final Version other) {
    return compareTo(other) > 0;
  }

  /**
   * Returns the rank of this version among the versions of the same numbers.
   *
   * @return 0 for a development version, 1 to 3 for an alpha, beta and release candidate, 4 ({@link #RELEASE}) for a
   *     release.
   */
  private int rank() {
    if (qualifier.isEmpty()) {
      return RELEASE;
    }
    final Matcher matcher = PRERELEASE.matcher(qualifier);
    if (!matcher.matches()) {
      return 0;
    }
    return Arrays.asList(STAGES).indexOf(matcher.group("stage")) + 1;
  }

  /**
   * Returns the number of a pre-release.
   *
   * @return the number after the stage, 0 for a release or a development version.
   */
  private int prereleaseNumber() {
    final Matcher matcher = PRERELEASE.matcher(qualifier);
    return matcher.matches() ? Integer.parseInt(matcher.group("number")) : 0;
  }

  /**
   * Returns the version as shown to the user and in the names of the installers and of the tags.
   *
   * @return the version, e.g. {@code 1.2.0} or {@code 1.2.0-beta.1}, with its qualifier.
   */
  @Override
  public String toString() {
    return major + "." + minor + "." + patch + (qualifier.isEmpty() ? "" : (DASH + qualifier));
  }

}
