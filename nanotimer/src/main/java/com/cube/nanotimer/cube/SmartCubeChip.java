package com.cube.nanotimer.cube;

import android.content.Context;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import com.cube.nanotimer.R;
import com.cube.nanotimer.smartcube.model.CubeBatteryListener;
import com.cube.nanotimer.smartcube.model.CubeConnection;
import com.cube.nanotimer.smartcube.model.CubeConnectionListener;

/**
 * Binds an app-bar chip view to the live {@link SmartCubeManager} state: taps open the
 * connect sheet, and the icon/battery reflect the connection. One per activity; call
 * {@link #bind} with the chip view (a menu action view or a custom action-bar view) and
 * {@link #start}/{@link #stop} from the activity's resume/pause.
 */
public class SmartCubeChip implements CubeConnectionListener, CubeBatteryListener {

  private final int connectedColor;
  private final int disconnectedColor;
  private final Runnable onClick;
  private MenuItem item;
  private MenuItem connectedOnlyItem;
  private View chip;
  private boolean suppressed;

  public SmartCubeChip(Context context, Runnable onClick) {
    this(onClick, ContextCompat.getColor(context, R.color.lightblue),
        ContextCompat.getColor(context, R.color.white));
  }

  public SmartCubeChip(Runnable onClick, int connectedColor, int disconnectedColor) {
    this.onClick = onClick;
    this.connectedColor = connectedColor;
    this.disconnectedColor = disconnectedColor;
  }

  public void bind(View chip) {
    bind(null, chip);
  }

  /**
   * Binds the chip to a menu item, so hiding it takes the item with it.
   *
   * <p>An action view that is GONE still leaves its item in the bar, holding the width the bar
   * gives every item. Hiding the item itself leaves the timer toolbar clear during a run.
   *
   * @param item the item the chip is the action view of, or null outside a menu
   */
  public void bind(MenuItem item, View chip) {
    this.item = item;
    this.chip = chip;
    if (chip != null) {
      chip.setOnClickListener(v -> onClick.run());
    }
    refresh();
  }

  /** An item beside the chip that is shown only while a cube is connected, or null for none. */
  public void setConnectedOnlyItem(MenuItem connectedOnlyItem) {
    this.connectedOnlyItem = connectedOnlyItem;
    refresh();
  }

  /** Force-hide the chip regardless of connection (e.g. while the timer is running). */
  public void setSuppressed(boolean suppressed) {
    this.suppressed = suppressed;
    refresh();
  }

  public void start() {
    SmartCubeManager.INSTANCE.addConnectionListener(this);
    SmartCubeManager.INSTANCE.addBatteryListener(this);
  }

  public void stop() {
    SmartCubeManager.INSTANCE.removeConnectionListener(this);
    SmartCubeManager.INSTANCE.removeBatteryListener(this);
  }

  @Override
  public void onConnection(CubeConnection connection) {
    refresh();
  }

  @Override
  public void onBattery(int level) {
    refresh();
  }

  private void refresh() {
    if (chip == null) {
      return;
    }
    ImageView icon = chip.findViewById(R.id.imgSmartCubeChip);
    TextView battery = chip.findViewById(R.id.tvSmartCubeChipBattery);
    boolean connected = SmartCubeManager.INSTANCE.isConnected();

    boolean visible = SmartCubeGate.ENABLED && !suppressed;
    chip.setVisibility(visible ? View.VISIBLE : View.GONE);
    if (item != null) {
      item.setVisible(visible);
    }
    if (connectedOnlyItem != null) {
      connectedOnlyItem.setVisible(visible && connected);
    }

    icon.setColorFilter(connected ? connectedColor : disconnectedColor);
    icon.setAlpha(connected ? 1f : 0.5f);

    Integer level = SmartCubeManager.INSTANCE.getBattery();
    Context context = chip.getContext();
    String label = context.getString(R.string.smart_cube_title);
    if (connected && level != null) {
      battery.setText(level + "%");
      battery.setTextColor(connectedColor);
      battery.setVisibility(View.VISIBLE);
      chip.setContentDescription(label + " · "
          + context.getString(R.string.smart_cube_connected_battery, level));
    } else {
      battery.setVisibility(View.GONE);
      chip.setContentDescription(label);
    }
  }
}
