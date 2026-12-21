package com.fumbbl.ffb.tools;

import com.eclipsesource.json.Json;
import com.eclipsesource.json.JsonObject;
import com.eclipsesource.json.JsonValue;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.net.URL;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * Downloads the player portraits and icon sets of all FUMBBL rosters and writes the icons.ini for the client.
 */
public class BuildFumbblIconCache {

  private static final int[] RULESET_IDS = {1, 2, 3, 4, 5, 6, 3906};

  private static final String URL_RULESET = "https://fumbbl.com/api/ruleset/get/$1";
  private static final String URL_ROSTER = "https://fumbbl.com/api/roster/get/$1";
  private static final String URL_DOWNLOAD = "https://content.fumbbl.com/i/$1.png";

  // icons.ini holds the download url and the cdn url the game server currently takes from xml:roster as keys,
  // so the client finds the icon for either url
  private static final String URL_CACHE_PORTRAIT = "https://cdn.fumbbl.com/i/$1";
  private static final String URL_CACHE_ICON_SET = "https://cdn.fumbbl.com/i/$1.png";

  // content.fumbbl.com rejects the default Java user agent
  private static final String USER_AGENT = "FFB BuildFumbblIconCache";
  private static final int TIMEOUT = 10000;

  private static final String POSITION_TYPE_STAR = "STAR";

  private static final String PATH_PORTRAITS = "players/portraits/";
  private static final String PATH_ICONSETS = "players/iconsets/";

  private final Properties iconCache = new Properties();
  private final Map<String, String> cdnUrlByDownloadUrl = new HashMap<>();

  public static void main(String[] args) {
    if ((args != null) && (args.length > 0)) {
      BuildFumbblIconCache buildIconCache = new BuildFumbblIconCache();
      try {
        for (int rulesetId : RULESET_IDS) {
          buildIconCache.collectRulesetIcons(rulesetId);
        }
        buildIconCache.saveIconCache(new File(args[0]));
      } catch (Exception anyException) {
        anyException.printStackTrace();
      }
    } else {
      System.out.println("java com.fumbbl.ffb.tools.BuildFumbblIconCache <downloadDirectory>");
    }
  }

  public void collectRulesetIcons(int rulesetId) throws IOException {
    JsonObject ruleset = loadJson(StringTool.bind(URL_RULESET, rulesetId));
    if (ruleset == null) {
      return;
    }
    JsonValue rosters = ruleset.get("rosters");
    if ((rosters == null) || !rosters.isArray()) {
      return;
    }
    for (JsonValue roster : rosters.asArray()) {
      String rosterId = asString(roster.asObject().get("id"));
      if (StringTool.isProvided(rosterId)) {
        collectRosterIcons(rosterId);
      }
    }
  }

  private void collectRosterIcons(String rosterId) throws IOException {
    JsonObject roster = loadJson(StringTool.bind(URL_ROSTER, rosterId));
    if (roster == null) {
      return;
    }
    JsonValue positions = roster.get("positions");
    if ((positions == null) || !positions.isArray()) {
      return;
    }
    String rosterName = asString(roster.get("name"));
    for (JsonValue positionValue : positions.asArray()) {
      JsonObject position = positionValue.asObject();
      String positionName = asString(position.get("title"));
      StringBuilder iconName = new StringBuilder();
      if (POSITION_TYPE_STAR.equalsIgnoreCase(asString(position.get("type")))) {
        iconName.append(transformName(positionName, false));
      } else {
        iconName.append(transformName(rosterName, true));
        iconName.append("_");
        iconName.append(transformName(positionName, true));
      }
      iconName.append(".png");
      addIcon(asString(position.get("portrait")), URL_CACHE_PORTRAIT, PATH_PORTRAITS + iconName);
      addIcon(asString(position.get("icon")), URL_CACHE_ICON_SET, PATH_ICONSETS + iconName);
    }
  }

  private void addIcon(String imageId, String cacheUrlTemplate, String iconPath) {
    if (!StringTool.isProvided(imageId)) {
      return;
    }
    String cdnUrl = StringTool.bind(cacheUrlTemplate, imageId);
    String downloadUrl = StringTool.bind(URL_DOWNLOAD, imageId);
    iconCache.setProperty(cdnUrl, iconPath);
    iconCache.setProperty(downloadUrl, iconPath);
    cdnUrlByDownloadUrl.put(downloadUrl, cdnUrl);
  }

  private JsonObject loadJson(String url) throws IOException {
    System.out.println("load " + url);
    String response = UtilHttpClient.fetchPage(url);
    if (!StringTool.isProvided(response)) {
      return null;
    }
    JsonValue json = Json.parse(response);
    return json.isObject() ? json.asObject() : null;
  }

  private String asString(JsonValue value) {
    if ((value == null) || value.isNull()) {
      return null;
    }
    if (value.isString()) {
      return value.asString();
    }
    if (value.isNumber()) {
      return Long.toString(value.asLong());
    }
    return value.toString();
  }

  private String transformName(String name, boolean toLowerCase) {
    StringBuilder transformed = new StringBuilder();
    if (StringTool.isProvided(name)) {
      boolean toUpperCase = true;
      for (char character : name.toCharArray()) {
        if (Character.isWhitespace(character) || (character == '.') || (character == '-')) {
          toUpperCase = true;
        } else if (character == '\'') {
          // just skip this character
        } else {
          if (toLowerCase || !toUpperCase) {
            transformed.append(Character.toLowerCase(character));
          } else {
            transformed.append(Character.toUpperCase(character));
          }
          toUpperCase = false;
        }
      }
    }
    return transformed.toString();
  }

  public void saveIconCache(File downloadDir) throws IOException {

    if (downloadDir == null) {
      return;
    }

    downloadDir.mkdirs();

    List<String> failedUrls = new ArrayList<>();
    for (Map.Entry<String, String> urls : cdnUrlByDownloadUrl.entrySet()) {
      String downloadUrl = urls.getKey();
      File iconFile = new File(downloadDir, iconCache.getProperty(downloadUrl));
      System.out.println("save " + iconFile.getAbsolutePath());
      try {
        downloadIcon(downloadUrl, iconFile);
      } catch (IOException ioException) {
        System.err.println("failed to download " + downloadUrl + ": " + ioException);
        failedUrls.add(downloadUrl);
        iconCache.remove(downloadUrl);
        iconCache.remove(urls.getValue());
      }
    }

    File iniFile = new File(downloadDir, "icons.ini");
    System.out.println("save " + iniFile.getAbsolutePath());
    try (BufferedWriter iniWriter = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(iniFile), StandardCharsets.UTF_8))) {
      iconCache.store(iniWriter, null);
    }

    UtilFile.sortPropertyFile(iniFile);

    System.out.println((cdnUrlByDownloadUrl.size() - failedUrls.size()) + " icons saved, " + failedUrls.size() + " downloads failed");

  }

  private void downloadIcon(String iconUrl, File iconFile) throws IOException {
    iconFile.getParentFile().mkdirs();
    URLConnection connection = new URL(iconUrl).openConnection();
    connection.setRequestProperty("User-Agent", USER_AGENT);
    connection.setConnectTimeout(TIMEOUT);
    connection.setReadTimeout(TIMEOUT);
    try (BufferedInputStream in = new BufferedInputStream(connection.getInputStream());
         BufferedOutputStream out = new BufferedOutputStream(new FileOutputStream(iconFile))) {
      byte[] data = new byte[1024];
      int bytesRead;
      while ((bytesRead = in.read(data)) >= 0) {
        out.write(data, 0, bytesRead);
      }
    } catch (IOException ioException) {
      // do not leave a partially written icon behind
      iconFile.delete();
      throw ioException;
    }
  }

}
