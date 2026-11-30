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

package com.owlplug.core.controllers.dialogs;

import com.owlplug.controls.DialogLayout;
import com.owlplug.core.components.CoreTaskFactory;
import com.owlplug.core.components.LazyViewRegistry;
import com.owlplug.core.components.TaskRunner;
import com.owlplug.core.model.AppRelease;
import com.owlplug.core.model.AppRelease.ReleaseAsset;
import com.owlplug.core.tasks.AppUpdateDownloadTask;
import com.owlplug.core.tasks.TaskExecutionContext;
import com.owlplug.core.ui.Stepper;
import com.owlplug.core.utils.FX;
import com.owlplug.core.utils.FileUtils;
import com.owlplug.core.utils.PlatformUtils;
import java.nio.file.Path;
import javafx.application.Platform;
import javafx.concurrent.WorkerStateEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.javafx.FontIcon;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;

/**
 * Lets the user update OwlPlug, either by downloading the new version from the releases page,
 * or by letting OwlPlug download and verify the release installer, launch it and quit so the
 * installer can replace the running application.
 */
@Controller
public class AppUpdateDialogController extends AbstractDialogController {

  private final Logger log = LoggerFactory.getLogger(this.getClass());

  /** Steps displayed in the stepper, in order. */
  private enum Step {
    DOWNLOAD("Download"),
    VERIFY("Verify"),
    INSTALL("Install");

    private final String label;

    Step(String label) {
      this.label = label;
    }
  }

  /** Dialog states, each one displaying a single card. */
  private enum State {
    CHOICE, DOWNLOADING, READY, LAUNCHING, ERROR
  }

  @Autowired
  private LazyViewRegistry lazyViewRegistry;
  @Autowired
  private CoreTaskFactory coreTaskFactory;
  @Autowired
  private TaskRunner taskRunner;

  @FXML
  private Label versionLabel;
  @FXML
  private Label currentVersionLabel;
  @FXML
  private Hyperlink releaseNotesLink;
  @FXML
  private Stepper stepper;
  @FXML
  private VBox choiceCard;
  @FXML
  private Label assetLabel;
  @FXML
  private VBox downloadCard;
  @FXML
  private Label downloadFileLabel;
  @FXML
  private ProgressBar downloadProgressBar;
  @FXML
  private Label downloadStatusLabel;
  @FXML
  private VBox readyCard;
  @FXML
  private Label hashLabel;
  @FXML
  private Label quitWarningLabel;
  @FXML
  private Hyperlink showInFolderLink;
  @FXML
  private VBox errorCard;
  @FXML
  private Label errorTitleLabel;
  @FXML
  private Label errorMessageLabel;
  @FXML
  private Label errorDetailLabel;
  @FXML
  private Button cancelButton;
  @FXML
  private Button secondaryButton;
  @FXML
  private Button primaryButton;

  private AppRelease release;
  private TaskExecutionContext downloadContext;
  private Path installerFile;
  private State state;
  private Step failedStep;
  /** Set once the user was warned that running tasks will be interrupted by the exit. */
  private boolean runningTasksAcknowledged;

  public AppUpdateDialogController() {
    // No fixed size: the width comes from the view and the height follows the content.
    super();
    setOverlayClose(false);
  }

  /**
   * FXML initialize.
   */
  public void initialize() {
    for (Step step : Step.values()) {
      stepper.getSteps().add(step.label);
    }
    releaseNotesLink.setOnAction(e -> {
      if (release != null && release.htmlUrl() != null) {
        PlatformUtils.openDefaultBrowser(release.htmlUrl());
      }
    });
    showInFolderLink.setOnAction(e -> showInFolder());
    cancelButton.setOnAction(e -> cancel());
  }

  /**
   * Opens the update dialog for the given release. The release must provide an installer.
   *
   * @param release release to install
   */
  public void show(AppRelease release) {
    if (state == State.DOWNLOADING || state == State.READY || state == State.LAUNCHING) {
      // An update is already in progress, bring it back instead of starting another one
      this.show();
      return;
    }
    this.release = release;
    configureHeader();
    setState(State.CHOICE);
    this.show();
  }

  private void configureHeader() {
    versionLabel.setText("OwlPlug " + release.version() + " is available");
    currentVersionLabel.setText("You are using version " + this.getApplicationDefaults().getVersion());
    releaseNotesLink.setVisible(release.htmlUrl() != null);
    releaseNotesLink.setManaged(release.htmlUrl() != null);

    ReleaseAsset asset = release.installer();
    assetLabel.setText(asset.size() > 0
        ? asset.name() + "  ·  " + FileUtils.humanReadableByteCount(asset.size(), true)
        : asset.name());
  }

  private void downloadManually() {
    PlatformUtils.openDefaultBrowser(this.getApplicationDefaults().getDownloadUrl());
    cancel();
  }

  private void startDownload() {
    installerFile = null;
    failedStep = null;
    runningTasksAcknowledged = false;
    downloadProgressBar.progressProperty().unbind();
    downloadProgressBar.setProgress(ProgressBar.INDETERMINATE_PROGRESS);
    downloadFileLabel.setText(assetLabel.getText());

    downloadContext = coreTaskFactory.createAppUpdateDownloadTask(release);
    AppUpdateDownloadTask task = (AppUpdateDownloadTask) downloadContext.getTask();
    TaskExecutionContext context = downloadContext;

    // Listeners ignore events from a previous download, cancelled or retried in the meantime
    task.progressProperty().addListener((obs, oldValue, progress) -> {
      if (downloadContext == context && state == State.DOWNLOADING && progress.doubleValue() >= 0) {
        downloadProgressBar.setProgress(progress.doubleValue());
        // The last part of the task progress is the checksum verification
        boolean verifying = progress.doubleValue() >= 100d / 110d;
        setActiveStep(verifying ? Step.VERIFY : Step.DOWNLOAD);
        downloadStatusLabel.setText(verifying
            ? "Verifying file integrity..."
            : Math.round(progress.doubleValue() * 100) + "% downloaded");
      }
    });
    task.addEventHandler(WorkerStateEvent.WORKER_STATE_RUNNING, e -> {
      if (downloadContext == context && state == State.DOWNLOADING) {
        downloadStatusLabel.setText("Starting download...");
      }
    });
    task.addEventHandler(WorkerStateEvent.WORKER_STATE_SUCCEEDED, e -> {
      if (downloadContext == context && state == State.DOWNLOADING) {
        installerFile = task.getInstallerFile();
        setState(State.READY);
      }
    });
    task.addEventHandler(WorkerStateEvent.WORKER_STATE_FAILED, e -> {
      if (downloadContext == context && state == State.DOWNLOADING) {
        Throwable ex = task.getException();
        Step step = task.getProgress() >= 100d / 110d ? Step.VERIFY : Step.DOWNLOAD;
        showError(step, "The update can't be installed",
            ex != null ? ex.getMessage() : "The installer could not be downloaded.",
            ex != null && ex.getCause() != null ? ex.getCause().getMessage() : null);
      }
    });

    setState(State.DOWNLOADING);
    downloadContext.schedule();

    downloadStatusLabel.setText(downloadContext.isPending()
        ? "Waiting for other tasks to finish..."
        : "Starting download...");
  }

  /**
   * Launches the installer, then exits OwlPlug once the operating system accepted to open it.
   * When other tasks are still running, the user is warned first and must confirm again.
   */
  private void installAndQuit() {
    if (installerFile == null) {
      return;
    }
    if (taskRunner.hasActiveTasks() && !runningTasksAcknowledged) {
      runningTasksAcknowledged = true;
      quitWarningLabel.setText("Some tasks are still running and will be interrupted when OwlPlug "
          + "closes. Click \"Install & quit\" again to continue anyway.");
      return;
    }

    setState(State.LAUNCHING);
    PlatformUtils.openFile(installerFile.toFile())
        .thenRun(() -> FX.run(() -> {
          if (state == State.LAUNCHING) {
            log.info("Update installer launched, exiting OwlPlug: {}", installerFile);
            // Platform.exit triggers OwlPlug#stop, which closes the Spring context so the
            // application monitor records a safe termination.
            Platform.exit();
          }
        }))
        .exceptionally(ex -> {
          log.error("Update installer can't be opened: {}", installerFile, ex);
          Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
          FX.run(() -> {
            if (state == State.LAUNCHING) {
              showError(Step.INSTALL, "The installer can't be opened",
                  "Your system refused to open the installer. You can open it manually from its folder, "
                      + "after closing OwlPlug.",
                  cause.getMessage());
            }
          });
          return null;
        });
  }

  private void showInFolder() {
    if (installerFile != null) {
      PlatformUtils.openFromDesktop(installerFile.getParent().toFile());
    }
  }

  /**
   * Cancels the update at any stage and closes the dialog.
   */
  private void cancel() {
    if (downloadContext != null && state == State.DOWNLOADING) {
      downloadContext.cancel();
    }
    if (downloadContext != null) {
      ((AppUpdateDownloadTask) downloadContext.getTask()).cleanup();
    }
    installerFile = null;
    state = null;
    this.close();
  }

  private void setState(State newState) {
    this.state = newState;
    choiceCard.setVisible(newState == State.CHOICE);
    downloadCard.setVisible(newState == State.DOWNLOADING);
    readyCard.setVisible(newState == State.READY || newState == State.LAUNCHING);
    errorCard.setVisible(newState == State.ERROR);

    primaryButton.setDisable(false);
    primaryButton.setGraphic(null);
    secondaryButton.setVisible(true);
    secondaryButton.setManaged(true);
    secondaryButton.setText("Download manually");
    secondaryButton.setGraphic(new FontIcon("mdi2o-open-in-new"));
    secondaryButton.setOnAction(e -> downloadManually());
    cancelButton.setDisable(false);

    switch (newState) {
      case CHOICE -> {
        stepper.setError(false);
        stepper.setCurrentStep(-1);
        primaryButton.setText("Download & install");
        primaryButton.setGraphic(new FontIcon("mdi2d-download-outline"));
        primaryButton.setOnAction(e -> startDownload());
      }
      case DOWNLOADING -> {
        setActiveStep(Step.DOWNLOAD);
        secondaryButton.setVisible(false);
        secondaryButton.setManaged(false);
        primaryButton.setText("Install & quit");
        primaryButton.setDisable(true);
      }
      case READY -> {
        setActiveStep(Step.INSTALL);
        hashLabel.setText(release.installer().sha256());
        hashLabel.setTooltip(new Tooltip(release.installer().sha256()));
        quitWarningLabel.setText("OwlPlug will close to let the installer replace it. "
            + "Your plugins and settings are kept.");
        secondaryButton.setVisible(false);
        secondaryButton.setManaged(false);
        primaryButton.setText("Install & quit");
        primaryButton.setOnAction(e -> installAndQuit());
      }
      case LAUNCHING -> {
        setActiveStep(Step.INSTALL);
        secondaryButton.setVisible(false);
        secondaryButton.setManaged(false);
        primaryButton.setText("Launching installer...");
        primaryButton.setDisable(true);
        cancelButton.setDisable(true);
      }
      case ERROR -> {
        if (failedStep == Step.INSTALL) {
          primaryButton.setText("Show in folder");
          primaryButton.setOnAction(e -> showInFolder());
        } else {
          primaryButton.setText("Try again");
          primaryButton.setOnAction(e -> startDownload());
        }
      }
      default -> { }
    }
  }

  private void showError(Step step, String title, String message, String detail) {
    failedStep = step;
    errorTitleLabel.setText(title);
    errorMessageLabel.setText(message);
    errorDetailLabel.setText(detail);
    errorDetailLabel.setVisible(detail != null && !detail.isBlank());
    errorDetailLabel.setManaged(errorDetailLabel.isVisible());
    setState(State.ERROR);
    stepper.setCurrentStep(step.ordinal());
    stepper.setError(true);
  }

  /**
   * Marks the given step as active, previous ones as done and next ones as pending.
   */
  private void setActiveStep(Step activeStep) {
    stepper.setError(false);
    stepper.setCurrentStep(activeStep.ordinal());
  }

  @Override
  protected void onDialogClose() {
    // Closing the dialog behaves like a cancellation, except once the installer is launching
    if (state != null && state != State.LAUNCHING) {
      cancel();
    }
  }

  @Override
  protected DialogLayout getLayout() {
    DialogLayout layout = new DialogLayout();
    Label title = new Label("Update OwlPlug");
    title.setGraphic(new FontIcon("mdi2u-update"));
    title.getStyleClass().add("heading-3");
    layout.setHeading(title);
    layout.setBody(lazyViewRegistry.get(LazyViewRegistry.APP_UPDATE_VIEW));
    // Wrapped labels report a small min width, which otherwise lets the dialog container shrink
    // the layout and crop the footer buttons.
    layout.setMinWidth(Region.USE_PREF_SIZE);
    return layout;
  }
}
