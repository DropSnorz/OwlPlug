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

import com.owlplug.core.model.OperatingSystem;
import com.owlplug.core.model.RuntimePlatform;
import com.owlplug.plugin.model.PluginFormat;
import com.owlplug.plugin.model.PluginType;
import com.owlplug.project.model.DawApplication;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import javafx.scene.image.Image;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Component
public class ApplicationDefaults {

  private final Logger log = LoggerFactory.getLogger(this.getClass());

  @Autowired
  private Environment env;

  @Autowired
  private RuntimePlatformResolver runtimePlatformResolver;

  private static List<String> contributors;

  public static final String APPLICATION_NAME = "OwlPlug";

  // CHECKSTYLE:OFF
  public static final Image owlplugLogo = new Image(
      ApplicationDefaults.class.getResourceAsStream("/media/owlplug-logo.png"));

  public final Image owlplugLogoSmall = new Image(
      ApplicationDefaults.class.getResourceAsStream("/media/owlplug-logo-16.png"));
  public final Image vst2Image = new Image(getClass().getResourceAsStream("/icons/vst2-blue-16.png"));
  public final Image vst3Image = new Image(getClass().getResourceAsStream("/icons/vst3-green-16.png"));
  public final Image auImage = new Image(getClass().getResourceAsStream("/icons/au-purple-16.png"));
  public final Image lv2Image = new Image(getClass().getResourceAsStream("/icons/lv2-orange-16.png"));
  public final Image defaultFormat = new Image(getClass().getResourceAsStream("/icons/format-white-16.png"));
  public final Image verifiedSourceImage = new Image(getClass().getResourceAsStream("/icons/doublecheck-grey-16.png"));
  public final Image suggestedSourceImage = new Image(
      ApplicationDefaults.class.getResourceAsStream("/icons/check-grey-16.png"));
  public final Image openAudioLogoSmall = new Image(ApplicationDefaults.class.getResourceAsStream("/media/open-audio-16.png"));
  public final Image abletonLogoImage = new Image(getClass().getResourceAsStream("/icons/ableton-white-16.png"));
  public final Image reaperLogoImage = new Image(getClass().getResourceAsStream("/icons/reaper-white-16.png"));
  public final Image studioOneLogoImage = new Image(getClass().getResourceAsStream("/icons/studioone-white-16.png"));
  public final Image dawprojectLogoImage = new Image(getClass().getResourceAsStream("/icons/dawproject-white-16.png"));

  public final Image pluginPlaceholderImage = new Image(
      getClass().getResourceAsStream("/media/plugin-placeholder.png"));
  public final Image abletonPlaceholderImage = new Image(
      getClass().getResourceAsStream("/media/ableton-placeholder.png"));
  public final Image reaperPlaceholderImage = new Image(
      getClass().getResourceAsStream("/media/reaper-placeholder.png"));
  public final Image studioOnePlaceholderImage = new Image(
      getClass().getResourceAsStream("/media/studioone-placeholder.png"));

  // CHECKSTYLE:ON

  public static final class Prefs {

    public static final class Plugins {
      public static final String VST2_DIRECTORY         = "plugins.vst2.directory";
      public static final String VST2_DISCOVERY_ENABLED = "plugins.vst2.discovery_enabled";
      public static final String VST2_EXTRA_DIRECTORY   = "plugins.vst2.extra_directory";
      public static final String VST3_DIRECTORY         = "plugins.vst3.directory";
      public static final String VST3_DISCOVERY_ENABLED = "plugins.vst3.discovery_enabled";
      public static final String VST3_EXTRA_DIRECTORY   = "plugins.vst3.extra_directory";
      public static final String AU_DIRECTORY           = "plugins.au.directory";
      public static final String AU_DISCOVERY_ENABLED   = "plugins.au.discovery_enabled";
      public static final String AU_EXTRA_DIRECTORY     = "plugins.au.extra_directory";
      public static final String LV2_DIRECTORY          = "plugins.lv2.directory";
      public static final String LV2_DISCOVERY_ENABLED  = "plugins.lv2.discovery_enabled";
      public static final String LV2_EXTRA_DIRECTORY    = "plugins.lv2.extra_directory";
      public static final String PREFERRED_DISPLAY      = "plugins.preferred_display";
      public static final String LAST_SCAN_DATE         = "plugins.last_scan_date";

      public static final class NativeHost {
        public static final String ENABLED           = "plugins.native_host.enabled";
        public static final String PREFERRED_LOADER  = "plugins.native_host.preferred_loader";
        public static final String LOADER_TIMEOUT    = "plugins.native_host.loader_timeout";
      }
    }

    public static final class Explore {
      public static final String STORE_DIRECTORY_ENABLED   = "explore.store_directory_enabled";
      public static final String STORE_BY_CREATOR_ENABLED  = "explore.store_by_creator_enabled";
      public static final String STORE_DIRECTORY           = "explore.store_directory";
      public static final String STORE_SUBDIRECTORY_ENABLED = "explore.store_subdirectory_enabled";
    }

    public static final class Auth {
      public static final String SELECTED_ACCOUNT = "auth.selected_account";
    }

    public static final class Projects {
      public static final String DIRECTORY = "projects.directory";
      public static final String COLLECT_BACKUP_FILES = "projects.collect_backup_files";
      public static final String PREFERRED_DISPLAY = "projects.preferred_display";
    }

    public static final class Labels {
      public static final String SHOW_IN_LISTS = "labels.show_in_lists";    }

    public static final class Telemetry {
      public static final String ENABLED = "telemetry.enabled";
      public static final String USER_ID = "telemetry.user_id";
    }

    public static final class App {
      public static final String FIRST_LAUNCH               = "app.first_launch";
      public static final String STATE                      = "app.state";
      public static final String SYNC_PLUGINS_ON_STARTUP    = "app.sync_plugins_on_startup";
      public static final String SYNC_FILE_STAT             = "app.sync_file_stat";
      public static final String SHOW_DIALOG_DISABLE_PLUGIN = "app.show_dialog_disable_plugin";
    }
  }

  /**
   * Creates a new ApplicationDefaults.
   */
  public ApplicationDefaults() {

  }

  public RuntimePlatform getRuntimePlatform() {
    return runtimePlatformResolver.getCurrentPlatform();
  }

  /**
   * Returns plugin icon based on plugin format.
   * 
   * @param format - plugin format
   * @return Associated icon
   */
  public Image getPluginFormatIcon(PluginFormat format) {
    if (format == null) {
      return defaultFormat;
    }
    return switch (format) {
      case VST2 -> vst2Image;
      case VST3 -> vst3Image;
      case AU -> auImage;
      case LV2 -> lv2Image;
      default -> defaultFormat;
    };
  }


  public String getPackageTypeIconLiteral(PluginType type) {
    return switch (type) {
      case INSTRUMENT -> "mdi2p-piano";
      case EFFECT -> "mdi2w-waveform";
    };
  }

  public Image getDAWApplicationIcon(DawApplication application) {
    return switch (application) {
      case ABLETON -> abletonLogoImage;
      case REAPER -> reaperLogoImage;
      case STUDIO_ONE -> studioOneLogoImage;
      case DAWPROJECT -> dawprojectLogoImage;
    };
  }

  public String getDefaultPluginPath(PluginFormat format) {

    RuntimePlatform runtimePlatform = runtimePlatformResolver.getCurrentPlatform();

    if (runtimePlatform.getOperatingSystem().equals(OperatingSystem.WIN)) {
      if (format.equals(PluginFormat.VST2)) {
        return "C:/Program Files/VSTPlugins";
      } else if (format.equals(PluginFormat.VST3)) {
        return "C:/Program Files/Common Files/VST3";
      } else if (format.equals(PluginFormat.LV2)) {
        return "C:/Program Files/Common Files/LV2";
      }
    } else if (runtimePlatform.getOperatingSystem().equals(OperatingSystem.MAC)) {
      if (format.equals(PluginFormat.VST2)) {
        return "/Library/Audio/Plug-ins/VST";
      } else if (format.equals(PluginFormat.VST3)) {
        return "/Library/Audio/Plug-ins/VST3";
      } else if (format.equals(PluginFormat.AU)) {
        return "/Library/Audio/Plug-ins/Components";
      } else if (format.equals(PluginFormat.LV2)) {
        return "/Library/Audio/Plug-Ins/LV2";
      }
    } else if (runtimePlatform.getOperatingSystem().equals(OperatingSystem.LINUX)) {
      // Default to user-level directories rather than system-wide ones (e.g. /usr/lib/vst3),
      // which are package-manager owned and not writable without root privileges.
      // These paths also match the default search paths of most Linux plugin hosts (e.g. Reaper)
      // and are documented as standard user-level locations by the VST3 SDK and LV2 spec.
      String userHome = System.getProperty("user.home");
      if (format.equals(PluginFormat.VST2)) {
        return Paths.get(userHome, ".vst").toString();
      } else if (format.equals(PluginFormat.VST3)) {
        return Paths.get(userHome, ".vst3").toString();
      } else if (format.equals(PluginFormat.LV2)) {
        return Paths.get(userHome, ".lv2").toString();
      }
    }

    return "/path/to/audio/plugins";
  }

  /**
   * Returns the legacy Linux system-wide plugin directory for a given format, used to seed
   * a default additional scan directory so distro-packaged plugins remain discoverable even
   * though they are no longer the default install target (see {@link #getDefaultPluginPath}).
   * Returns null for other operating systems or unsupported formats.
   *
   * @param format - plugin format
   * @return Linux system-wide plugin directory, or null
   */
  public String getLinuxSystemPluginPath(PluginFormat format) {

    RuntimePlatform runtimePlatform = runtimePlatformResolver.getCurrentPlatform();

    if (!runtimePlatform.getOperatingSystem().equals(OperatingSystem.LINUX)) {
      return null;
    }

    if (format.equals(PluginFormat.VST2)) {
      return "/usr/lib/vst";
    } else if (format.equals(PluginFormat.VST3)) {
      return "/usr/lib/vst3";
    } else if (format.equals(PluginFormat.LV2)) {
      return "/usr/lib/lv2";
    }

    return null;
  }

  public Image getDawApplicationImage(DawApplication application) {
    return switch (application) {
      case ABLETON -> abletonPlaceholderImage;
      case REAPER -> reaperPlaceholderImage;
      case STUDIO_ONE -> studioOnePlaceholderImage;
      case DAWPROJECT -> pluginPlaceholderImage;
    };
  }


  public String getVersion() {
    return env.getProperty("owlplug.version");
  }

  public String getLatestUrl() {
    return env.getProperty("owlplug.github.latestUrl");
  }

  public String getDownloadUrl() {
    return env.getProperty("owlplug.github.downloadUrl");
  }

  public String getOwlPlugRegistryUrl() {
    return env.getProperty("owlplug.registry.url");
  }

  public String getOpenAudioRegistryUrl() {
    return env.getProperty("openaudio.registry.url");
  }


  public String getEnvProperty(String property) {
    return env.getProperty(property);
  }

  /**
   * Returns OwlPlug contributors list.
   * This method is static as it must be called in the Preloader
   * before controller been initialization.
   * @return list of contributors
   */
  public static List<String> getContributors() {

    if (contributors != null) {
      return new ArrayList<>(contributors);
    }
    String path = "/included/CONTRIBUTORS";
    InputStream input = ApplicationDefaults.class.getResourceAsStream(path);
    if (input == null) {
      throw new RuntimeException("Resource not found: " + path);
    }

    try (BufferedReader reader = new BufferedReader(new InputStreamReader(input))) {
      contributors = reader.lines()
                 .filter(line -> !line.trim().isEmpty())
                 .collect(Collectors.toList());
      return new ArrayList<>(contributors);
    } catch (Exception e) {
      throw new RuntimeException("Error reading resource file: " + path, e);
    }
  }

  public static String getUserDataDirectory() {
    return Paths.get(System.getProperty("user.home"), ".owlplug").toString();

  }

  public static String getTempDownloadDirectory() {
    return Paths.get(getUserDataDirectory(), "temp").toString();
  }

  public static String getLogDirectory() {
    return Paths.get(getUserDataDirectory(), "logs").toString();
  }

}
