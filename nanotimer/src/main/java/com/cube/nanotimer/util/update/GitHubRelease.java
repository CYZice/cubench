package com.cube.nanotimer.util.update;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The public GitHub channel's latest stable Android release. */
public final class GitHubRelease {
  private static final String REPO = "CYZice/cubench";
  private static final String PAGE = "https://github.com/" + REPO + "/releases";
  private static final String API = "https://api.github.com/repos/" + REPO + "/releases/latest";
  private static final Pattern APK = Pattern.compile("Cubench-([1-9][0-9]{0,9})\\.apk");
  private static final Pattern TAG = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._-]*");

  public final String tag;
  public final String notes;
  public final String pageUrl;
  public final String apkUrl;
  public final int versionCode;

  private GitHubRelease(String tag, String notes, String apkUrl, int versionCode) {
    this.tag = tag;
    this.notes = notes;
    this.pageUrl = PAGE + "/tag/" + tag;
    this.apkUrl = apkUrl;
    this.versionCode = versionCode;
  }

  /** Returns null when the repository has not published a stable release. */
  public static GitHubRelease fetchLatest() throws IOException, JSONException {
    HttpURLConnection connection = (HttpURLConnection) new URL(API).openConnection();
    connection.setConnectTimeout(10000);
    connection.setReadTimeout(10000);
    connection.setInstanceFollowRedirects(false);
    connection.setRequestProperty("Accept", "application/vnd.github+json");
    try {
      int status = connection.getResponseCode();
      if (status == HttpURLConnection.HTTP_NOT_FOUND) {
        return null;
      }
      if (status != HttpURLConnection.HTTP_OK) {
        throw new IOException("GitHub release check HTTP " + status);
      }
      try (BufferedReader reader = new BufferedReader(
          new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
        StringBuilder json = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
          json.append(line);
        }
        return parse(new JSONObject(json.toString()));
      }
    } finally {
      connection.disconnect();
    }
  }

  static GitHubRelease parse(JSONObject json) throws JSONException {
    if (json.optBoolean("draft") || json.optBoolean("prerelease")) {
      return null;
    }
    String tag = json.getString("tag_name");
    if (!TAG.matcher(tag).matches()) {
      throw new JSONException("Unsupported release tag");
    }
    String notes = json.isNull("body") ? "" : json.getString("body").trim();
    JSONArray assets = json.getJSONArray("assets");
    String apkUrl = null;
    int versionCode = 0;
    for (int i = 0; i < assets.length(); i++) {
      JSONObject asset = assets.getJSONObject(i);
      String name = asset.getString("name");
      Matcher match = APK.matcher(name);
      if (!match.matches() || !"uploaded".equals(asset.optString("state"))) {
        continue;
      }
      String expected = PAGE + "/download/" + tag + "/" + name;
      long code = Long.parseLong(match.group(1));
      if (code > 2100000000L || !expected.equals(asset.optString("browser_download_url"))
          || apkUrl != null) {
        throw new JSONException("Invalid or ambiguous release APK");
      }
      apkUrl = expected;
      versionCode = (int) code;
    }
    return new GitHubRelease(tag, notes, apkUrl, versionCode);
  }
}
