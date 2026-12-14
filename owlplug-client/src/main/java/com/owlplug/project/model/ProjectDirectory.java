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

package com.owlplug.project.model;

import com.owlplug.core.model.IDirectory;
import java.util.List;

/**
 * Directory node of the project directory tree. Not persisted.
 */
public class ProjectDirectory implements IDirectory {

  private final String name;
  private final String path;
  private final List<DawProject> projects;
  private String displayName;
  private boolean rootDirectory;

  public ProjectDirectory(String name, String path, List<DawProject> projects) {
    this.name = name;
    this.path = path;
    this.projects = projects;
  }

  @Override
  public String getName() {
    return name;
  }

  public String getPath() {
    return path;
  }

  /**
   * Projects located anywhere under this directory.
   */
  public List<DawProject> getProjects() {
    return projects;
  }

  @Override
  public String getDisplayName() {
    return displayName;
  }

  @Override
  public void setDisplayName(String displayName) {
    this.displayName = displayName;
  }

  public boolean isRootDirectory() {
    return rootDirectory;
  }

  public void setRootDirectory(boolean rootDirectory) {
    this.rootDirectory = rootDirectory;
  }

  @Override
  public boolean isStale() {
    return false;
  }

  @Override
  public String toString() {
    return displayName != null ? displayName : name;
  }

}
