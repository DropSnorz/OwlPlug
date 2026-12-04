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

package com.owlplug.explore.tasks;

import com.owlplug.core.tasks.AbstractDownloadTask;
import com.owlplug.core.tasks.TaskException;
import com.owlplug.explore.model.PackageBundle;
import com.owlplug.explore.model.RemotePackage;
import com.owlplug.explore.model.RemoteSource;
import com.owlplug.explore.model.SourceType;
import com.owlplug.explore.model.mappers.oas.OASFile;
import com.owlplug.explore.services.ExploreService;
import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Base task for downloading a {@link PackageBundle} file: resolves lazily provided download
 * details, then streams and verifies the file through {@link AbstractDownloadTask}.
 */
public abstract class AbstractBundleDownloadTask extends AbstractDownloadTask {

  private final Logger log = LoggerFactory.getLogger(this.getClass());

  protected final PackageBundle bundle;
  protected final ExploreService exploreService;

  protected AbstractBundleDownloadTask(PackageBundle bundle, ExploreService exploreService) {
    this.bundle = bundle;
    this.exploreService = exploreService;
  }

  /**
   * Resolves a bundle's download details from the OAS registry detail endpoint when they were
   * not provided by the bulk registry sync. No-op for bundles that already have a download url,
   * or that don't originate from an OAS_REGISTRY source.
   */
  protected void resolveMissingFileDetails() throws TaskException {

    if (bundle.getDownloadUrl() != null && !bundle.getDownloadUrl().isBlank()) {
      return;
    }

    RemotePackage remotePackage = bundle.getRemotePackage();
    RemoteSource remoteSource = remotePackage.getRemoteSource();
    if (remoteSource == null || remoteSource.getType() != SourceType.OAS_REGISTRY) {
      return;
    }

    this.updateMessage(getMessagePrefix() + " - Fetching download details...");
    OASFile file = exploreService.fetchOASFile(remoteSource, remotePackage, bundle);

    if (file == null || file.getUrl() == null) {
      String errorMessage = "An error occurred during plugin installation: "
          + "Can't retrieve download details from registry";
      this.updateMessage(errorMessage);
      log.error(errorMessage);
      throw new TaskException(errorMessage);
    }

    bundle.setDownloadUrl(file.getUrl());
    bundle.setDownloadSha256(file.getSha256());
  }

  /**
   * Downloads the bundle file to the given output file, reporting progress from 0 to 100 on
   * top of the currently committed progress.
   *
   * @param outputFile file to write, parent directories are created if needed
   * @return the output file
   * @throws TaskException if the file can't be downloaded or written
   */
  protected Path download(Path outputFile) throws TaskException {
    return download(bundle.getDownloadUrl(), outputFile);
  }
}
