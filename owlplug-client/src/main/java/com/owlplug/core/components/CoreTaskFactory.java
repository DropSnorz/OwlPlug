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

package com.owlplug.core.components;

import com.owlplug.core.model.AppRelease;
import com.owlplug.core.tasks.AppUpdateDownloadTask;
import com.owlplug.core.tasks.TaskExecutionContext;
import org.springframework.stereotype.Component;

@Component
public class CoreTaskFactory extends BaseTaskFactory {

  /**
   * Creates a task to download and verify an OwlPlug release installer. The installer is not
   * executed, see {@link AppUpdateDownloadTask}.
   * @param release - release to download
   * @return task execution context
   */
  public TaskExecutionContext createAppUpdateDownloadTask(AppRelease release) {
    return create(new AppUpdateDownloadTask(release, AppUpdateDownloadTask.createDownloadDirectoryPath()));
  }

}
