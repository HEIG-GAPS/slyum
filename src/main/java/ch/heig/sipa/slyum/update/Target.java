package ch.heig.sipa.slyum.update;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The installers published with each release, one per platform and kind of package, and their names:
 * {@code slyum-<version>-<platform>.<extension>}, as {@code .github/workflows/release.yml} names them.
 *
 * <p>The installed application knows its target: the options of {@code jpackage} of each installer set the system
 * property {@value #PROPERTY} to the name of its platform (e.g. {@code linux-x64-rpm}), so that the update downloads
 * the same kind of package (a Linux system installed from a {@code .rpm} gets a {@code .rpm}). Without this property
 * (application run from the sources), the target is guessed from the system.</p>
 *
 * <p>Immutable, safe for concurrent use.</p>
 */
public enum Target {

  /** macOS on Apple Silicon: disk image. */
  MACOS_AARCH64("macos-aarch64", "dmg"),

  /** macOS on Intel: disk image. */
  MACOS_X64("macos-x64", "dmg"),

  /** Windows on x64: Windows Installer package. */
  WINDOWS_X64("windows-x64", "msi"),

  /** Windows on ARM: Windows Installer package. */
  WINDOWS_AARCH64("windows-aarch64", "msi"),

  /** Linux on x64: Debian package. */
  LINUX_X64_DEB("linux-x64-deb", "deb"),

  /** Linux on x64: RPM package. */
  LINUX_X64_RPM("linux-x64-rpm", "rpm"),

  /** Linux on ARM: Debian package. */
  LINUX_AARCH64_DEB("linux-aarch64-deb", "deb"),

  /** Linux on ARM: RPM package. */
  LINUX_AARCH64_RPM("linux-aarch64-rpm", "rpm");

  // *******************************************************************************************************************
  // Constants
  // *******************************************************************************************************************

  /** The system property set by the installer to the name of its platform. */
  public static final String PROPERTY = "ch.heig.sipa.slyum.target";
  /** The prefix of the names of the installers. */
  private static final String PREFIX = "slyum-";
  /** The version in the name of an installer, group 1: a release, or a pre-release ({@code alpha.N}, {@code beta.N},
   *  {@code rc.N}); a constant, read by the constructor of the platforms. */
  private static final String VERSION = "(\\d{1,9}\\.\\d{1,9}\\.\\d{1,9}(?:-(?:alpha|beta|rc)\\.\\d{1,9})?)";
  /** The kind of package guessed on Linux when the installer does not tell it. */
  private static final String DEFAULT_LINUX_PACKAGE = "deb";

  // *******************************************************************************************************************
  // Attributes
  // *******************************************************************************************************************

  /** The platform in the name of the installer, e.g. {@code macos-aarch64}. */
  private final String platform;
  /** The extension of the installer, without dot. */
  private final String extension;
  /** The names of the installers of this platform; the group 1 is the version. */
  private final Pattern names;

  // *******************************************************************************************************************
  // Construction & Initialization
  // *******************************************************************************************************************

  /**
   * Creates a platform.
   *
   * @param platform the platform in the name of the installer.
   * @param extension the extension of the installer, without dot.
   */
  Target(final String platform, final String extension) {
    this.platform = platform;
    this.extension = extension;
    this.names = Pattern.compile(Pattern.quote(PREFIX) + VERSION + "-" + Pattern.quote(platform) + "\\."
                                 + Pattern.quote(extension));
  }

  /**
   * Returns the target of the running application: the one named by its installer (system property
   * {@value #PROPERTY}), or else the one guessed from the system.
   *
   * @param installed the value of the system property {@value #PROPERTY}, or {@code null} if it is not set.
   * @param osName the name of the operating system, e.g. {@code Mac OS X}, {@code Windows 11}, {@code Linux}.
   * @param osArch the architecture, e.g. {@code aarch64}, {@code x86_64} or {@code amd64}.
   *
   * @return the target, or nothing if no installer is published for this system.
   */
  public static Optional<Target> of(final String installed, final String osName, final String osArch) {
    if (installed != null) {
      return named(installed);
    }
    final String system = system(osName.toLowerCase(Locale.ROOT));
    final String suffix = "linux".equals(system) ? ("-" + DEFAULT_LINUX_PACKAGE) : "";
    return named(system + "-" + cpu(osArch.toLowerCase(Locale.ROOT)) + suffix);
  }

  /**
   * Returns the target of a platform name.
   *
   * @param name the name of the platform, e.g. {@code linux-x64-rpm}.
   *
   * @return the target, or nothing if no installer has this name.
   */
  private static Optional<Target> named(final String name) {
    return Arrays.stream(values()).filter(target -> target.platform.equals(name)).findFirst();
  }

  /**
   * Returns the system in the name of an installer.
   *
   * @param osName the name of the operating system, in lower case.
   *
   * @return {@code macos}, {@code windows}, {@code linux}, or the name itself for another system.
   */
  private static String system(final String osName) {
    if (osName.startsWith("mac")) {
      return "macos";
    }
    if (osName.startsWith("windows")) {
      return "windows";
    }
    return osName;
  }

  /**
   * Returns the processor in the name of an installer.
   *
   * @param osArch the architecture, in lower case.
   *
   * @return {@code x64} for the 64-bit Intel and AMD processors, {@code aarch64} for the 64-bit ARM processors, the
   *         architecture itself otherwise.
   */
  private static String cpu(final String osArch) {
    if ("amd64".equals(osArch) || "x86_64".equals(osArch)) {
      return "x64";
    }
    return "arm64".equals(osArch) ? "aarch64" : osArch;
  }

  // *******************************************************************************************************************
  // Methods
  // *******************************************************************************************************************

  /**
   * Returns the name of the platform, as set by its installer in the system property {@value #PROPERTY}.
   *
   * @return the name, e.g. {@code linux-x64-rpm}.
   */
  public String platform() {
    return platform;
  }

  /**
   * Returns the name of the installer of a version for this platform.
   *
   * @param version the version.
   *
   * @return the name, e.g. {@code slyum-6.0.0-macos-aarch64.dmg} or {@code slyum-6.0.0-beta.1-macos-aarch64.dmg}.
   */
  public String installer(final Version version) {
    return PREFIX + version + "-" + platform + "." + extension;
  }

  /**
   * Reads the version of a file name, if it is the name of an installer of this platform.
   *
   * @param fileName the name of a file published with a release.
   *
   * @return the version of the installer, or nothing if the file is not an installer of this platform.
   */
  public Optional<Version> versionOf(final String fileName) {
    final Matcher matcher = names.matcher(fileName);
    return matcher.matches() ? Optional.of(Version.parse(matcher.group(1))) : Optional.empty();
  }

}
