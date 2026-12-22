package com.cube.nanotimer.gui.widget;

import android.app.Instrumentation;
import android.content.Context;
import android.view.ContextThemeWrapper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;

import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.runner.AndroidJUnit4;

import com.cube.nanotimer.Options;
import com.cube.nanotimer.R;
import com.cube.nanotimer.session.MethodStatistics;
import com.cube.nanotimer.util.view.FlowLayout;
import com.cube.nanotimer.util.view.StepPalette;
import com.cube.nanotimer.vo.CubeMethod;
import com.cube.nanotimer.vo.StepStats;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class AnalysisCasesFilterTest {

  @Test
  public void nonstandardFilterKeepsUntimedCasesReachableAndCanBeCleared() {
    Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
    instrumentation.runOnMainSync(() -> {
      Context context = new ContextThemeWrapper(instrumentation.getTargetContext(),
          R.style.CubenchPracticeLightTheme);
      Options.INSTANCE.setContext(instrumentation.getTargetContext());
      View root = LayoutInflater.from(context).inflate(R.layout.analysis_cases, null);
      List<String> picked = new ArrayList<String>();
      AnalysisCases cases = new AnalysisCases(context, root, new AnalysisCases.Listener() {
        @Override
        public void onCasePicked(String code) {
          picked.add(code);
        }

        @Override public void onFamilyPicked() {}
        @Override public void onRecommendedDrills(String family) {}
      });
      List<StepStats> timed = Arrays.asList(
          new StepStats("oll_21", 2, 4000, 1000, 1900, 2100, 8020000),
          new StepStats("oll_27", 2, 6000, 1200, 2900, 3100, 18020000));
      cases.setFamily("oll");
      cases.filterNotStandard(Arrays.asList("oll_21", "oll_45"));
      cases.show(new MethodStatistics(timed, 4), timed, Collections.emptyList(),
          StepPalette.cfop(context), CubeMethod.CFOP);

      View clear = root.findViewById(R.id.clearAnalysisNonstandard);
      LinearLayout rows = root.findViewById(R.id.llCaseTableRows);
      FlowLayout untimed = root.findViewById(R.id.flAnalysisRestCases);
      assertEquals(View.VISIBLE, clear.getVisibility());
      assertEquals(View.GONE, root.findViewById(R.id.llAnalysisKnowledgeCard).getVisibility());
      assertEquals(1, rows.getChildCount());
      assertEquals(1, untimed.getChildCount());
      rows.getChildAt(0).performClick();
      untimed.getChildAt(0).performClick();
      assertEquals(Arrays.asList("oll_21", "oll_45"), picked);

      clear.performClick();
      assertEquals(View.GONE, clear.getVisibility());
      assertEquals(View.VISIBLE, root.findViewById(R.id.llAnalysisKnowledgeCard).getVisibility());
      assertEquals(2, rows.getChildCount());
      assertTrue(cases.getNotStandard().isEmpty());
    });
  }
}
