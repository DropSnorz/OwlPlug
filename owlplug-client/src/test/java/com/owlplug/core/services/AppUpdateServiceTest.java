/* OwlPlug
 * Copyright (C) 2021 Arthur <dropsnorz@gmail.com>
 *
 * This file is part of OwlPlug.
 *
 * OwlPlug is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License version 3
 * as published by the Free Software Foundation.
 *
 * OwlPlug is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with OwlPlug.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.owlplug.core.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.owlplug.core.model.AppRelease.ReleaseAsset;
import com.owlplug.core.model.OperatingSystem;
import com.owlplug.core.model.RuntimePlatform;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

public class AppUpdateServiceTest {

  private static final String HASH = "a".repeat(64);

  private static final RuntimePlatform WIN_X64 = new RuntimePlatform("win-x64", OperatingSystem.WIN, "x64");
  private static final RuntimePlatform MAC_ARM64 = new RuntimePlatform("mac-arm64", OperatingSystem.MAC, "arm64");
  private static final RuntimePlatform MAC_X64 = new RuntimePlatform("mac-x64", OperatingSystem.MAC, "x64");
  private static final RuntimePlatform LINUX_X64 = new RuntimePlatform("linux-x64", OperatingSystem.LINUX, "x64");

  private static Map<String, Object> asset(String name, String digest) {
    Map<String, Object> asset = new HashMap<>();
    asset.put("name", name);
    asset.put("browser_download_url", "https://github.com/OwlPlug/releases/download/1.0.0/" + name);
    asset.put("size", 1234);
    asset.put("digest", digest);
    return asset;
  }

  private static List<Map<String, Object>> releaseAssets() {
    return List.of(
        asset("OwlPlug-1.0.0-win-x64.msi", "sha256:" + HASH),
        asset("OwlPlug-1.0.0-osx-x64.dmg", "sha256:" + "b".repeat(64)),
        asset("OwlPlug-1.0.0-osx-arm64.dmg", "sha256:" + "c".repeat(64)),
        asset("OwlPlug-1.0.0-linux-x64.deb", "sha256:" + HASH),
        asset("OwlPlug-1.0.0-linux-x64.AppImage", "sha256:" + HASH));
  }

  @Test
  public void testSelectWindowsInstaller() {
    ReleaseAsset asset = AppUpdateService.selectInstallerAsset(releaseAssets(), WIN_X64);
    assertNotNull(asset);
    assertEquals("OwlPlug-1.0.0-win-x64.msi", asset.name());
    assertEquals(HASH, asset.sha256());
    assertEquals(1234, asset.size());
  }

  @Test
  public void testSelectMacInstallerMatchingArchitecture() {
    assertEquals("OwlPlug-1.0.0-osx-arm64.dmg",
        AppUpdateService.selectInstallerAsset(releaseAssets(), MAC_ARM64).name());
    assertEquals("OwlPlug-1.0.0-osx-x64.dmg",
        AppUpdateService.selectInstallerAsset(releaseAssets(), MAC_X64).name());
  }

  @Test
  public void testLinuxHasNoInAppInstaller() {
    assertNull(AppUpdateService.selectInstallerAsset(releaseAssets(), LINUX_X64));
  }

  @Test
  public void testUnverifiableInstallerIsIgnored() {
    assertNull(AppUpdateService.selectInstallerAsset(
        List.of(asset("OwlPlug-1.0.0-win-x64.msi", null)), WIN_X64));
    assertNull(AppUpdateService.selectInstallerAsset(
        List.of(asset("OwlPlug-1.0.0-win-x64.msi", "md5:abc")), WIN_X64));
  }

  @Test
  public void testMissingAssetReturnsNull() {
    assertNull(AppUpdateService.selectInstallerAsset(List.of(), WIN_X64));
    assertNull(AppUpdateService.selectInstallerAsset(
        List.of(asset("OwlPlug-1.0.0-win-arm64.msi", "sha256:" + HASH)), WIN_X64));
  }

  @Test
  public void testParseSha256Digest() {
    assertEquals(HASH, AppUpdateService.parseSha256Digest("sha256:" + HASH));
    assertEquals(HASH, AppUpdateService.parseSha256Digest("SHA256:" + HASH.toUpperCase()));
    assertNull(AppUpdateService.parseSha256Digest(null));
    assertNull(AppUpdateService.parseSha256Digest(HASH));
    assertNull(AppUpdateService.parseSha256Digest("sha256:"));
    assertNull(AppUpdateService.parseSha256Digest("sha256:" + "z".repeat(64)));
  }
}
