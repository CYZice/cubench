package com.cube.nanotimer.util.coach;

import com.cube.nanotimer.coach.CaseRecall;
import com.cube.nanotimer.coach.CoachPayload;
import com.cube.nanotimer.coach.StepFigure;
import com.cube.nanotimer.drill.DrillSpec;
import com.cube.nanotimer.smartcube.drill.DailyRun;
import com.cube.nanotimer.step.F2lPairCases;
import com.cube.nanotimer.step.LastLayerAlgorithms;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Picks practice on the phone from the same figures as the upstream coach. */
final class PersonalCoachPractice {
  private static final List<String> FAMILIES = Arrays.asList("pll", "oll");
  private static final int PRACTICE_CASES = 4;
  private static final int DAILY_CASES = 6;
  private static final int DAILY_DURATION_MS = 3 * 60_000;

  private PersonalCoachPractice() {}

  /** Uses the existing stored practice-set format, so both modes use the same cards and drills. */
  static String standing(CoachPayload payload, Collection<String> learned,
      Collection<String> dailyCases, int groupId, long now) throws JSONException {
    JSONArray sets = new JSONArray();
    for (StepFigure family : payload.getFamilies()) {
      if ("f2l".equals(family.getCode())) {
        List<String> basic = F2lPairCases.basicCodes();
        Calendar day = Calendar.getInstance();
        day.setTimeInMillis(now);
        int start = day.get(Calendar.DAY_OF_YEAR) * PRACTICE_CASES % basic.size();
        List<String> pairs = new ArrayList<String>();
        for (int i = 0; i < PRACTICE_CASES; i++) {
          pairs.add(basic.get((start + i) % basic.size()));
        }
        DrillSpec drill = new DrillSpec(id(groupId, "f2l"), DrillSpec.Type.F2L_PAIR,
            DrillSpec.Delivery.VIRTUAL, pairs, DrillSpec.Selection.ROUND_ROBIN, 12, 0, null);
        addSet(sets, "f2l", drill);
        break;
      }
    }
    for (String family : FAMILIES) {
      List<String> costly = new ArrayList<String>();
      for (StepFigure figure : byCost(payload)) {
        String code = figure.getCode();
        if (code.startsWith(family + "_") && !dailyCases.contains(code)
            && !payload.getToLearnCases().contains(code)) {
          costly.add(code);
          if (costly.size() == PRACTICE_CASES) {
            break;
          }
        }
      }
      if (!costly.isEmpty()) {
        addSet(sets, family, new DrillSpec(id(groupId, family), DrillSpec.Type.CASE_EXECUTION,
            DrillSpec.Delivery.VIRTUAL, costly, DrillSpec.Selection.ROUND_ROBIN, 12, 0, null));
      }
    }
    for (String family : FAMILIES) {
      List<String> next = new ArrayList<String>();
      for (String code : payload.getToLearnCases()) {
        if (code.startsWith(family + "_") && !learned.contains(code)
            && LastLayerAlgorithms.dealsCase(code)) {
          next.add(code);
        }
      }
      if (!next.isEmpty()) {
        addSet(sets, family, DrillSpec.learning(id(groupId, "learn-" + family),
            DrillSpec.Type.CASE_EXECUTION, next, DrillSpec.Selection.ROUND_ROBIN,
            24, 5, Collections.<String, String>emptyMap(), null));
        break;
      }
    }
    return new JSONObject().put("sets", sets).toString();
  }

  private static void addSet(JSONArray sets, String family, DrillSpec drill) throws JSONException {
    sets.put(new JSONObject().put("family", family)
        .put("drill", new JSONObject(drill.toJson())));
  }

  /** Uses the existing stored daily format; the caller keeps today's queue once written. */
  static String daily(CoachPayload payload, Collection<String> learned,
      Collection<String> focus, long repMs) throws JSONException {
    List<CaseRecall> recall = payload.getCaseRecall();
    Map<String, JSONObject> candidates = new LinkedHashMap<String, JSONObject>();
    for (CaseRecall one : recall) {
      if (one.needsReview()) {
        addDaily(candidates, one.getCode(), DailyRun.REVIEW, DailyRun.REVIEW_RUN,
            one.getSlipDaysAgo(), one.getSlipKind(), null);
      }
    }
    for (CaseRecall one : recall) {
      if (!known(payload, learned, one.getCode())) {
        continue;
      }
      if (one.getSlipDaysAgo() != null && one.getSlips() > 0
          && (one.getCleanDaysAgo() == null || one.getSlipDaysAgo() < one.getCleanDaysAgo())) {
        addDaily(candidates, one.getCode(), DailyRun.SLIP, 2,
            one.getSlipDaysAgo(), one.getSlipKind(), null);
      }
      Long recent = one.getRecentRecognitionMs();
      Double usual = payload.value("cases." + one.getCode() + ".recognition_ms");
      if (recent != null && usual != null && recent - usual >= 300 && recent >= usual * 1.3) {
        addDaily(candidates, one.getCode(), DailyRun.PAUSE, 2, null, null, recent);
      }
      if (one.getSeenDaysAgo() >= CaseRecall.SLIP_DAYS) {
        addDaily(candidates, one.getCode(), DailyRun.DUE, 2, one.getSeenDaysAgo(), null, null);
      }
    }
    for (String code : focus) {
      if (known(payload, learned, code)) {
        addDaily(candidates, code, DailyRun.FOCUS, 2, null, null, null);
      }
    }
    for (StepFigure figure : byCost(payload)) {
      if (known(payload, learned, figure.getCode())) {
        addDaily(candidates, figure.getCode(), DailyRun.COST, 2, null, null, null);
      }
    }

    long remaining = Math.max(DailyRun.REVIEW_RUN, DAILY_DURATION_MS / Math.max(repMs, 1));
    int picked = 0;
    Map<String, JSONArray> families = new LinkedHashMap<String, JSONArray>();
    for (Map.Entry<String, JSONObject> candidate : candidates.entrySet()) {
      if (picked == DAILY_CASES) {
        break;
      }
      JSONObject entry = candidate.getValue();
      int reps = entry.getInt("reps");
      if (reps > remaining) {
        continue;
      }
      String family = candidate.getKey().substring(0, 3);
      JSONArray cases = families.get(family);
      if (cases == null) {
        cases = new JSONArray();
        families.put(family, cases);
      }
      cases.put(entry);
      remaining -= reps;
      picked++;
    }
    JSONArray blocks = new JSONArray();
    for (Map.Entry<String, JSONArray> family : families.entrySet()) {
      blocks.put(new JSONObject().put("family", family.getKey()).put("cases", family.getValue()));
    }
    return new JSONObject().put("blocks", blocks).toString();
  }

  private static void addDaily(Map<String, JSONObject> into, String code, String reason,
      int reps, Integer days, String slipKind, Long recognition) throws JSONException {
    if (LastLayerAlgorithms.dealsCase(code) && !into.containsKey(code)) {
      into.put(code, new JSONObject().put("code", code).put("reason", reason).put("reps", reps)
          .put("days", days).put("slip_kind", slipKind).put("recognition_ms", recognition));
    }
  }

  private static boolean known(CoachPayload payload, Collection<String> learned, String code) {
    return payload.getKnownCases().contains(code) || learned.contains(code);
  }

  private static List<StepFigure> byCost(CoachPayload payload) {
    List<StepFigure> figures = new ArrayList<StepFigure>();
    for (StepFigure figure : payload.getCases()) {
      if (LastLayerAlgorithms.dealsCase(figure.getCode())
          && figure.getTimeLostMs() != null && figure.getTimeLostMs() > 0) {
        figures.add(figure);
      }
    }
    figures.sort(Comparator.comparingLong((StepFigure figure) -> figure.getTimeLostMs())
        .reversed().thenComparing(StepFigure::getCode));
    return figures;
  }

  private static String id(int groupId, String set) {
    return DrillSpec.COACH_ID_PREFIX + "local-" + groupId + "-" + set;
  }
}
