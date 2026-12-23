package com.cube.nanotimer.util.coach;

import com.cube.nanotimer.coach.CoachPayload;
import com.cube.nanotimer.smartcube.drill.DailyRun;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class PersonalCoachPracticeTest {
  @Test public void standingSetsLeaveDailyCasesAndLearnPllFirst() throws Exception {
    List<CoachPractice.Set> sets = CoachPractice.parse(PersonalCoachPractice.standing(payload(),
        Collections.emptyList(), Collections.singletonList("pll_t"), 1, 0));
    assertEquals(3, sets.size());
    assertEquals("f2l", sets.get(0).getFamily());
    assertEquals(4, sets.get(0).getCases().size());
    assertEquals(Collections.singletonList("pll_h"), sets.get(1).getCases());
    assertTrue(sets.get(2).isLearning());
    assertEquals(Collections.singletonList("pll_ua"), sets.get(2).getCases());
  }

  @Test public void dailyReviewTakesPriorityAndDoesNotDrillUnlearnedFocusCases() throws Exception {
    List<DailyRun.Block> blocks = DailyRun.parse(PersonalCoachPractice.daily(payload(),
        Collections.emptyList(), Arrays.asList("pll_h", "pll_ua"), 7_000));
    assertEquals(1, blocks.size());
    List<DailyRun.Entry> entries = blocks.get(0).getEntries();
    assertEquals(2, entries.size());
    assertEquals("pll_t", entries.get(0).getCode());
    assertEquals(DailyRun.REVIEW, entries.get(0).getReason());
    assertEquals(DailyRun.REVIEW_RUN, entries.get(0).getReps());
    assertEquals("pll_h", entries.get(1).getCode());
    assertEquals(DailyRun.FOCUS, entries.get(1).getReason());
  }

  private static CoachPayload payload() {
    return CoachPayload.parse("""
        {"schema_version":22,"puzzle":"3x3","method":"cfop",
         "families":[{"code":"f2l","count":100,"mean_ms":4800,"std_dev_ms":500,
                      "best_ms":3500,"rejection_rate":0}],
         "cases":[{"code":"pll_t","count":10,"mean_ms":2000,"time_lost_ms":4000,
                   "std_dev_ms":200,"best_ms":1400,"rejection_rate":0},
                  {"code":"pll_h","count":10,"mean_ms":1900,"time_lost_ms":3000,
                   "std_dev_ms":200,"best_ms":1300,"rejection_rate":0}],
         "case_recall":[{"code":"pll_t","seen_days_ago":2,"status":"needs_review"}],
         "known_cases":["pll_h"],"to_learn_cases":["oll_26","pll_ua"]}
        """);
  }
}
