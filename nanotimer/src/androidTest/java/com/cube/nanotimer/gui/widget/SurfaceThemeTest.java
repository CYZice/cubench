package com.cube.nanotimer.gui.widget;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.drawable.ColorDrawable;
import android.os.SystemClock;
import android.preference.PreferenceManager;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import android.app.AlertDialog;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.cube.nanotimer.R;
import com.cube.nanotimer.gui.DrillCaseStatsActivity;
import com.cube.nanotimer.gui.widget.cases.CaseSheet;
import com.cube.nanotimer.gui.widget.dialog.CrossSolverDialog;
import com.cube.nanotimer.util.helper.GUIUtils;
import com.cube.nanotimer.util.helper.SurfaceTheme;
import com.cube.nanotimer.util.helper.Utils;

import java.io.File;
import java.io.FileOutputStream;

import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class SurfaceThemeTest {
  @Test
  public void practiceDetailsAndNestedPanelsFollowTheTheme() throws Exception {
    var instrumentation = InstrumentationRegistry.getInstrumentation();
    Context context = instrumentation.getTargetContext();
    SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(context);
    boolean hadPreference = preferences.contains("timer_light_mode");
    boolean previous = preferences.getBoolean("timer_light_mode", true);
    String previousVersion = preferences.getString("app_version", null);
    try {
      for (boolean light : new boolean[] {true, false}) {
        preferences.edit().putBoolean("timer_light_mode", light)
            .putString("app_version", Utils.getAppVersion(context)).commit();
        Intent intent = new Intent(context, DrillCaseStatsActivity.class)
            .putExtra(DrillCaseStatsActivity.EXTRA_CASE, "pll_t");
        try (ActivityScenario<DrillCaseStatsActivity> scenario = ActivityScenario.launch(intent)) {
          scenario.onActivity(activity -> {
            ViewGroup content = activity.findViewById(android.R.id.content);
            assertEquals(GUIUtils.themeColor(activity, R.attr.timerPaper, R.color.graybg),
                ((ColorDrawable) content.getChildAt(0).getBackground()).getColor());
            assertInk(activity.findViewById(R.id.tvCaseListName), R.attr.timerInk);

            assertTrue(activity.findViewById(R.id.llCaseListHead).performClick());
            activity.getSupportFragmentManager().executePendingTransactions();
            CaseSheet sheet = findCaseSheet(activity);
            assertNotNull(sheet);
            assertEquals(SurfaceTheme.sheet(activity), sheet.getTheme());
          });
          capture(context, light ? "case-sheet-light.png" : "case-sheet-dark.png");
          scenario.onActivity(activity -> {
            findCaseSheet(activity).dismissNow();
            CrossSolverDialog solver = CrossSolverDialog.newInstance("R U R' U'");
            solver.showNow(activity.getSupportFragmentManager(), "surface-test");
            TextView label = (TextView) ((ViewGroup) solver.requireDialog()
                .findViewById(R.id.buCrossHelp).getParent()).getChildAt(0);
            assertInk(label, R.attr.timerMutedInk);
            assertTrue(((AlertDialog) solver.requireDialog())
                .getButton(AlertDialog.BUTTON_POSITIVE).isShown());

            Context modal = SurfaceTheme.content(activity);
            LayoutInflater inflater = LayoutInflater.from(modal);
            View detail = inflater.inflate(R.layout.historydetail_dialog, null);
            assertInk(detail.findViewById(R.id.tvTime), R.attr.timerInk);
            assertInk(detail.findViewById(R.id.tvScramble), R.attr.timerInk);
            View feedback = inflater.inflate(R.layout.coach_fb_five_dialog, null);
            assertInk(feedback.findViewById(R.id.etFbFiveText), R.attr.timerInk);
          });
          capture(context, light ? "cross-solver-light.png" : "cross-solver-dark.png");
        }
      }
    } finally {
      SharedPreferences.Editor reset = preferences.edit();
      if (hadPreference) {
        reset.putBoolean("timer_light_mode", previous);
      } else {
        reset.remove("timer_light_mode");
      }
      reset.putString("app_version", previousVersion).commit();
    }
  }

  private static CaseSheet findCaseSheet(DrillCaseStatsActivity activity) {
    for (var fragment : activity.getSupportFragmentManager().getFragments()) {
      if (fragment instanceof CaseSheet) {
        return (CaseSheet) fragment;
      }
    }
    return null;
  }

  private static void assertInk(TextView view, int attribute) {
    assertEquals(GUIUtils.themeColor(view.getContext(), attribute, R.color.white),
        view.getCurrentTextColor());
  }

  private static void capture(Context context, String name) throws Exception {
    if (!"true".equals(InstrumentationRegistry.getArguments().getString("captureReview"))) {
      return;
    }
    var instrumentation = InstrumentationRegistry.getInstrumentation();
    instrumentation.waitForIdleSync();
    SystemClock.sleep(400);
    Bitmap screenshot = instrumentation.getUiAutomation().takeScreenshot();
    try (FileOutputStream out = new FileOutputStream(new File(context.getExternalCacheDir(), name))) {
      screenshot.compress(Bitmap.CompressFormat.PNG, 100, out);
    } finally {
      screenshot.recycle();
    }
  }
}
