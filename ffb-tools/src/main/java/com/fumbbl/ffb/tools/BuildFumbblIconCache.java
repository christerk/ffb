package com.fumbbl.ffb.tools;

import com.fumbbl.ffb.FantasyFootballException;
import com.fumbbl.ffb.PlayerType;
import com.fumbbl.ffb.model.Roster;
import com.fumbbl.ffb.model.RosterPosition;
import com.fumbbl.ffb.tools.mock.MockGame;
import com.fumbbl.ffb.xml.XmlHandler;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.XMLReader;

import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParserFactory;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.StringReader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * Ergebnis eines XML Imports.
 */
public class BuildFumbblIconCache {

  // division overview via https://fumbbl.com/xml:roster
  // the live server delivers the icon base path the live client requests (https://cdn.fumbbl.com/)
  private static final String _URL_DIVISION = "https://fumbbl.com/xml:roster?division=$1";
  private static final String _URL_ROSTER = "https://fumbbl.com/xml:roster?id=$1";

  private static final String _PATH_PORTRAITS = "players/portraits/";
  private static final String _PATH_ICONSETS = "players/iconsets/";

  public static void main(String[] args) {
    if ((args != null) && (args.length > 0)) {
      BuildFumbblIconCache collectPlayerIcons = new BuildFumbblIconCache();
      try {
        Properties iconCache = new Properties();
        collectPlayerIcons.collectRosterIcons(1, iconCache);  // Ranked
        collectPlayerIcons.collectRosterIcons(2, iconCache);  // Competitive
        collectPlayerIcons.collectRosterIcons(3, iconCache);  // Stunty Leeg
        collectPlayerIcons.collectRosterIcons(5, iconCache); // League
        collectPlayerIcons.collectRosterIcons(10, iconCache); // Blackbox
        collectPlayerIcons.collectRosterIcons(200, iconCache); // Test
        collectPlayerIcons.saveIconCache(new File(args[0]), iconCache);
      } catch (Exception pAnyException) {
        pAnyException.printStackTrace();
      }
    } else {
      System.out.println("java com.fumbbl.ffb.tools.BuildFumbblIconCache <downloadDirectory>");
    }
  }

  private Map<String, Integer> collectRosterIds(int pDivision) throws IOException, SAXException, ParserConfigurationException {

    Map<String, Integer> rosterIdByName = new HashMap<String, Integer>();
    String responseXml = loadPage(StringTool.bind(_URL_DIVISION, pDivision));
    if (StringTool.isProvided(responseXml)) {

      SAXParserFactory xmlParserFactory = SAXParserFactory.newInstance();
      xmlParserFactory.setNamespaceAware(false);
      XMLReader xmlReader = xmlParserFactory.newSAXParser().getXMLReader();
      DivisionContentHandler divisionHandler = new DivisionContentHandler(rosterIdByName);
      xmlReader.setContentHandler(divisionHandler);

      try (StringReader stringReader = new StringReader(responseXml);
           BufferedReader xmlIn = new BufferedReader(stringReader)) {
        InputSource inputSource = new InputSource(xmlIn);
        xmlReader.parse(inputSource);
      }
    }

    return rosterIdByName;

  }

  private String loadPage(String pUrl) throws IOException {
    System.out.println("load " + pUrl);
    return UtilHttpClient.fetchPage(pUrl);
  }

  private String transformName(String pName, boolean pToLowerCase) {
    StringBuilder transformed = new StringBuilder();
    if (StringTool.isProvided(pName)) {
      boolean toUpperCase = true;
      for (char character : pName.toCharArray()) {
        if (Character.isWhitespace(character) || (character == '.') || (character == '-')) {
          toUpperCase = true;
        } else if (character == '\'') {
          // just skip this character
        } else {
          if (pToLowerCase || !toUpperCase) {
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

  public void collectRosterIcons(int pDivision, Properties pIconCache) throws IOException, SAXException, ParserConfigurationException {
    Map<String, Integer> rosterIdByName = collectRosterIds(pDivision);
    for (int rosterId : rosterIdByName.values()) {
      collectRosterIconUrls(rosterId, pIconCache);
    }
  }

  private void collectRosterIconUrls(int pRosterId, Properties pIconCache) throws IOException {

    String responseXml = loadPage(StringTool.bind(_URL_ROSTER, pRosterId));
    if (!StringTool.isProvided(responseXml)) {
      return;
    }

    Roster roster = new Roster();
    try (StringReader stringReader = new StringReader(responseXml);
         BufferedReader xmlIn = new BufferedReader(stringReader)) {
      InputSource inputSource = new InputSource(xmlIn);
      try {
        XmlHandler.parse(new MockGame(), inputSource, roster);
      } catch (FantasyFootballException pFfe) {
        throw new FantasyFootballException("Error initializing roster id " + pRosterId, pFfe);
      }
    }

    for (RosterPosition position : roster.getPositions()) {
      StringBuilder iconName = new StringBuilder();
      if (PlayerType.STAR == position.getType()) {
        iconName.append(transformName(position.getName(), false));
      } else {
        iconName.append(transformName(roster.getName(), true));
        iconName.append("_");
        iconName.append(transformName(position.getName(), true));
      }
      iconName.append(".png");
      if (StringTool.isProvided(position.getUrlPortrait())) {
        StringBuilder iconUrl = new StringBuilder();
        iconUrl.append(StringTool.print(roster.getBaseIconPath())).append(position.getUrlPortrait());
        pIconCache.setProperty(iconUrl.toString(), _PATH_PORTRAITS + iconName);
      }
      if (StringTool.isProvided(position.getUrlIconSet())) {
        StringBuilder iconUrl = new StringBuilder();
        iconUrl.append(StringTool.print(roster.getBaseIconPath())).append(position.getUrlIconSet());
        pIconCache.setProperty(iconUrl.toString(), _PATH_ICONSETS + iconName);
      }
    }

  }
  
  public void saveIconCache(File pDownloadDir, Properties pIconCache) throws IOException {

    if ((pDownloadDir == null) || (pIconCache == null)) {
      return;
    }

    pDownloadDir.mkdirs();

    List<String> failedUrls = new ArrayList<>();
    for (String iconUrl : pIconCache.stringPropertyNames()) {
      File iconFile = new File(pDownloadDir, pIconCache.getProperty(iconUrl));
      System.out.println("save " + iconFile.getAbsolutePath());
      try {
        downloadIcon(iconUrl, iconFile);
      } catch (IOException pIoException) {
        System.err.println("failed to download " + iconUrl + ": " + pIoException);
        failedUrls.add(iconUrl);
      }
    }

    for (String failedUrl : failedUrls) {
      pIconCache.remove(failedUrl);
    }

    File iniFile = new File(pDownloadDir, "icons.ini");
    System.out.println("save " + iniFile.getAbsolutePath());
    try (BufferedWriter iniWriter = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(iniFile), StandardCharsets.UTF_8))) {
      pIconCache.store(iniWriter, null);
    }

    UtilFile.sortPropertyFile(iniFile);

    System.out.println(pIconCache.size() + " icons saved, " + failedUrls.size() + " downloads failed");

  }

  private void downloadIcon(String iconUrl, File iconFile) throws IOException {
    iconFile.getParentFile().mkdirs();
    try (BufferedInputStream in = new BufferedInputStream(new URL(iconUrl).openStream());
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
