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

package com.owlplug.core.model;

/**
 * An OwlPlug release published on GitHub.
 *
 * @param version   release version, from the release tag
 * @param htmlUrl   release page url, or null
 * @param installer installer matching the current platform that OwlPlug can download and
 *                  verify, or null when the update must be downloaded manually
 */
public record AppRelease(String version, String htmlUrl, ReleaseAsset installer) {

  /**
   * A release file.
   *
   * @param name        file name
   * @param downloadUrl direct download url
   * @param size        file size in bytes, 0 if unknown
   * @param sha256      lowercase hexadecimal SHA-256 digest
   */
  public record ReleaseAsset(String name, String downloadUrl, long size, String sha256) {
  }
}
