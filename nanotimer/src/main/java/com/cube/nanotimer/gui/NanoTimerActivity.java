package com.cube.nanotimer.gui;

import android.content.Context;
import android.os.Bundle;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import android.view.MenuItem;
import com.cube.nanotimer.util.helper.SurfaceTheme;
import com.cube.nanotimer.App;
import com.cube.nanotimer.R;
import com.cube.nanotimer.util.helper.Utils;

/**
 * Base of every activity in the app.
 *
 * It claims {@link App} for itself on the way in, which is what makes the app survive a process
 * death. Android recreates whichever activity was on top, not the main screen, so an activity that
 * relied on an earlier one having started the app found a null service and died during onCreate.
 * The call is cheap when the app is already up: App only builds itself once.
 */
public class NanoTimerActivity extends AppCompatActivity {

  @Override
  protected void attachBaseContext(Context base) {
    // Resolve styles, drawables and custom-view colors from the same app preference,
    // even when Android itself is using the opposite appearance.
    getDelegate().setLocalNightMode(SurfaceTheme.isLight(base)
        ? AppCompatDelegate.MODE_NIGHT_NO : AppCompatDelegate.MODE_NIGHT_YES);
    super.attachBaseContext(Utils.localizedContext(base));
  }

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    applySystemBars();
    App.INSTANCE.setContext(this);

    ActionBar actionBar = getSupportActionBar();
    if (actionBar != null) {
      actionBar.setDisplayHomeAsUpEnabled(true);
    }
  }

  protected final void applyPracticeTheme() {
    setTheme(SurfaceTheme.screen(this));
  }

  private void applySystemBars() {
    boolean light = SurfaceTheme.isLight(this);
    WindowInsetsControllerCompat bars =
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
    bars.setAppearanceLightStatusBars(light);
    bars.setAppearanceLightNavigationBars(light);
  }

  @Override
  protected void onResume() {
    super.onResume();
    App.INSTANCE.setContext(this);
  }

  /**
   * Puts the layout up and asks for the window insets to be handed to it.
   *
   * Insets are dispatched only when they change, so a layout inflated when they did not gets none,
   * its {@code fitsSystemWindows} root no padding, and the screen sits under the status bar. The
   * screens that re-inflate on their own rotation land there coming back from the graph.
   */
  @Override
  public void setContentView(int layoutResID) {
    super.setContentView(layoutResID);
    ViewCompat.requestApplyInsets(getWindow().getDecorView());
  }

  @Override
  public boolean onOptionsItemSelected(MenuItem item) {
    switch (item.getItemId()) {
      case android.R.id.home:
        finish();
        break;
    }
    return super.onOptionsItemSelected(item);
  }

}
