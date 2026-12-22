package com.cube.nanotimer.gui;

import android.app.Activity;
import android.app.ActivityOptions;
import android.content.Context;
import android.content.Intent;
import android.preference.PreferenceManager;
import android.util.TypedValue;
import android.view.View;

import com.cube.nanotimer.R;

/** Both primary screens stay in the same task when changing tabs. */
final class MainTabs {
  private MainTabs() {}

  static boolean isLight(Context context) {
    return PreferenceManager.getDefaultSharedPreferences(context).getBoolean("timer_light_mode", true);
  }

  static int color(Context context, int attribute) {
    TypedValue value = new TypedValue();
    context.getTheme().resolveAttribute(attribute, value, true);
    return value.data;
  }

  static final String EXTRA_STATISTICS = "showStatistics";

  static void bind(Activity activity, int selected, Runnable timer, Runnable history,
                   Runnable statistics) {
    bindTab(activity, R.id.tabTimer, selected, timer);
    bindTab(activity, R.id.tabHistory, selected, history);
    bindTab(activity, R.id.tabStatistics, selected, statistics);
  }

  private static void bindTab(Activity activity, int id, int selected, Runnable action) {
    View tab = activity.findViewById(id);
    tab.setSelected(id == selected);
    tab.setOnClickListener(id == selected ? null : v -> action.run());
  }

  @SuppressWarnings("deprecation")
  static void show(Activity activity, Intent intent) {
    intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_NO_ANIMATION);
    activity.startActivity(intent, ActivityOptions.makeCustomAnimation(activity, 0, 0).toBundle());
    // Some Android versions still animate the task change when the target already exists.
    activity.overridePendingTransition(0, 0);
  }
}
