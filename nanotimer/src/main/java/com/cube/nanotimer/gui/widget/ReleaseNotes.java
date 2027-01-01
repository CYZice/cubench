package com.cube.nanotimer.gui.widget;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;
import android.view.LayoutInflater;
import android.view.View;
import android.view.View.OnClickListener;
import android.view.ViewGroup;
import android.webkit.WebView;
import androidx.core.content.ContextCompat;
import java.util.Locale;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.CompoundButton.OnCheckedChangeListener;
import com.cube.nanotimer.R;
import com.cube.nanotimer.util.helper.GUIUtils;
import com.cube.nanotimer.util.helper.Utils;

public class ReleaseNotes {

  private static final String VERSION_KEY = "app_version";
  private static final String HIDE_ON_UPDATE_KEY = "release_notes_hide_on_update";

  private static boolean announced;

  /** Whether this run of the app opened with the news sheet or the release notes. */
  public static boolean announcedThisLaunch() {
    return announced;
  }

  // The notes are authored as bare markup, one string per locale; their look lives here.
  private static String cssColor(Context context, int color) {
    return String.format(Locale.ROOT, "#%06X", ContextCompat.getColor(context, color) & 0xFFFFFF);
  }

  private static String style(Context context) {
    return
      "<style>" +
      "body{margin:0;font-family:sans-serif;font-size:15px;line-height:1.45;color:" + cssColor(context, R.color.surface_ink) + "}" +
      "u,u b{display:block;text-decoration:none;color:" + cssColor(context, R.color.lightblue) + ";font-weight:bold}" +
      "u{margin:20px 0 8px;padding-top:16px;border-top:1px solid " + cssColor(context, R.color.secondary_text) + "}" +
      "u:first-child{margin-top:0;padding-top:0;border-top:none}" +
      "u i{font-style:normal;font-weight:normal;color:" + cssColor(context, R.color.secondary_text) + "}" +
      "u+br{display:none}" +
      "ul{margin:0;padding-left:20px}" +
      "li{margin-bottom:7px}" +
      "body>b{display:block;color:" + cssColor(context, R.color.surface_ink) + ";margin:14px 0 6px}" +
      "</style>";
  }

  public static void appLaunched(Context context) {
    SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
    String prefVersion = prefs.getString(VERSION_KEY, null);
    String curVersion = Utils.getAppVersion(context);

    SharedPreferences.Editor editor = prefs.edit();
    if (prefVersion == null) {
      // first launch
      editor.putString(VERSION_KEY, curVersion);
      editor.apply();
      SmartCubeNewsSheet.showOnLaunch(context, true);
    } else {
      boolean upgraded = !prefVersion.equals(curVersion);
      if (upgraded) {
        editor.putString(VERSION_KEY, curVersion);
        editor.apply();
      }
      // Checked on every start, not only on an upgrade: a test build can keep its version name.
      if (SmartCubeNewsSheet.showOnLaunch(context, false)) {
        announced = true;
        return;
      }
      if (upgraded && !prefs.getBoolean(HIDE_ON_UPDATE_KEY, false)) {
        announced = true;
        showReleaseNotesDialog(context);
      }
    }
  }

  public static void showReleaseNotesDialog(Context context) {
    LayoutInflater inflater = (LayoutInflater) context.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
    ViewGroup v = (ViewGroup) inflater.inflate(R.layout.release_notes_dialog, null);


    final AlertDialog dialog = new AlertDialog.Builder(context, R.style.NanoTimerDialogTheme).setView(v).create();
    dialog.setCanceledOnTouchOutside(true);

    WebView wvInfo = (WebView) v.findViewById(R.id.wvInfo);
    GUIUtils.setWebViewText(wvInfo, "<html><head>" + style(context) + "</head><body>" +
        context.getString(R.string.release_notes_features_html) + "</body></html>");

    // Also shown when opened from the options, so the choice can be undone there.
    final SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
    CheckBox cbHideOnUpdate = (CheckBox) v.findViewById(R.id.cbHideOnUpdate);
    cbHideOnUpdate.setChecked(prefs.getBoolean(HIDE_ON_UPDATE_KEY, false));
    cbHideOnUpdate.setOnCheckedChangeListener(new OnCheckedChangeListener() {
      @Override
      public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
        prefs.edit().putBoolean(HIDE_ON_UPDATE_KEY, isChecked).apply();
      }
    });

    Button buClose = (Button) v.findViewById(R.id.buClose);
    buClose.setOnClickListener(new OnClickListener() {
      @Override
      public void onClick(View view) {
        dialog.dismiss();
      }
    });

    dialog.show();
  }

}
