package com.cube.nanotimer.gui.widget;

import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.runner.AndroidJUnit4;

import com.cube.nanotimer.Options;
import com.cube.nanotimer.cube.CaseFlags;
import com.cube.nanotimer.cube.SolveSolution;
import com.cube.nanotimer.vo.SolveStep;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;

@RunWith(AndroidJUnit4.class)
public class SolveReviewTest {
  @Test
  public void previewCountsOnlyUnmutedAlgorithmSuggestions() {
    Options.INSTANCE.setContext(InstrumentationRegistry.getInstrumentation().getTargetContext());
    // Known longer OLL 33 execution, also exercised by CaseExecutionsTest.
    String code = "oll_33";
    String stream = "R@200 U@400 R'@600 F'@800 U'@1000 F@1200 R@1400 U'@1600 R'@1800";
    List<SolveStep> steps = Collections.singletonList(
        new SolveStep(2, code, 0, 2000, Collections.emptyList()));
    SolveSolution solution = SolveSolution.from(stream, steps);
    String execution = solution.getSteps().get(0).getPartMoves(0);
    boolean wasMuted = CaseFlags.isMuted(code, execution);
    try {
      CaseFlags.setMuted(code, execution, false);
      assertEquals(1, HistoryDetailDialog.countAlgorithmSuggestions(steps, solution));
      CaseFlags.setMuted(code, execution, true);
      assertEquals(0, HistoryDetailDialog.countAlgorithmSuggestions(steps, solution));
    } finally {
      CaseFlags.setMuted(code, execution, wasMuted);
    }
  }
}
