package com.cube.nanotimer.gui.widget;

import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;

public class NanoTimerDialogFragment extends DialogFragment {
  /**
   * The fragment or activity that showed this dialog, as the callback it implements. Looked up
   * rather than passed in the arguments: Android saves those when the app goes to the background,
   * and a host in there is serialized whole, which crashes on its views.
   */
  protected <T> T host(Class<T> type) {
    Fragment parent = getParentFragment();
    return type.isInstance(parent) ? type.cast(parent) : type.cast(requireActivity());
  }

}
