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

package com.owlplug.project.controllers;

import com.owlplug.core.controllers.BaseController;
import com.owlplug.core.services.LabelService;
import com.owlplug.core.ui.FilterableTreeItem;
import com.owlplug.core.ui.PathTreeBuilder;
import com.owlplug.core.ui.TreeViewUtils;
import com.owlplug.project.components.ProjectFilterState;
import com.owlplug.project.model.DawProject;
import com.owlplug.project.model.ProjectDirectory;
import com.owlplug.project.services.ProjectService;
import com.owlplug.project.ui.ProjectTreeCell;
import java.util.Optional;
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
public class ProjectTreeViewController extends BaseController {

  @Autowired
  private ProjectService projectService;
  @Autowired
  private LabelService labelService;

  private final SimpleStringProperty search = new SimpleStringProperty();
  private final SimpleObjectProperty<Predicate<DawProject>> filterPredicate = new SimpleObjectProperty<>();
  private final TreeView<Object> projectTreeView;
  private final FilterableTreeItem<Object> treeProjectNode;
  private final FilterableTreeItem<Object> treeFileRootNode;

  public ProjectTreeViewController() {
    projectTreeView = new TreeView<>();
    VBox.setVgrow(projectTreeView, Priority.ALWAYS);
    treeProjectNode = new FilterableTreeItem<>("(all)");
    treeFileRootNode = new FilterableTreeItem<>("(all)");

    projectTreeView.setCellFactory(p -> new ProjectTreeCell(getApplicationDefaults(), labelService));
    projectTreeView.setRoot(treeProjectNode);

    treeProjectNode.predicateProperty().bind(
        Bindings.createObjectBinding(() -> buildTreePredicate(search.getValue(), filterPredicate.get()),
            search, filterPredicate));
    treeFileRootNode.predicateProperty().bind(
        Bindings.createObjectBinding(() -> buildTreePredicate(search.getValue(), filterPredicate.get()),
            search, filterPredicate));
  }

  public SimpleStringProperty searchProperty() {
    return search;
  }

  public void bindFilterState(ProjectFilterState filterState) {
    filterPredicate.bind(filterState.predicateProperty());
  }

  private Predicate<Object> buildTreePredicate(String searchVal, Predicate<DawProject> fp) {
    boolean hasSearch = searchVal != null && !searchVal.isEmpty();
    if (!hasSearch && fp == null) {
      return null;
    }
    return item -> {
      if (item instanceof DawProject project) {
        boolean searchMatch = !hasSearch
            || project.getName().toLowerCase().contains(searchVal.toLowerCase());
        return searchMatch && (fp == null || fp.test(project));
      } else {
        return !hasSearch || item.toString().toLowerCase().contains(searchVal.toLowerCase());
      }
    };
  }

  public TreeView<Object> getTreeView() {
    return projectTreeView;
  }

  public void refresh() {
    projectTreeView.refresh();
  }

  public void setDisplayMode(Display display) {
    if (Display.DirectoryTree.equals(display)) {
      projectTreeView.setRoot(treeFileRootNode);
    } else {
      projectTreeView.setRoot(treeProjectNode);
    }
  }

  public void setNodeManaged(boolean isManaged) {
    projectTreeView.setManaged(isManaged);
    projectTreeView.setVisible(isManaged);
  }

  public void setProjects(Iterable<DawProject> projects) {
    treeProjectNode.getInternalChildren().clear();
    for (DawProject project : projects) {
      treeProjectNode.getInternalChildren().add(new FilterableTreeItem<>(project));
    }
    treeProjectNode.setExpanded(true);

    PathTreeBuilder<DawProject> builder = new PathTreeBuilder<DawProject>(DawProject::getPath, ProjectDirectory::new)
        .rootInitializer(dir -> ((ProjectDirectory) dir).setRootDirectory(true));
    treeFileRootNode.getInternalChildren().clear();
    treeFileRootNode.getInternalChildren().addAll(builder.build(projects, projectService.getProjectDirectories()));
    treeFileRootNode.setExpanded(true);
  }

  /**
   * Returns the selected project, or null if nothing or a directory is selected.
   */
  public DawProject getSelectedProject() {
    return Optional.ofNullable(projectTreeView.getSelectionModel().getSelectedItem())
        .map(TreeItem::getValue)
        .filter(DawProject.class::isInstance)
        .map(DawProject.class::cast)
        .orElse(null);
  }

  /**
   * Selects the tree row of the project with the given path.
   *
   * @return true if the project is displayed and selected, false if it is missing or hidden by
   *         the current search or filter.
   */
  public boolean selectByPath(String path) {
    Optional<TreeItem<Object>> item = TreeViewUtils.findItem(projectTreeView.getRoot(),
        value -> value instanceof DawProject project && path.equals(project.getPath()));
    item.ifPresent(i -> TreeViewUtils.selectAndScroll(projectTreeView, i));
    return item.isPresent();
  }

  enum Display {
    DirectoryTree, FlatTree
  }

}
