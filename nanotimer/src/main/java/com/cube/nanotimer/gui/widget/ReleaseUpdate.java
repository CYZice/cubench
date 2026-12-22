package com.cube.nanotimer.gui.widget;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.preference.Preference;
import android.util.Log;
import android.widget.Toast;

import androidx.core.content.pm.PackageInfoCompat;

import com.cube.nanotimer.R;
import com.cube.nanotimer.util.update.GitHubRelease;

import org.json.JSONException;

import java.io.IOException;

public final class ReleaseUpdate {
  private ReleaseUpdate() {}

  public static void bind(Activity activity, Preference row) {
    PackageInfo installed;
    try {
      installed = activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0);
    } catch (PackageManager.NameNotFoundException e) {
      row.setSummary(R.string.update_error);
      row.setEnabled(false);
      return;
    }
    long currentCode = PackageInfoCompat.getLongVersionCode(installed);
    String currentVersion = activity.getString(R.string.update_version, installed.versionName);
    row.setSummary(currentVersion);
    row.setOnPreferenceClickListener(preference -> {
      row.setEnabled(false);
      row.setSummary(R.string.update_checking);
      new Thread(() -> {
        try {
          GitHubRelease release = GitHubRelease.fetchLatest();
          activity.runOnUiThread(() -> complete(activity, row, currentVersion, currentCode, release));
        } catch (IOException | JSONException e) {
          Log.w("ReleaseUpdate", "Could not check GitHub release", e);
          activity.runOnUiThread(() -> {
            if (active(activity)) {
              row.setSummary(R.string.update_error);
              row.setEnabled(true);
            }
          });
        }
      }, "github-release-check").start();
      return true;
    });
  }

  private static void complete(Activity activity, Preference row, String currentVersion,
      long currentCode, GitHubRelease release) {
    if (!active(activity)) {
      return;
    }
    row.setEnabled(true);
    if (release == null) {
      row.setSummary(R.string.update_no_release);
      return;
    }
    if (release.apkUrl == null) {
      row.setSummary(R.string.update_no_apk);
      return;
    }
    if (release.versionCode <= currentCode) {
      row.setSummary(activity.getString(R.string.update_up_to_date, currentVersion));
      return;
    }
    row.setSummary(currentVersion);
    String message = activity.getString(R.string.update_download_hint);
    if (!release.notes.isEmpty()) {
      String notes = release.notes.length() <= 3000 ? release.notes
          : release.notes.substring(0, 3000) + "…";
      message += "\n\n" + notes;
    }
    new AlertDialog.Builder(activity, R.style.NanoTimerDialogTheme)
        .setTitle(activity.getString(R.string.update_available, release.tag))
        .setMessage(message)
        .setPositiveButton(R.string.update_download, (dialog, which) -> open(activity, release.apkUrl))
        .setNeutralButton(R.string.update_release_page, (dialog, which) -> open(activity, release.pageUrl))
        .setNegativeButton(R.string.cancel, null)
        .show();
  }

  private static boolean active(Activity activity) {
    return !activity.isFinishing() && !activity.isDestroyed();
  }

  private static void open(Activity activity, String url) {
    Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
    intent.addCategory(Intent.CATEGORY_BROWSABLE);
    try {
      activity.startActivity(intent);
    } catch (ActivityNotFoundException e) {
      Toast.makeText(activity, R.string.update_no_browser, Toast.LENGTH_LONG).show();
    }
  }
}
