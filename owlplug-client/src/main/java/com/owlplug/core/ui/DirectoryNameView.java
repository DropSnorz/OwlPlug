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

package com.owlplug.core.ui;

import com.owlplug.core.model.IDirectory;
import java.util.regex.Pattern;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

/**
 * Directory name for directory trees. Merged parent directories
 * (see {@link PathTreeBuilder}) are displayed as a dimmed prefix.
 */
public class DirectoryNameView extends TextFlow {

  public DirectoryNameView(IDirectory dir) {
    Text directoryName;

    if (dir.getDisplayName() != null && !dir.getName().equals(dir.getDisplayName())) {
      String preText = dir.getDisplayName().replaceAll("/" + Pattern.quote(dir.getName()) + "$", "");
      Text pre = new Text(preText);
      pre.getStyleClass().add("text-disabled");
      getChildren().add(pre);
      directoryName = new Text("/" + dir.getName());
    } else {
      directoryName = new Text(dir.getName());
    }

    if (dir.isStale()) {
      directoryName.getStyleClass().add("text-danger");
      directoryName.setText(dir.getName() + " (Stale)");
    }

    getChildren().add(directoryName);
  }

}
