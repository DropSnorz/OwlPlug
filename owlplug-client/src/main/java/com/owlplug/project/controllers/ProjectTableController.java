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
import com.owlplug.core.ui.LabelBadgeView;
import com.owlplug.core.utils.FileUtils;
import com.owlplug.core.utils.PlatformUtils;
import com.owlplug.core.utils.TimeUtils;
import com.owlplug.project.components.ProjectFilterState;
import com.owlplug.project.model.DawApplication;
import com.owlplug.project.model.DawProject;
import com.owlplug.project.model.LookupResult;
import java.io.File;
import java.util.Date;
import java.util.function.Predicate;
import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.javafx.FontIcon;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;

@Controller
public class ProjectTableController extends BaseController {

  @Autowired
  private LabelService labelService;

  private final TableColumn<DawProject, DawProject> labelsColumn = new TableColumn<>("Labels");
  private final SimpleStringProperty search = new SimpleStringProperty();
  private final SimpleObjectProperty<Predicate<DawProject>> filterPredicate = new SimpleObjectProperty<>();
  private final TableView<DawProject> tableView;
  private final ObservableList<DawProject> projectList = FXCollections.observableArrayList();

  public ProjectTableController() {
    tableView = new TableView<>();
    VBox.setVgrow(tableView, Priority.ALWAYS);

    createColumns();

    tableView.setRowFactory(tv -> {
      TableRow<DawProject> row = new TableRow<>();
      row.itemProperty().addListener((obs, oldItem, newItem) -> {
        row.setContextMenu(newItem != null ? createProjectContextMenu(newItem) : null);
      });
      return row;
    });

    FilteredList<DawProject> filteredList = new FilteredList<>(projectList);
    filteredList.predicateProperty().bind(Bindings.createObjectBinding(() -> {
      String searchVal = search.getValue();
      boolean hasSearch = searchVal != null && !searchVal.isEmpty();
      Predicate<DawProject> fp = filterPredicate.get();
      if (!hasSearch && fp == null) {
        return null;
      }
      return project -> {
        boolean searchMatch = !hasSearch
            || project.getName().toLowerCase().contains(searchVal.toLowerCase());
        return searchMatch && (fp == null || fp.test(project));
      };
    }, search, filterPredicate));

    SortedList<DawProject> sortedList = new SortedList<>(filteredList);
    tableView.setItems(sortedList);
    sortedList.comparatorProperty().bind(tableView.comparatorProperty());
  }

  private void createColumns() {
    TableColumn<DawProject, DawApplication> appColumn = new TableColumn<>("App");
    appColumn.setCellValueFactory(cellData -> new SimpleObjectProperty<>(cellData.getValue().getApplication()));
    appColumn.setCellFactory(e -> new TableCell<>() {
      @Override
      public void updateItem(DawApplication item, boolean empty) {
        super.updateItem(item, empty);
        if (item == null || empty) {
          setGraphic(null);
        } else {
          setGraphic(new ImageView(getApplicationDefaults().getDAWApplicationIcon(item)));
        }
      }
    });

    TableColumn<DawProject, String> nameColumn = new TableColumn<>("Name");
    nameColumn.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getName()));

    labelsColumn.setSortable(false);
    labelsColumn.setCellValueFactory(cellData -> new SimpleObjectProperty<>(cellData.getValue()));
    labelsColumn.setCellFactory(e -> new TableCell<>() {
      @Override
      public void updateItem(DawProject item, boolean empty) {
        super.updateItem(item, empty);
        if (item == null || empty || item.getFootprint() == null) {
          setGraphic(null);
        } else {
          HBox box = new HBox(4, LabelBadgeView.of(item.getFootprint().getLabels()).toArray(new Node[0]));
          box.setAlignment(Pos.CENTER_LEFT);
          setGraphic(box);
        }
      }
    });

    TableColumn<DawProject, String> appNameColumn = new TableColumn<>("Application");
    appNameColumn.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getAppFullName()));

    TableColumn<DawProject, String> formatVersionColumn = new TableColumn<>("Format Version");
    formatVersionColumn.setCellValueFactory(
        cellData -> new SimpleStringProperty(cellData.getValue().getFormatVersion()));

    TableColumn<DawProject, Integer> pluginsColumn = new TableColumn<>("Plugins");
    pluginsColumn.setCellValueFactory(
        cellData -> new SimpleObjectProperty<>(cellData.getValue().getPlugins().size()));

    TableColumn<DawProject, Integer> missingColumn = new TableColumn<>("Missing");
    missingColumn.setCellValueFactory(cellData -> new SimpleObjectProperty<>(
        cellData.getValue().getPluginByLookupResult(LookupResult.MISSING).size()));
    missingColumn.setCellFactory(e -> new TableCell<>() {
      @Override
      public void updateItem(Integer item, boolean empty) {
        super.updateItem(item, empty);
        getStyleClass().remove("label-danger");
        if (item == null || empty || item == 0) {
          setText(null);
          setGraphic(null);
        } else {
          FontIcon statusIcon = new FontIcon("mdi2a-alert-circle-outline");
          statusIcon.getStyleClass().add("status-icon-missing");
          setGraphic(statusIcon);
          setText(String.valueOf(item));
          getStyleClass().add("label-danger");
        }
      }
    });

    TableColumn<DawProject, Date> lastModifiedColumn = new TableColumn<>("Last Modified");
    lastModifiedColumn.setCellValueFactory(
        cellData -> new SimpleObjectProperty<>(cellData.getValue().getLastModifiedAt()));
    lastModifiedColumn.setCellFactory(e -> new TableCell<>() {
      @Override
      public void updateItem(Date item, boolean empty) {
        super.updateItem(item, empty);
        setText(item == null || empty ? null : TimeUtils.getHumanReadableDurationFrom(item));
      }
    });

    TableColumn<DawProject, String> directoryColumn = new TableColumn<>("Directory");
    directoryColumn.setCellValueFactory(cellData -> new SimpleStringProperty(
        FileUtils.getParentDirectoryName(cellData.getValue().getPath())));
    directoryColumn.setCellFactory(e -> new TableCell<>() {
      @Override
      public void updateItem(String item, boolean empty) {
        super.updateItem(item, empty);
        if (item == null || empty) {
          setText(null);
          setGraphic(null);
        } else {
          setText(item);
          setGraphic(new FontIcon("mdi2f-folder"));
        }
      }
    });

    tableView.getColumns().addAll(appColumn, nameColumn, labelsColumn, appNameColumn, formatVersionColumn,
        pluginsColumn, missingColumn, lastModifiedColumn, directoryColumn);
  }

  public void bindFilterState(ProjectFilterState filterState) {
    filterPredicate.bind(filterState.predicateProperty());
  }

  public SimpleStringProperty searchProperty() {
    return search;
  }

  public TableView<DawProject> getTableView() {
    return tableView;
  }

  public void setNodeManaged(boolean isManaged) {
    tableView.setManaged(isManaged);
    tableView.setVisible(isManaged);
  }

  public void setProjects(Iterable<DawProject> projects) {
    projectList.clear();
    projects.forEach(projectList::add);
  }

  public DawProject getSelectedProject() {
    return tableView.getSelectionModel().getSelectedItem();
  }

  /**
   * Selects the table row of the project with the given path.
   *
   * @return true if the project is displayed and selected, false if it is missing or hidden by
   *         the current search or filter.
   */
  public boolean selectByPath(String path) {
    for (DawProject project : tableView.getItems()) {
      if (path.equals(project.getPath())) {
        tableView.getSelectionModel().select(project);
        tableView.scrollTo(project);
        return true;
      }
    }
    return false;
  }

  public void refresh() {
    labelsColumn.setVisible(labelService.isShowInLists());
    tableView.refresh();
  }

  private ContextMenu createProjectContextMenu(DawProject project) {
    MenuItem openProjectItem = new MenuItem("Open Project");
    openProjectItem.setOnAction(e -> PlatformUtils.openFromDesktop(project.getPath()));
    MenuItem revealItem = new MenuItem("Reveal in File Explorer");
    revealItem.setOnAction(e -> PlatformUtils.openFromDesktop(new File(project.getPath()).getParentFile()));
    return new ContextMenu(openProjectItem, revealItem);
  }

}
