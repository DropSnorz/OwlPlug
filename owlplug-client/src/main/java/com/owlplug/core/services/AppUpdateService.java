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

import com.owlplug.core.model.AppRelease;
import com.owlplug.core.model.AppRelease.ReleaseAsset;
import com.owlplug.core.model.OperatingSystem;
import com.owlplug.core.model.RuntimePlatform;
import com.vdurmont.semver4j.Semver;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Service
public class AppUpdateService extends BaseService {

  private static final String SHA256_DIGEST_PREFIX = "sha256:";

  private final Logger log = LoggerFactory.getLogger(this.getClass());

  /**
   * Returns application update status based on the latest OwlPlug GitHub release.
   * @return true if app is up-to-date, false otherwise
   */
  public boolean isUpToDate() {
    return getAvailableUpdate() == null;
  }

  /**
   * Checks the latest OwlPlug GitHub release and returns it if it is newer than the running
   * version.
   * @return the latest release, or null if the app is up-to-date or the check failed
   */
  public AppRelease getAvailableUpdate() {

    Map<String, Object> release = getLatestRelease();
    if (release == null || !(release.get("tag_name") instanceof String lastVersion)) {
      return null;
    }

    log.debug("Last app version retrieved: {}", lastVersion);
    Semver lastSemver = new Semver(lastVersion);
    Semver currentSemver = new Semver(this.getApplicationDefaults().getVersion());
    if (!lastSemver.isGreaterThan(currentSemver)) {
      return null;
    }

    List<?> assets = release.get("assets") instanceof List<?> list ? list : List.of();
    ReleaseAsset installer = selectInstallerAsset(assets, this.getApplicationDefaults().getRuntimePlatform());
    String htmlUrl = release.get("html_url") instanceof String url ? url : null;
    return new AppRelease(lastVersion, htmlUrl, installer);
  }

  /**
   * Selects the release installer OwlPlug can download and run on the given platform. Linux is
   * not supported since OwlPlug can't tell whether it was installed from a .deb or an AppImage.
   * Assets without a GitHub SHA-256 digest are ignored, since the installer can't be verified.
   *
   * @param assets   GitHub release "assets" array
   * @param platform current runtime platform
   * @return the matching installer, or null if the update must be downloaded manually
   */
  static ReleaseAsset selectInstallerAsset(List<?> assets, RuntimePlatform platform) {
    // Suffixes follow the asset names produced by the release workflow (.github/workflows/main.yml),
    // which use "osx" where runtime platforms use "mac".
    String suffix;
    if (platform.getOperatingSystem() == OperatingSystem.WIN) {
      suffix = "-win-" + platform.getArch() + ".msi";
    } else if (platform.getOperatingSystem() == OperatingSystem.MAC) {
      suffix = "-osx-" + platform.getArch() + ".dmg";
    } else {
      return null;
    }

    for (Object item : assets) {
      if (!(item instanceof Map<?, ?> asset)
          || !(asset.get("name") instanceof String name)
          || !name.toLowerCase(Locale.ROOT).endsWith(suffix)) {
        continue;
      }
      String sha256 = parseSha256Digest(asset.get("digest"));
      if (sha256 == null || !(asset.get("browser_download_url") instanceof String url)) {
        return null;
      }
      long size = asset.get("size") instanceof Number number ? number.longValue() : 0;
      return new ReleaseAsset(name, url, size, sha256);
    }
    return null;
  }

  /**
   * Parses a GitHub asset digest ("sha256:&lt;hex&gt;").
   * @return the lowercase hexadecimal digest, or null if absent or not a SHA-256 digest
   */
  static String parseSha256Digest(Object digest) {
    if (!(digest instanceof String value)
        || !value.toLowerCase(Locale.ROOT).startsWith(SHA256_DIGEST_PREFIX)) {
      return null;
    }
    String hex = value.substring(SHA256_DIGEST_PREFIX.length()).toLowerCase(Locale.ROOT);
    return hex.matches("[0-9a-f]{64}") ? hex : null;
  }

  @SuppressWarnings("unchecked")
  private Map<String, Object> getLatestRelease() {
    RestTemplate restTemplate = new RestTemplate();
    restTemplate.getInterceptors().add((request, body, execution) -> {
      request.getHeaders().add("User-Agent", "OwlPlug/App");
      request.getHeaders().add("Accept", "application/vnd.github+json");
      return execution.execute(request, body);
    });
    String url = this.getApplicationDefaults().getLatestUrl();

    try {
      // Map GitHub JSON to a simple Map, so we can extract "tag_name" and "assets"
      return restTemplate.getForObject(url, Map.class);
    } catch (RestClientException e) {
      log.error("Error retrieving latest GitHub release version", e);
    }
    return null;
  }
 
}

