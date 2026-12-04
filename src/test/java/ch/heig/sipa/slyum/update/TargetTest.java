package ch.heig.sipa.slyum.update;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests of {@link Target}: platform of a system, names of the installers.
 */
final class TargetTest {

  /**
   * Each system with a published installer has its platform; the others have none.
   */
  @Test
  @DisplayName("Without installer, the platform comes from the name of the system and its architecture")
  void testOf() {
    assertAll(
        () -> assertEquals(Optional.of(Target.MACOS_AARCH64), Target.of(null, "Mac OS X", "aarch64")),
        () -> assertEquals(Optional.of(Target.MACOS_X64), Target.of(null, "Mac OS X", "x86_64")),
        () -> assertEquals(Optional.of(Target.WINDOWS_X64), Target.of(null, "Windows 11", "amd64")),
        () -> assertEquals(Optional.of(Target.WINDOWS_AARCH64), Target.of(null, "Windows 11", "arm64")),
        () -> assertEquals(Optional.of(Target.LINUX_X64_DEB), Target.of(null, "Linux", "amd64")),
        () -> assertEquals(Optional.of(Target.LINUX_AARCH64_DEB), Target.of(null, "Linux", "aarch64")),
        () -> assertEquals(Optional.empty(), Target.of(null, "Windows 11", "x86")),
        () -> assertEquals(Optional.empty(), Target.of(null, "FreeBSD", "amd64")));
  }

  /**
   * The platform named by the installer wins over the system, so that an RPM installation gets an RPM package.
   */
  @Test
  @DisplayName("The platform named by the installer gives the kind of package")
  void testInstalled() {
    assertAll(
        () -> assertEquals(Optional.of(Target.LINUX_X64_RPM), Target.of("linux-x64-rpm", "Linux", "amd64")),
        () -> assertEquals(Optional.of(Target.LINUX_AARCH64_RPM), Target.of("linux-aarch64-rpm", "Linux", "aarch64")),
        () -> assertEquals("linux-x64-rpm", Target.LINUX_X64_RPM.platform()),
        () -> assertEquals(Optional.empty(), Target.of("unknown", "Linux", "amd64")));
  }

  /**
   * The installers are named as the release workflow names them; the version is read back from the name.
   */
  @Test
  @DisplayName("The installer of a platform is named after the version and the platform")
  void testInstaller() {
    final Version version = Version.parse("1.2.0");
    assertAll(
        () -> assertEquals("slyum-1.2.0-macos-aarch64.dmg", Target.MACOS_AARCH64.installer(version)),
        () -> assertEquals("slyum-1.2.0-windows-x64.msi", Target.WINDOWS_X64.installer(version)),
        () -> assertEquals("slyum-1.2.0-linux-x64-deb.deb", Target.LINUX_X64_DEB.installer(version)),
        () -> assertEquals("slyum-1.2.0-linux-aarch64-rpm.rpm", Target.LINUX_AARCH64_RPM.installer(version)),
        () -> assertEquals(Optional.of(version), Target.MACOS_X64.versionOf("slyum-1.2.0-macos-x64.dmg")),
        () -> assertEquals("slyum-1.2.0-beta.1-macos-x64.dmg",
                           Target.MACOS_X64.installer(Version.parse("1.2.0-beta.1"))),
        () -> assertEquals(Optional.of(Version.parse("1.2.0-rc.3")),
                           Target.MACOS_X64.versionOf("slyum-1.2.0-rc.3-macos-x64.dmg")),
        () -> assertEquals(Optional.empty(), Target.MACOS_X64.versionOf("slyum-1.2.0-SNAPSHOT-macos-x64.dmg")),
        () -> assertEquals(Optional.empty(), Target.MACOS_X64.versionOf("slyum-1.2.0-macos-aarch64.dmg")),
        () -> assertEquals(Optional.empty(), Target.MACOS_X64.versionOf("slyum-1.2.0-macos-x64.dmgx")),
        () -> assertEquals(Optional.empty(), Target.MACOS_X64.versionOf("SHA256SUMS")));
  }

}
