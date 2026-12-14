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

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;

public final class TreeViewUtils {

  private TreeViewUtils() {
  }

  /**
   * Returns the given item and all its displayed descendants, depth first.
   */
  public static <T> List<TreeItem<T>> getNestedChildren(TreeItem<T> item) {
    List<TreeItem<T>> items = new ArrayList<>();
    if (item == null) {
      return items;
    }
    items.add(item);
    for (TreeItem<T> child : new ArrayList<>(item.getChildren())) {
      items.addAll(getNestedChildren(child));
    }
    return items;
  }

  /**
   * Returns the first displayed item, depth first, whose value matches the predicate.
   */
  public static <T> Optional<TreeItem<T>> findItem(TreeItem<T> root, Predicate<T> valuePredicate) {
    return getNestedChildren(root).stream()
        .filter(item -> valuePredicate.test(item.getValue()))
        .findFirst();
  }

  /**
   * Selects the item and scrolls to it.
   */
  public static <T> void selectAndScroll(TreeView<T> treeView, TreeItem<T> item) {
    treeView.getSelectionModel().select(item);
    treeView.scrollTo(treeView.getRow(item));
  }

}
