package com.cube.nanotimer.gui.widget;

import android.app.Instrumentation;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.ColorDrawable;
import android.view.ContextThemeWrapper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.runner.AndroidJUnit4;

import com.cube.nanotimer.Options;
import com.cube.nanotimer.R;
import com.cube.nanotimer.gui.widget.AnalysisCases.SolutionFilter;
import com.cube.nanotimer.session.AlgorithmFigures;
import com.cube.nanotimer.session.MethodStatistics;
import com.cube.nanotimer.util.helper.GUIUtils;
import com.cube.nanotimer.util.view.FlowLayout;
import com.cube.nanotimer.util.view.KnowledgeRingView;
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
  public void solutionFiltersKeepUntimedMatchesReachableAndDoNotShowUnrelatedCases() {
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
      AlgorithmFigures figures = new AlgorithmFigures(57);
      figures.add("oll_21", false, 10, 7);
      figures.add("oll_45", false, 6, 6);
      figures.add("oll_27", true, 8, 8);
      cases.setAlgorithmFigures(Collections.singletonMap("oll", figures), false);
      cases.setSolutionFilter(SolutionFilter.NONSTANDARD);
      MethodStatistics statistics = new MethodStatistics(timed, 4);
      cases.show(statistics, timed, Collections.emptyList(),
          StepPalette.cfop(context), CubeMethod.CFOP);

      LinearLayout filters = root.findViewById(R.id.llAnalysisGroupFilter);
      View filter = root.findViewById(R.id.analysisSolutionFilter);
      LinearLayout rows = root.findViewById(R.id.llCaseTableRows);
      FlowLayout untimed = root.findViewById(R.id.flAnalysisRestCases);
      assertEquals(filter, filters.getChildAt(0));
      assertEquals(2, filters.getChildCount());
      assertTrue(filter.isSelected());
      assertEquals(View.GONE, root.findViewById(R.id.llAnalysisKnowledgeCard).getVisibility());
      assertEquals(1, rows.getChildCount());
      assertEquals(1, untimed.getChildCount());
      rows.getChildAt(0).performClick();
      untimed.getChildAt(0).performClick();
      assertEquals(Arrays.asList("oll_21", "oll_45"), picked);

      cases.setSolutionFilter(SolutionFilter.ALL);
      cases.show(statistics, timed, Collections.emptyList(), StepPalette.cfop(context),
          CubeMethod.CFOP);
      assertTrue(!root.findViewById(R.id.analysisSolutionFilter).isSelected());
      assertEquals(View.VISIBLE, root.findViewById(R.id.llAnalysisKnowledgeCard).getVisibility());
      assertEquals(2, rows.getChildCount());
      cases.setFamily("cross");
      cases.show(statistics, timed, Collections.emptyList(), StepPalette.cfop(context),
          CubeMethod.CFOP);
      assertEquals(View.GONE, root.findViewById(R.id.svAnalysisCaseFilters).getVisibility());
    });
  }

  @Test
  public void populatedCaseTablesAndRingFollowTheTheme() {
    Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
    instrumentation.runOnMainSync(() -> {
      for (int theme : new int[] {R.style.CubenchPracticeLightTheme, R.style.CubenchPracticeTheme}) {
        Context context = new ContextThemeWrapper(instrumentation.getTargetContext(), theme);
        Options.INSTANCE.setContext(instrumentation.getTargetContext());
        View root = LayoutInflater.from(context).inflate(R.layout.analysis_cases, null);
        AnalysisCases cases = new AnalysisCases(context, root, new AnalysisCases.Listener() {
          @Override public void onCasePicked(String code) {}
          @Override public void onFamilyPicked() {}
          @Override public void onRecommendedDrills(String family) {}
        });
        List<StepStats> timed = Arrays.asList(
            new StepStats("pll_t", 2, 4000, 1000, 1900, 2100, 8020000),
            new StepStats("pair_4", 2, 6000, 1200, 2900, 3100, 18020000));
        int ink = GUIUtils.themeColor(context, R.attr.timerInk, R.color.white);
        int muted = GUIUtils.themeColor(context, R.attr.timerMutedInk, R.color.secondary_text);
        LinearLayout rows = root.findViewById(R.id.llCaseTableRows);
        for (String family : Arrays.asList("pll", "f2l")) {
          cases.setFamily(family);
          cases.show(new MethodStatistics(timed, 4), timed, Collections.emptyList(),
              StepPalette.cfop(context), CubeMethod.CFOP);
          assertTrue(rows.getChildCount() > 0);
          TextView name = rows.getChildAt(0).findViewById(R.id.tvCaseRowName);
          assertEquals(ink, name.getCurrentTextColor());
          LinearLayout filter = root.findViewById(R.id.llAnalysisGroupFilter);
          TextView group = (TextView) filter.getChildAt(0);
          assertEquals(muted, group.getCurrentTextColor());
          TextView best = root.findViewById(R.id.tvCaseTableSortTwo);
          best.performClick();
          assertEquals(ink, best.getCurrentTextColor());

          if (family.equals("pll")) {
            LinearLayout keys = root.findViewById(R.id.llAnalysisKnowledgeKeys);
            View unseen = keys.getChildAt(keys.getChildCount() - 1)
                .findViewById(R.id.vAnalysisKeySwatch);
            int track = ((ColorDrawable) unseen.getBackground()).getColor();
            KnowledgeRingView ring = root.findViewById(R.id.vAnalysisKnowledgeRing);
            ring.layout(0, 0, 200, 200);
            Bitmap bitmap = Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888);
            ring.draw(new Canvas(bitmap));
            // The sample covers one PLL out of 21; the arc opposite noon is always unseen.
            assertEquals(track, bitmap.getPixel(100, 188));
            bitmap.recycle();
          }
        }
      }
    });
  }

}
