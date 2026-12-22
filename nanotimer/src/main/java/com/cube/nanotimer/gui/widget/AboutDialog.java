package com.cube.nanotimer.gui.widget;

import android.app.AlertDialog;
import android.app.Dialog;
import android.app.Activity;
import android.os.Bundle;
import androidx.fragment.app.FragmentManager;
import android.view.View;
import android.widget.TextView;
import com.cube.nanotimer.R;
import com.cube.nanotimer.util.helper.Utils;

public class AboutDialog extends NanoTimerDialogFragment {

  public static AboutDialog newInstance() {
    return new AboutDialog();
  }

  @Override
  public Dialog onCreateDialog(Bundle savedInstanceState) {
    Activity activity = requireActivity();
    View v = activity.getLayoutInflater().inflate(R.layout.about_dialog, null);
    boolean updates = getResources().getBoolean(R.bool.github_updates_enabled);
    TextView version = v.findViewById(R.id.tvAppVersion);
    version.setText(getString(R.string.update_version, Utils.getAppVersion(activity)));
    if (updates) {
      v.findViewById(R.id.aboutUpdates).setVisibility(View.VISIBLE);
      ReleaseUpdate.bind(activity, v.findViewById(R.id.btAboutUpdate),
          v.findViewById(R.id.tvAboutUpdateStatus), v::isShown);
      // The update card shows the installed version as its initial status.
      version.setVisibility(View.GONE);
    }
    v.findViewById(R.id.tvAboutPrivacy).setOnClickListener(view -> Utils.openPrivacyPolicy(activity));
    TextView credits = v.findViewById(R.id.tvAboutCredits);
    credits.setText(getString(R.string.app_formerly_name) + "\n" + getString(R.string.dev_name)
        + " · " + getString(R.string.app_name_copyright) + "\n" + getString(R.string.app_license));

    AlertDialog dialog = new AlertDialog.Builder(activity, R.style.NanoTimerDialogTheme)
        .setView(v).create();
    dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
    dialog.setCanceledOnTouchOutside(true);

    return dialog;
  }

  @Override
  public void show(FragmentManager manager, String tag) {
    if (manager.findFragmentByTag(tag) == null) {
      super.show(manager, tag);
    }
  }

}
