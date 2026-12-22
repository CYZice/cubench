package com.cube.nanotimer.gui.widget;

import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.cube.nanotimer.R;

/** A measured example that opens the existing case sheet or solve detail. */
public final class AnalysisReviewRows {

  private AnalysisReviewRows() {
  }

  public static View add(LinearLayout parent, CharSequence title, CharSequence detail,
      View.OnClickListener listener) {
    View row = LayoutInflater.from(parent.getContext())
        .inflate(R.layout.analysis_review_sample, parent, false);
    ((TextView) row.findViewById(R.id.tvReviewMeasurement)).setText(title);
    ((TextView) row.findViewById(R.id.tvReviewDate)).setText(detail);
    row.setOnClickListener(listener);
    parent.addView(row);
    return row;
  }
}
