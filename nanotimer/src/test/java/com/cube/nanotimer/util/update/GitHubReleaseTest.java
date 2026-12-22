package com.cube.nanotimer.util.update;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class GitHubReleaseTest {
  private static final String PAGE = "https://github.com/CYZice/cubench/releases";

  @Test
  public void usesTheApkVersionCodeRatherThanTheTag() throws Exception {
    JSONObject json = release().put("assets", new JSONArray()
        .put(asset("source.zip")).put(asset("Cubench-105.apk")));
    GitHubRelease update = GitHubRelease.parse(json);
    assertEquals(105, update.versionCode);
    assertEquals("v2.2.3", update.tag);
    assertEquals("Fix timing", update.notes);
    assertEquals(PAGE + "/tag/v2.2.3", update.pageUrl);
    assertEquals(PAGE + "/download/v2.2.3/Cubench-105.apk", update.apkUrl);
  }

  @Test
  public void recognizesReleasesWithoutAReadyApk() throws Exception {
    JSONObject json = release().put("assets", new JSONArray()
        .put(asset("app-release.apk"))
        .put(asset("Cubench-105.apk").put("state", "starter")));
    assertNull(GitHubRelease.parse(json).apkUrl);
  }

  @Test
  public void ignoresDraftsAndPrereleases() throws Exception {
    assertNull(GitHubRelease.parse(release().put("draft", true)));
    assertNull(GitHubRelease.parse(release().put("prerelease", true)));
  }

  @Test(expected = JSONException.class)
  public void refusesAnApkUrlOutsideTheConfiguredRelease() throws Exception {
    JSONObject json = release().put("assets", new JSONArray().put(
        asset("Cubench-105.apk").put("browser_download_url", "https://example.com/Cubench-105.apk")));
    GitHubRelease.parse(json);
  }

  @Test(expected = JSONException.class)
  public void refusesTwoApksInTheSameRelease() throws Exception {
    JSONObject json = release().put("assets", new JSONArray()
        .put(asset("Cubench-105.apk")).put(asset("Cubench-106.apk")));
    GitHubRelease.parse(json);
  }

  private static JSONObject release() throws JSONException {
    return new JSONObject().put("tag_name", "v2.2.3").put("body", "Fix timing");
  }

  private static JSONObject asset(String name) throws JSONException {
    return new JSONObject().put("name", name).put("state", "uploaded")
        .put("browser_download_url", PAGE + "/download/v2.2.3/" + name);
  }
}
