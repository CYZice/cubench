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
  public void rankedF2lRendersAndLaunchesOnlyEligibleCases() {
    Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
    instrumentation.runOnMainSync(() -> {
      Context target = instrumentation.getTargetContext();
      android.content.res.Configuration config =
          new android.content.res.Configuration(target.getResources().getConfiguration());
      config.setLocale(java.util.Locale.SIMPLIFIED_CHINESE);
      Context context = new ContextThemeWrapper(target.createConfigurationContext(config),
          R.style.CubenchPracticeLightTheme);
      Options.INSTANCE.setContext(target);
      View root = LayoutInflater.from(context).inflate(R.layout.analysis_cases, null);
      List<String> launched = new ArrayList<>();
      AnalysisCases cases = new AnalysisCases(context, root, new AnalysisCases.Listener() {
        @Override public void onCasePicked(String code) {}
        @Override public void onFamilyPicked() {}
        @Override public void onRecommendedDrills(String family) {}
        @Override public void onLocalDrill(String family, List<String> codes) {
          launched.addAll(codes);
        }
      });
      List<StepStats> timed = Arrays.asList(
          new StepStats("pair_4", 14, 39200, 9800, 2300, 2900, 112000000),
          new StepStats("pair_7", 11, 27500, 5500, 1800, 2700, 70000000),
          new StepStats("pair_12", 12, 25200, 4800, 1700, 2400, 55000000),
          new StepStats("pair_1", 20, 28000, 6000, 1100, 1700, 40000000));
      cases.setFamily("f2l");
      cases.show(new MethodStatistics(timed, 24), timed, Collections.emptyList(),
          StepPalette.cfop(context), CubeMethod.CFOP);
      LinearLayout rows = root.findViewById(R.id.llCaseTableRows);
      View first = rows.getChildAt(0);
      TextView name = first.findViewById(R.id.tvCaseRowName);
      TextView primary = first.findViewById(R.id.tvCaseRowValueOne);
      TextView note = first.findViewById(R.id.tvCaseRowNote);
      assertEquals("F2L 4", name.getText().toString());
      assertEquals(context.getString(R.string.analysis_rank_seconds,
          new MethodStatistics(timed, 24).getTimeLostMs("pair_4") / 1000d),
          primary.getText().toString());
      assertTrue(note.getText().toString().contains(context.getString(R.string.analysis_rotation_none)));
      assertEquals(View.GONE, first.findViewById(R.id.tvCaseRowValueTwo).getVisibility());
      TextView action = root.findViewById(R.id.tvAnalysisRecommendedLabel);
      root.findViewById(R.id.llAnalysisRecommended).performClick();
      assertEquals(Arrays.asList("pair_4", "pair_7"), launched);
      assertEquals(context.getResources().getQuantityString(R.plurals.analysis_drill_ranked, 2, 2),
          action.getText().toString());
      int width = Math.round(366 * context.getResources().getDisplayMetrics().density);
      root.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
          View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
      root.layout(0, 0, width, root.getMeasuredHeight());
      root.getViewTreeObserver().dispatchOnPreDraw();
      Bitmap bitmap = Bitmap.createBitmap(width, Math.min(root.getHeight(), width * 2),
          Bitmap.Config.ARGB_8888);
      Canvas canvas = new Canvas(bitmap);
      canvas.drawColor(GUIUtils.themeColor(context, R.attr.timerPaper, R.color.white));
      root.draw(canvas);
      try (java.io.FileOutputStream file = target.openFileOutput("f2l-ranked-preview.png", 0)) {
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, file);
      } catch (java.io.IOException e) {
        throw new AssertionError(e);
      }
    });
  }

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
        @Override public void onLocalDrill(String family, List<String> codes) {}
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
      assertEquals(filter, filters.getChildAt(1));
      assertEquals(3, filters.getChildCount());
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
          @Override public void onLocalDrill(String family, List<String> codes) {}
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
