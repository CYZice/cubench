package com.cube.nanotimer.gui;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;
import android.graphics.Bitmap;
import android.os.SystemClock;
import android.view.View;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.cube.nanotimer.R;
import com.cube.nanotimer.scrambler.cross.CrossFace;
import com.cube.nanotimer.util.FormatterService;
import com.cube.nanotimer.util.helper.Utils;

import java.util.List;
import java.io.File;
import java.io.FileOutputStream;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class CrossPairReviewTest {
  @Test
  public void selectPairAndStepThroughBothRoutesOnTheOriginalScramble() throws Exception {
    Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
    String scramble = "R U R' L' U' L B U B' L U L' D2";
    Intent intent = CrossDrillActivity.review(context, CrossFace.D, scramble, List.of("D2"),
        List.of("D2", "L", "U'", "L'"));
    try (ActivityScenario<CrossDrillActivity> scenario = ActivityScenario.launch(intent)) {
      waitFor(scenario, R.id.btCrossReviewWalk);
      scenario.onActivity(activity -> {
        Spinner chooser = activity.findViewById(R.id.spCrossReviewPair);
        assertEquals(5, chooser.getCount());
        assertTrue(chooser.getSelectedItemPosition() > 0);
        chooser.setSelection(1);
      });
      waitFor(scenario, R.id.btCrossReviewWalk);
      scenario.onActivity(activity -> {
        assertTrue(activity.<TextView>findViewById(R.id.tvDrillCrossScramble).getText()
            .toString().endsWith(scramble));
        View next = activity.findViewById(R.id.btCrossStepNext);
        assertTrue(next.isEnabled());
        assertTrue(next.performClick());
        TextView toggle = activity.findViewById(R.id.btCrossReviewWalk);
        assertTrue(toggle.performClick());
        assertEquals(activity.getText(R.string.drill_cross_walk_suggested), toggle.getText());
        assertTrue(next.isEnabled());
        assertTrue(next.performClick());
        assertTrue(toggle.performClick());
        assertEquals(activity.getText(R.string.drill_cross_walk_yours), toggle.getText());
      });
      if ("true".equals(InstrumentationRegistry.getArguments().getString("captureReview"))) {
        waitFor(scenario, R.id.wvDrillCube);
        capture(context, "cross-pair-review.png");
      }
    }
  }

  @Test
  public void reviewUsesTheChosenLanguageInToolbarLayoutAndDynamicControls() throws Exception {
    Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
    SharedPreferences languages = context.getSharedPreferences(Utils.LANGUAGE_PREFS_NAME, 0);
    SharedPreferences theme = PreferenceManager.getDefaultSharedPreferences(context);
    String previous = languages.getString(Utils.LANGUAGE_PREF_KEY, null);
    boolean hadTheme = theme.contains("timer_light_mode");
    boolean wasLight = theme.getBoolean("timer_light_mode", true);
    String scramble = "R U R' L' U' L B U B' L U L' D2";
    try {
      languages.edit().putString(Utils.LANGUAGE_PREF_KEY, "zh-CN").commit();
      for (boolean light : new boolean[] {true, false}) {
        theme.edit().putBoolean("timer_light_mode", light).commit();
        Intent intent = CrossDrillActivity.review(context, CrossFace.D, scramble, List.of("D2"),
            List.of("D2", "L", "U'", "L'"));
        try (ActivityScenario<CrossDrillActivity> scenario = ActivityScenario.launch(intent)) {
          waitFor(scenario, R.id.btCrossReviewWalk);
          scenario.recreate();
          waitFor(scenario, R.id.btCrossReviewWalk);
          scenario.onActivity(activity -> {
            assertEquals("十字求解器", activity.getTitle().toString());
            assertTrue(FormatterService.INSTANCE.formatDate(1767225600000L).contains("月"));
            assertEquals("打乱：" + scramble, text(activity, R.id.tvDrillCrossScramble));
            assertEquals("你的步骤", text(activity, R.id.tvCrossYoursLabel));
            assertEquals("重练本题", text(activity, R.id.btCrossReview));
            Spinner chooser = activity.findViewById(R.id.spCrossReviewPair);
            assertEquals("右前对", chooser.getItemAtPosition(1));
          });
          if ("true".equals(InstrumentationRegistry.getArguments().getString("captureReview"))) {
            scenario.onActivity(activity -> activity.findViewById(R.id.btCrossStepNext).performClick());
            waitFor(scenario, R.id.wvDrillCube);
            capture(context, light ? "cross-pair-review-light.png" : "cross-pair-review-dark.png");
          }
        }
      }
    } finally {
      languages.edit().putString(Utils.LANGUAGE_PREF_KEY, previous).commit();
      SharedPreferences.Editor reset = theme.edit();
      if (hadTheme) {
        reset.putBoolean("timer_light_mode", wasLight);
      } else {
        reset.remove("timer_light_mode");
      }
      reset.commit();
    }
  }

  private static String text(CrossDrillActivity activity, int id) {
    return activity.<TextView>findViewById(id).getText().toString();
  }

  private static void capture(Context context, String name) throws Exception {
    SystemClock.sleep(450); // The WebView commits its first rendered frame after becoming visible.
    Bitmap screenshot = InstrumentationRegistry.getInstrumentation().getUiAutomation().takeScreenshot();
    try (FileOutputStream output = new FileOutputStream(new File(context.getExternalCacheDir(), name))) {
      screenshot.compress(Bitmap.CompressFormat.PNG, 100, output);
    } finally {
      screenshot.recycle();
    }
  }

  private static void waitFor(ActivityScenario<CrossDrillActivity> scenario, int id) {
    long deadline = SystemClock.uptimeMillis() + 8000;
    AtomicBoolean visible = new AtomicBoolean();
    do {
      scenario.onActivity(activity -> visible.set(activity.findViewById(id).isShown()));
      if (visible.get()) {
        return;
      }
      SystemClock.sleep(50);
    } while (SystemClock.uptimeMillis() < deadline);
    assertTrue("Review controls did not appear", visible.get());
  }
}
