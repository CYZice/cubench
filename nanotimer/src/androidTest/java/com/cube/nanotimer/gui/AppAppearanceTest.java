package com.cube.nanotimer.gui;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.os.SystemClock;
import android.preference.PreferenceManager;
import android.preference.Preference;
import android.widget.ListView;
import android.view.LayoutInflater;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.cube.nanotimer.R;
import com.cube.nanotimer.gui.widget.ReleaseNotes;
import com.cube.nanotimer.gui.widget.SmartCubeConnectDialog;
import com.cube.nanotimer.util.helper.TimeColorScale;
import com.cube.nanotimer.util.helper.Utils;
import com.cube.nanotimer.vo.CubeType;
import com.cube.nanotimer.vo.SolveType;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class AppAppearanceTest {
  private final Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();

  @Test
  public void appearanceSwitchRecreatesSettingsInBothDirections() throws Exception {
    SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
    boolean original = prefs.getBoolean("timer_light_mode", true);
    boolean existed = prefs.contains("timer_light_mode");
    try (ActivityScenario<OptionsActivity> scenario = ActivityScenario.launch(OptionsActivity.class)) {
      for (boolean light : new boolean[] {!original, original}) {
        scenario.onActivity(activity -> {
          OptionsActivity.OptionsFragment fragment = (OptionsActivity.OptionsFragment)
              activity.getSupportFragmentManager().findFragmentById(R.id.containerLayout);
          Preference toggle = fragment.findPreference("timer_light_mode");
          ListView list = fragment.getListView();
          int index = 0;
          while (index < list.getCount() && list.getItemAtPosition(index) != toggle) index++;
          assertTrue(index < list.getCount());
          list.performItemClick(list.getChildAt(index - list.getFirstVisiblePosition()), index,
              list.getItemIdAtPosition(index));
        });
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        assertEquals(light, prefs.getBoolean("timer_light_mode", !light));
        scenario.onActivity(activity -> checkPalette(activity, light));
        capture("switch", light);
      }
    } finally {
      if (existed) prefs.edit().putBoolean("timer_light_mode", original).commit();
      else prefs.edit().remove("timer_light_mode").commit();
    }
  }

  @Test
  public void screensAndNestedWindowsUseAppModeInsteadOfSystemMode() throws Exception {
    SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
    boolean hadMode = prefs.contains("timer_light_mode");
    boolean oldMode = prefs.getBoolean("timer_light_mode", true);
    String version = prefs.getString("app_version", null);
    try {
      for (boolean light : new boolean[] {true, false}) {
        prefs.edit().putBoolean("timer_light_mode", light)
            .putString("app_version", Utils.getAppVersion(context)).commit();
        for (Class<? extends NanoTimerActivity> screen : List.of(OptionsActivity.class,
            LibraryActivity.class, SolveTypesActivity.class, GraphActivity.class,
            ExportActivity.class, DrillSetupActivity.class, MainScreenActivity.class)) {
          Intent intent = new Intent(context, screen)
              .putExtra("cubeType", CubeType.THREE_BY_THREE)
              .putExtra("solveType", new SolveType(1, "3x3", false, null, CubeType.THREE_BY_THREE.getId()));
          try (ActivityScenario<NanoTimerActivity> scenario = ActivityScenario.launch(intent)) {
            scenario.onActivity(activity -> {
              checkPalette(activity, light);
              TimeColorScale scale = new TimeColorScale(activity);
              scale.setTimes(List.of(1000L, 2000L, 3000L));
              assertEquals(activity.getColor(R.color.surface_ink), scale.colorFor(2000L, false));
              Context dialog = new AlertDialog.Builder(activity, R.style.NanoTimerDialogTheme).getContext();
              checkPalette(dialog, light);
              TextView name = LayoutInflater.from(dialog).inflate(R.layout.selector_list_item, null)
                  .findViewById(R.id.tvName);
              assertEquals(dialog.getColor(R.color.surface_ink), name.getCurrentTextColor());
            });
            capture(screen.getSimpleName(), light);
            if (screen == OptionsActivity.class) {
              scenario.onActivity(activity -> {
                SmartCubeConnectDialog sheet = new SmartCubeConnectDialog();
                sheet.showNow(activity.getSupportFragmentManager(), "appearance");
                checkPalette(sheet.requireDialog().getContext(), light);
              });
              capture("connect", light);
              scenario.onActivity(activity -> {
                ((SmartCubeConnectDialog) activity.getSupportFragmentManager()
                    .findFragmentByTag("appearance")).dismissNow();
                ReleaseNotes.showReleaseNotesDialog(activity);
              });
              capture("notes", light);
              InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
            }
          }
        }
      }
    } finally {
      SharedPreferences.Editor editor = prefs.edit().putString("app_version", version);
      if (hadMode) editor.putBoolean("timer_light_mode", oldMode);
      else editor.remove("timer_light_mode");
      editor.commit();
    }
  }

  private void checkPalette(Context host, boolean light) {
    assertEquals(light ? Configuration.UI_MODE_NIGHT_NO : Configuration.UI_MODE_NIGHT_YES,
        host.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK);
    int paper = host.getColor(R.color.graybg);
    assertEquals(light, ColorUtils.calculateLuminance(paper) > 0.5);
    for (int text : new int[] {R.color.surface_ink, R.color.secondary_text, R.color.lightblue}) {
      assertTrue(ColorUtils.calculateContrast(host.getColor(text), paper) >= 4.5);
    }
  }

  private void capture(String name, boolean light) throws Exception {
    if (!"true".equals(InstrumentationRegistry.getArguments().getString("captureReview"))) return;
    var instrumentation = InstrumentationRegistry.getInstrumentation();
    instrumentation.waitForIdleSync();
    SystemClock.sleep(name.equals("notes") ? 1500 : 650);
    Bitmap bitmap = instrumentation.getUiAutomation().takeScreenshot();
    File file = new File(context.getExternalCacheDir(), name + (light ? "-light" : "-dark") + ".png");
    try (FileOutputStream out = new FileOutputStream(file)) {
      bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
    } finally {
      bitmap.recycle();
    }
  }
}
