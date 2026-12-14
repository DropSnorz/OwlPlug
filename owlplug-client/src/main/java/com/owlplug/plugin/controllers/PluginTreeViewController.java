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

package com.owlplug.plugin.controllers;

import com.owlplug.core.controllers.BaseController;
import com.owlplug.core.services.LabelService;
import com.owlplug.core.ui.FilterableTreeItem;
import com.owlplug.core.ui.PathTreeBuilder;
import com.owlplug.core.ui.TreeViewUtils;
import com.owlplug.plugin.components.PluginFilterState;
import com.owlplug.plugin.model.IPlugin;
import com.owlplug.plugin.model.Plugin;
import com.owlplug.plugin.model.PluginComponent;
import com.owlplug.plugin.model.PluginDirectory;
import com.owlplug.plugin.model.Symlink;
import com.owlplug.plugin.repositories.SymlinkRepository;
import com.owlplug.plugin.services.PluginService;
import com.owlplug.plugin.ui.PluginTreeCell;
import java.util.List;
import java.util.function.Predicate;
import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;

@Controller
public class PluginTreeViewController extends BaseController {

  @Autowired
  private PluginService pluginService;
  @Autowired
  private SymlinkRepository symlinkRepository;
  @Autowired
  private LabelService labelService;

  private final SimpleStringProperty search = new SimpleStringProperty();
  private final SimpleObjectProperty<Predicate<IPlugin>> filterPredicate = new SimpleObjectProperty<>();
  private final TreeView<Object> pluginTreeView;
  private final FilterableTreeItem<Object> treePluginNode;
  private final FilterableTreeItem<Object> treeFileRootNode;

  public PluginTreeViewController() {
    pluginTreeView = new TreeView<>();
    VBox.setVgrow(pluginTreeView, Priority.ALWAYS);
    treePluginNode = new FilterableTreeItem<>("(all)");
    treeFileRootNode = new FilterableTreeItem<>("(all)");

    pluginTreeView.setCellFactory(p -> new PluginTreeCell(getApplicationDefaults(), pluginService, labelService));

    pluginTreeView.setRoot(treePluginNode);

    treePluginNode.predicateProperty().bind(
        Bindings.createObjectBinding(() -> buildTreePredicate(search.getValue(), filterPredicate.get()),
            search, filterPredicate));

    treeFileRootNode.predicateProperty().bind(
        Bindings.createObjectBinding(() -> buildTreePredicate(search.getValue(), filterPredicate.get()),
            search, filterPredicate));

  }

  public SimpleStringProperty searchProperty() {
    return this.search;
  }

  public void bindFilterState(PluginFilterState filterState) {
    filterPredicate.bind(filterState.predicateProperty());
  }

  private Predicate<Object> buildTreePredicate(String searchVal, Predicate<IPlugin> fp) {
    boolean hasSearch = searchVal != null && !searchVal.isEmpty();
    if (!hasSearch && fp == null) {
      return null;
    }
    return item -> {
      if (item instanceof IPlugin plugin) {
        boolean searchMatch = !hasSearch
            || plugin.getName().toLowerCase().contains(searchVal.toLowerCase())
            || (plugin.getCategory() != null
                && plugin.getCategory().toLowerCase().contains(searchVal.toLowerCase()));
        return searchMatch && (fp == null || fp.test(plugin));
      } else {
        return !hasSearch || item.toString().toLowerCase().contains(searchVal.toLowerCase());
      }
    };
  }

  public TreeView<Object> getTreeView() {
    return pluginTreeView;
  }

  public void refresh() {
    pluginTreeView.refresh();
  }

  public void setDisplayMode(Display display) {
    if (Display.DirectoryTree.equals(display)) {
      pluginTreeView.setRoot(treeFileRootNode);
    } else if (Display.FlatTree.equals(display)) {
      pluginTreeView.setRoot(treePluginNode);
    }
  }

  public void setNodeManaged(boolean isManaged) {
    this.pluginTreeView.setManaged(isManaged);
    this.pluginTreeView.setVisible(isManaged);
  }

  public void setPlugins(Iterable<Plugin> plugins) {
    this.clearAndFillPluginTree(plugins);
  }

  /**
   * Refreshes displayed plugins in tree views.
   */
  private void clearAndFillPluginTree(Iterable<Plugin> plugins) {

    treePluginNode.getInternalChildren().clear();

    for (Plugin plugin : plugins) {
      FilterableTreeItem<Object> item = new FilterableTreeItem<>(plugin);
      treePluginNode.getInternalChildren().add(item);
      addComponentItems(plugin, item);
    }

    treePluginNode.setExpanded(true);

    treeFileRootNode.getInternalChildren().clear();
    treeFileRootNode.getInternalChildren().addAll(
        createDirectoryTreeBuilder().build(plugins, pluginService.getDirectoriesExplorationSet()));
    treeFileRootNode.setExpanded(true);

  }

  /**
   * Directory tree builder: symlinked directories are displayed as symlinks and never merged
   * with their parent or child directories. Symlinked roots are not displayed.
   */
  private PathTreeBuilder<Plugin> createDirectoryTreeBuilder() {
    return new PathTreeBuilder<Plugin>(Plugin::getPath, (name, path, plugins) -> {
      // Retrieve Symlink if exist
      // TODO: This can be refactored to prevent trailing slash removal
      Symlink symlink = symlinkRepository.findByPath(path.substring(0, path.length() - 1));
      if (symlink != null) {
        symlink.setPluginList(plugins);
        return symlink;
      }
      return new PluginDirectory(name, path, plugins);
    })
        .leafDecorator(this::addComponentItems)
        .mergeable(dir -> !(dir instanceof Symlink))
        .rootFilter(dir -> dir instanceof PluginDirectory)
        .rootInitializer(dir -> ((PluginDirectory) dir).setRootDirectory(true));
  }

  /**
   * Displays subcomponents as child items of shell plugins.
   */
  private void addComponentItems(Plugin plugin, FilterableTreeItem<Object> pluginItem) {
    if (plugin.getComponents().size() > 1) {
      for (PluginComponent component : plugin.getComponents()) {
        pluginItem.getInternalChildren().add(new FilterableTreeItem<>(component));
      }
    }
  }

  /**
   * Selects the tree row of the plugin with the given path. A previously selected component
   * resolves to its parent plugin.
   */
  public void selectByPath(String path) {
    TreeViewUtils.findItem(pluginTreeView.getRoot(),
            value -> value instanceof Plugin plugin && path.equals(plugin.getPath()))
        .ifPresent(item -> TreeViewUtils.selectAndScroll(pluginTreeView, item));
  }

  public void selectPluginById(long id) {
    TreeViewUtils.findItem(pluginTreeView.getRoot(),
            value -> value instanceof Plugin plugin && plugin.getId().equals(id))
        .ifPresent(item -> pluginTreeView.getSelectionModel().select(item));
  }

  /**
   * Selects the tree row for the given component id. Components only appear as
   * their own tree row when the parent plugin has more than one component
   * (shell plugins); otherwise the parent plugin row is selected instead.
   */
  public void selectComponentById(long id) {
    List<TreeItem<Object>> items = TreeViewUtils.getNestedChildren(pluginTreeView.getRoot());
    TreeItem<Object> fallback = null;

    for (TreeItem<Object> item : items) {
      if (item.getValue() instanceof PluginComponent treeComponent
              && treeComponent.getId().equals(id)) {
        pluginTreeView.getSelectionModel().select(item);
        return;
      }
      if (item.getValue() instanceof Plugin plugin
              && plugin.getComponents().stream().anyMatch(c -> c.getId().equals(id))) {
        fallback = item;
      }
    }

    if (fallback != null) {
      pluginTreeView.getSelectionModel().select(fallback);
    }
  }

  enum Display {
    DirectoryTree, FlatTree
  }

}
