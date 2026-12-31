package com.cube.nanotimer.gui;

import android.content.Context;
import android.preference.PreferenceManager;
import android.util.TypedValue;
import android.view.View;

import com.cube.nanotimer.R;

/** Shared tab styling and bindings for the main window. */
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

  static void bind(View root, int selected, Runnable timer, Runnable history,
                   Runnable statistics) {
    bindTab(root, R.id.tabTimer, selected, timer);
    bindTab(root, R.id.tabHistory, selected, history);
    bindTab(root, R.id.tabStatistics, selected, statistics);
  }

  private static void bindTab(View root, int id, int selected, Runnable action) {
    View tab = root.findViewById(id);
    tab.setSelected(id == selected);
    tab.setOnClickListener(id == selected ? null : v -> action.run());
  }

}
