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
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.pm.PackageInfoCompat;

import com.cube.nanotimer.R;
import com.cube.nanotimer.util.update.GitHubRelease;

import org.json.JSONException;

import java.io.IOException;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public final class ReleaseUpdate {
  private ReleaseUpdate() {}

  public static void bind(Activity activity, Preference row) {
    bind(activity, action -> row.setOnPreferenceClickListener(preference -> {
      action.run();
      return true;
    }), row::setSummary, row::setEnabled, () -> true);
  }

  public static void bind(Activity activity, View button, TextView status, BooleanSupplier visible) {
    bind(activity, action -> button.setOnClickListener(view -> action.run()),
        status::setText, button::setEnabled, visible);
  }

  private static void bind(Activity activity, Consumer<Runnable> onClick,
      Consumer<CharSequence> summary, Consumer<Boolean> enabled, BooleanSupplier visible) {
    PackageInfo installed;
    try {
      installed = activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0);
    } catch (PackageManager.NameNotFoundException e) {
      summary.accept(activity.getText(R.string.update_error));
      enabled.accept(false);
      return;
    }
    long currentCode = PackageInfoCompat.getLongVersionCode(installed);
    String currentVersion = activity.getString(R.string.update_version, installed.versionName);
    summary.accept(currentVersion);
    onClick.accept(() -> {
      enabled.accept(false);
      summary.accept(activity.getText(R.string.update_checking));
      new Thread(() -> {
        try {
          GitHubRelease release = GitHubRelease.fetchLatest();
          activity.runOnUiThread(() -> {
            if (active(activity) && visible.getAsBoolean()) {
              complete(activity, summary, enabled, currentVersion, currentCode, release);
            }
          });
        } catch (IOException | JSONException e) {
          Log.w("ReleaseUpdate", "Could not check GitHub release", e);
          activity.runOnUiThread(() -> {
            if (active(activity) && visible.getAsBoolean()) {
              summary.accept(activity.getText(R.string.update_error));
              enabled.accept(true);
            }
          });
        }
      }, "github-release-check").start();
    });
  }

  private static void complete(Activity activity, Consumer<CharSequence> summary,
      Consumer<Boolean> enabled, String currentVersion, long currentCode, GitHubRelease release) {
    enabled.accept(true);
    if (release == null) {
      summary.accept(activity.getText(R.string.update_no_release));
      return;
    }
    if (release.apkUrl == null) {
      summary.accept(activity.getText(R.string.update_no_apk));
      return;
    }
    if (release.versionCode <= currentCode) {
      summary.accept(activity.getString(R.string.update_up_to_date, currentVersion));
      return;
    }
    summary.accept(currentVersion);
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
