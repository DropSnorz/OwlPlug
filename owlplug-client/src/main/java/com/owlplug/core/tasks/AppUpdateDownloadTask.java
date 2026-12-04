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

package com.owlplug.core.tasks;

import com.owlplug.core.components.ApplicationDefaults;
import com.owlplug.core.model.AppRelease;
import com.owlplug.core.model.AppRelease.ReleaseAsset;
import com.owlplug.core.utils.FileUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.Date;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Downloads an OwlPlug release installer and verifies it against the SHA-256 digest published
 * by GitHub. The installer is executed by the operating system, so a mismatching file is always
 * rejected.
 */
public class AppUpdateDownloadTask extends AbstractDownloadTask {

  private static final String FALLBACK_FILE_NAME = "OwlPlug-installer.bin";

  private final Logger log = LoggerFactory.getLogger(this.getClass());

  private final AppRelease release;
  private final Path downloadDirectory;
  private Path installerFile;

  /**
   * Creates a new update download task.
   *
   * @param release           release to download, must have an installer
   * @param downloadDirectory empty directory dedicated to this download
   */
  public AppUpdateDownloadTask(AppRelease release, Path downloadDirectory) {
    this.release = release;
    this.downloadDirectory = downloadDirectory;
    setName("Download OwlPlug " + release.version());
    setMaxProgress(110);
  }

  /**
   * Creates a dedicated download directory for an update, under the OwlPlug temp directory.
   */
  public static Path createDownloadDirectoryPath() {
    String timestamp = new SimpleDateFormat("ddMMyyHHmmssSSS").format(new Date());
    return Path.of(ApplicationDefaults.getTempDownloadDirectory(), "updates", timestamp);
  }

  @Override
  protected String getMessagePrefix() {
    return "Downloading OwlPlug " + release.version();
  }

  @Override
  protected TaskResult start() throws Exception {
    ReleaseAsset asset = release.installer();
    try {
      if (asset == null || asset.sha256() == null || asset.sha256().isBlank()) {
        fail("This release does not provide a verifiable installer for your system.");
      }

      this.updateMessage(getMessagePrefix() + " - Downloading files...");
      String fileName = FileUtils.fileNameFromUrl(asset.downloadUrl(), FALLBACK_FILE_NAME);
      Path file = download(asset.downloadUrl(), downloadDirectory.resolve(fileName));
      this.commitProgress(100);

      this.updateMessage(getMessagePrefix() + " - Verifying file integrity...");
      if (!verifyHash(file, asset.sha256())) {
        fail("The downloaded installer is corrupted or has been tampered with "
            + "(SHA-256 checksum mismatch).");
      }
      this.commitProgress(10);

      installerFile = file;
      this.updateMessage("OwlPlug " + release.version() + " downloaded and verified");
      return completed();

    } catch (TaskException e) {
      cleanup();
      throw e;
    } catch (Exception e) {
      // Includes interruptions caused by a task cancellation
      cleanup();
      if (isCancelled()) {
        throw e;
      }
      this.updateMessage(getMessagePrefix() + " - Failed: " + e.getMessage());
      throw new TaskException("An error occurred while downloading the update", e);
    }
  }

  private void fail(String message) throws TaskException {
    this.updateMessage(getMessagePrefix() + " - " + message);
    log.error(message);
    this.updateProgress(1, 1);
    throw new TaskException(message);
  }

  /**
   * Deletes the download directory and its content.
   */
  public void cleanup() {
    try {
      if (Files.exists(downloadDirectory)) {
        FileUtils.deleteDirectory(downloadDirectory);
      }
    } catch (IOException e) {
      // The OS may still lock the installer while it runs, the temp directory is cleared later.
      log.warn("Update download directory {} can't be deleted: {}", downloadDirectory, e.getMessage());
    }
  }

  public Path getInstallerFile() {
    return installerFile;
  }

  public AppRelease getRelease() {
    return release;
  }
}
