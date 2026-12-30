package com.cube.nanotimer.util.helper;

import android.content.Context;
import android.preference.PreferenceManager;
import android.util.TypedValue;

import androidx.appcompat.view.ContextThemeWrapper;
import androidx.core.content.ContextCompat;

import com.cube.nanotimer.R;

/** The existing practice palette for full screens and their nested modal surfaces. */
public final class SurfaceTheme {
  private SurfaceTheme() {}

  public static boolean isLight(Context context) {
    return PreferenceManager.getDefaultSharedPreferences(context).getBoolean("timer_light_mode", true);
  }

  public static int screen(Context context) {
    return isLight(context) ? R.style.CubenchPracticeLightTheme : R.style.CubenchPracticeTheme;
  }

  public static Context content(Context context) {
    return new ContextThemeWrapper(context, screen(context));
  }

  public static int dialog(Context context) {
    return isLight(context) ? R.style.CubenchAnalysisFilterLightDialog : R.style.NanoTimerDialogTheme;
  }

  public static int sheet(Context context) {
    return isLight(context) ? R.style.CubenchLightBottomSheetTheme : R.style.NanoTimerBottomSheetTheme;
  }

  public static int drawable(Context context, int attribute) {
    TypedValue value = new TypedValue();
    context.getTheme().resolveAttribute(attribute, value, true);
    return value.resourceId;
  }

  public static int ink(Context context, int legacyColor) {
    if (!isLight(context)) {
      return ContextCompat.getColor(context, legacyColor);
    }
    int attribute;
    if (legacyColor == R.color.white || legacyColor == R.color.gray200) {
      attribute = R.attr.timerInk;
    } else if (legacyColor == R.color.secondary_text || legacyColor == R.color.gray400
        || legacyColor == R.color.gray600 || legacyColor == R.color.breakdown_chip_text) {
      attribute = R.attr.timerMutedInk;
    } else if (legacyColor == R.color.lightblue || legacyColor == R.color.color_accent
        || legacyColor == R.color.new_record) {
      attribute = R.attr.timerAccentInk;
    } else if (legacyColor == R.color.warning) {
      attribute = R.attr.timerWarningInk;
    } else if (legacyColor == R.color.green) {
      attribute = R.attr.timerReadyInk;
    } else if (legacyColor == R.color.danger_text || legacyColor == R.color.dnf_time || legacyColor == R.color.red) {
      attribute = R.attr.timerDangerInk;
    } else if (legacyColor == R.color.dialog_divider || legacyColor == R.color.gray700) {
      attribute = R.attr.timerDivider;
    } else {
      return ContextCompat.getColor(context, legacyColor);
    }
    return GUIUtils.themeColor(context, attribute, legacyColor);
  }
}
