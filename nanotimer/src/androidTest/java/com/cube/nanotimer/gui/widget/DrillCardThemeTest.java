package com.cube.nanotimer.gui.widget;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.ContextThemeWrapper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.cube.nanotimer.R;
import com.cube.nanotimer.util.helper.GUIUtils;

import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;

@RunWith(AndroidJUnit4.class)
public class DrillCardThemeTest {
  @Test
  public void emptyStatsAndPendingRepsUseThePracticePalette() {
    var instrumentation = InstrumentationRegistry.getInstrumentation();
    instrumentation.runOnMainSync(() -> {
      for (int theme : new int[] {R.style.CubenchPracticeLightTheme, R.style.CubenchPracticeTheme}) {
        Context context = new ContextThemeWrapper(instrumentation.getTargetContext(), theme);
        View card = LayoutInflater.from(context).inflate(R.layout.drill_card, null);
        TextView key = card.findViewById(R.id.tvDrillLiveMeanKey);
        TextView value = card.findViewById(R.id.tvDrillLiveMean);
        assertEquals(GUIUtils.themeColor(context, R.attr.timerMutedInk, R.color.secondary_text),
            key.getCurrentTextColor());
        assertEquals(GUIUtils.themeColor(context, R.attr.timerInk, R.color.white),
            value.getCurrentTextColor());

        DrillOutcomeStrip strip = card.findViewById(R.id.vDrillRepStrip);
        strip.setTimedReps(new long[0], 12, 0);
        strip.layout(0, 0, 960, 40);
        Bitmap rendered = Bitmap.createBitmap(960, 40, Bitmap.Config.ARGB_8888);
        strip.draw(new Canvas(rendered));
        assertEquals(GUIUtils.themeColor(context, R.attr.practiceTrack, R.color.hero_inset),
            rendered.getPixel(900, 20));
      }
    });
  }

  @Test
  public void planAndPracticeShareTheSameTextPalette() {
    var instrumentation = InstrumentationRegistry.getInstrumentation();
    instrumentation.runOnMainSync(() -> {
      for (int theme : new int[] {R.style.CubenchPracticeLightTheme, R.style.CubenchPracticeTheme}) {
        Context context = new ContextThemeWrapper(instrumentation.getTargetContext(), theme);
        View overview = LayoutInflater.from(context).inflate(R.layout.analysis_screen, null);
        TextView status = overview.findViewById(R.id.tvCoachPlanStatus);
        TextView body = overview.findViewById(R.id.tvCoachPlanStatusBody);
        TextView button = overview.findViewById(R.id.buCoachPlanStatus);
        assertEquals(GUIUtils.themeColor(context, R.attr.timerMutedInk, R.color.secondary_text),
            status.getCurrentTextColor());
        assertEquals(status.getCurrentTextColor(), body.getCurrentTextColor());
        TypedArray accent = context.obtainStyledAttributes(new int[] {R.attr.practiceOnAccent});
        try {
          assertEquals(accent.getColorStateList(0).getDefaultColor(), button.getCurrentTextColor());
        } finally {
          accent.recycle();
        }
      }
    });
  }
}
