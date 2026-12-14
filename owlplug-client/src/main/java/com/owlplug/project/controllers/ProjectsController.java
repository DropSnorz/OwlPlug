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

import com.owlplug.controls.NotificationBadge;
import com.owlplug.core.components.ApplicationDefaults.Prefs;
import com.owlplug.core.controllers.BaseController;
import com.owlplug.core.controllers.MainController;
import com.owlplug.core.controllers.SettingsController;
import com.owlplug.core.events.LabelsChangedEvent;
import com.owlplug.core.events.PreferencesChangedEvent;
import com.owlplug.core.utils.FX;
import com.owlplug.project.components.ProjectFilterState;
import com.owlplug.project.events.ProjectRefreshEvent;
import com.owlplug.project.events.ProjectSyncEvent;
import com.owlplug.project.model.DawProject;
import com.owlplug.project.services.ProjectService;
import javafx.beans.binding.Bindings;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Controller;

@Controller
public class ProjectsController extends BaseController {

  @Autowired
  private ProjectService projectService;
  @Autowired
  private MainController mainController;
  @Autowired
  private SettingsController settingsController;
  @Autowired
  private ProjectInfoController projectInfoController;
  @Autowired
  private ProjectFilterController filterController;
  @Autowired
  private ProjectFilterState filterState;
  @Autowired
  private ProjectTreeViewController treeViewController;
  @Autowired
  private ProjectTableController tableController;

  @FXML
  private Button syncProjectButton;
  @FXML
  private Button projectDirectoryButton;
  @FXML
  private Button filterToggleButton;
  @FXML
  private NotificationBadge filterBadge;
  @FXML
  private TextField searchTextField;
  @FXML
  private TabPane displaySwitchTabPane;
  @FXML
  private Tab displayListTab;
  @FXML
  private Tab displayDirectoriesTab;
  @FXML
  private Tab displayTableTab;
  @FXML
  private VBox projectsContainer;
  @FXML
  private HBox filterContainer;

  @FXML
  public void initialize() {
    syncProjectButton.setOnAction(e -> {
      this.getTelemetryService().event("/Projects/Scan");
      projectService.syncProjects();
    });

    projectDirectoryButton.setOnAction(e -> {
      settingsController.navigateToSection(SettingsController.PROJECTS_SECTION_INDEX);
      mainController.navigateToMainTab(MainController.SETTINGS_TAB_INDEX);
    });

    // Wire filter sidebar into the scene graph
    filterContainer.getChildren().add(0, filterController.getView());
    filterBadge.textProperty().bind(Bindings.convert(filterState.activeFilterCountProperty()));
    filterBadge.badgeVisibleProperty().bind(filterState.activeFilterCountProperty().greaterThan(0));

    // Add project TreeView and Table to the scene graph
    projectsContainer.getChildren().add(treeViewController.getTreeView());
    projectsContainer.getChildren().add(tableController.getTableView());

    treeViewController.bindFilterState(filterState);
    tableController.bindFilterState(filterState);
    treeViewController.searchProperty().bind(searchTextField.textProperty());
    tableController.searchProperty().bind(searchTextField.textProperty());

    // Dispatches the selected project to the info pane. Selecting a directory keeps the last project.
    treeViewController.getTreeView().getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
      DawProject project = treeViewController.getSelectedProject();
      if (project != null) {
        projectInfoController.projectProperty().set(project);
      }
    });
    tableController.getTableView().getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
      if (newVal != null) {
        projectInfoController.projectProperty().set(newVal);
      }
    });

    displaySwitchTabPane.getSelectionModel().selectedItemProperty().addListener((obs, oldTab, newTab) -> {
      applyDisplay(newTab);
      String display = newTab.equals(displayTableTab) ? "TABLE"
          : newTab.equals(displayDirectoriesTab) ? "DIRECTORIES" : "LIST";
      this.getPreferences().put(Prefs.Projects.PREFERRED_DISPLAY, display);
      // Keep the displayed project selected in the new view
      DawProject displayed = projectInfoController.projectProperty().get();
      if (displayed != null) {
        selectByPath(displayed.getPath());
      }
    });

    reloadProjects();

    String preferredDisplay = this.getPreferences().get(Prefs.Projects.PREFERRED_DISPLAY, "");
    if (preferredDisplay.equals("TABLE")) {
      displaySwitchTabPane.getSelectionModel().select(displayTableTab);
    } else if (preferredDisplay.equals("DIRECTORIES")) {
      displaySwitchTabPane.getSelectionModel().select(displayDirectoriesTab);
    } else {
      displaySwitchTabPane.getSelectionModel().select(displayListTab);
    }
    // The tab pane may already have the preferred tab selected, without triggering the listener
    applyDisplay(displaySwitchTabPane.getSelectionModel().getSelectedItem());

  }

  private void applyDisplay(Tab tab) {
    boolean table = displayTableTab.equals(tab);
    treeViewController.setDisplayMode(displayDirectoriesTab.equals(tab)
        ? ProjectTreeViewController.Display.DirectoryTree : ProjectTreeViewController.Display.FlatTree);
    treeViewController.setNodeManaged(!table);
    tableController.setNodeManaged(table);
  }

  private boolean isTableDisplayed() {
    return displayTableTab.equals(displaySwitchTabPane.getSelectionModel().getSelectedItem());
  }

  private boolean selectByPath(String path) {
    return isTableDisplayed() ? tableController.selectByPath(path) : treeViewController.selectByPath(path);
  }

  /**
   * RELOAD: re-queries projects from the database and rebuilds the tree and table with new instances.
   * The selection is restored by path. Use {@link #refresh()} when only in-memory data changed.
   */
  public void reloadProjects() {
    // Reloading replaces every project instance: remember the selection (by path, ids change on sync)
    // and select the matching new instance, so the info pane never keeps an instance missing from the list.
    DawProject selected = isTableDisplayed()
        ? tableController.getSelectedProject() : treeViewController.getSelectedProject();
    String selectedPath = selected != null ? selected.getPath() : null;
    // A directory (or nothing) may be selected while the info pane still shows the last project
    DawProject displayed = projectInfoController.projectProperty().get();
    String displayedPath = selected == null && displayed != null ? displayed.getPath() : null;

    Iterable<DawProject> projects = projectService.getAllProjects();
    treeViewController.setProjects(projects);
    tableController.setProjects(projects);
    filterController.refresh(projects);
    refresh();

    if (selectedPath != null && !selectByPath(selectedPath)) {
      // The project is gone or hidden: do not leave the info pane bound to a discarded instance
      projectInfoController.projectProperty().set(null);
    } else if (displayedPath != null) {
      // Rebind the pane to the reloaded instance without changing the view selection
      projectInfoController.projectProperty().set(findByPath(projects, displayedPath));
    }

  }

  private static DawProject findByPath(Iterable<DawProject> projects, String path) {
    for (DawProject project : projects) {
      if (path.equals(project.getPath())) {
        return project;
      }
    }
    return null;
  }

  /**
   * REFRESH: repaints the tree and table cells from the projects already in memory. No database access,
   * items and selection are untouched. Use {@link #reloadProjects()} when stored data must be re-read.
   */
  public void refresh() {
    treeViewController.refresh();
    tableController.refresh();
  }

  @FXML
  public void toggleFilter() {
    filterController.getView().toggle();
  }

  // Event handlers: events about stored data RELOAD, events about in-memory changes REFRESH.

  @EventListener
  private void handle(ProjectSyncEvent event) {
    FX.run(this::reloadProjects);
  }

  // Label definitions changed: reload so cached footprints get the updated labels
  @EventListener
  private void handle(LabelsChangedEvent event) {
    FX.run(this::reloadProjects);
  }

  @EventListener
  private void handle(ProjectRefreshEvent event) {
    FX.run(this::refresh);
  }

  // "Show labels in lists" preference may have changed
  @EventListener
  private void handle(PreferencesChangedEvent event) {
    FX.run(this::refresh);
  }
}
