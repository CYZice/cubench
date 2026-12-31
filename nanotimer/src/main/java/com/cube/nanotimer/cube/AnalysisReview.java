package com.cube.nanotimer.cube;

import com.cube.nanotimer.coach.CrossTurn;
import com.cube.nanotimer.coach.F2lRotationFigure;
import com.cube.nanotimer.coach.PairRotation;
import com.cube.nanotimer.vo.SolveTime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

/** Representative solves from the same window as the analysis, without replaying a solve again. */
public final class AnalysisReview {

  private static final int SAMPLE_LIMIT = 3;
  private int solves;
  private long waitMs;
  private long stopMs;
  private int crossExtra;
  private int crossOptimal;
  private final List<PairRotation> rotations = new ArrayList<>();
  private final Map<String, int[]> rotationCases = new HashMap<>();
  private final Map<String, int[]> looks = new HashMap<>();
  private F2lRotationFigure rotationFigure;
  private int aufCount;
  private long aufTime;
  private final int[] crossCounts = new int[4];
  private final List<CrossExample> crosses = new ArrayList<>();
  private final List<Pause> waits = new ArrayList<>();
  private final List<Pause> stops = new ArrayList<>();

  public static AnalysisReview read(List<SolveTime> solves, SolveReadings readings) {
    AnalysisReview review = new AnalysisReview();
    for (SolveTime solve : solves) {
      SolveReading reading = readings.readingOf(solve);
      if (!reading.isWhole()) {
        continue;
      }
      review.solves++;
      for (PairRotation pair : reading.getRotations()) {
        review.rotations.add(pair);
        if (pair.getCaseCode() != null) {
          int[] counts = review.rotationCases.computeIfAbsent(pair.getCaseCode(), key -> new int[2]);
          counts[0]++;
          if (pair.getRotations() > 0) counts[1]++;
        }
      }
      for (SolveReading.Execution step : reading.getExecutions()) {
        int algorithms = step.getAlgorithms();
        if (algorithms == 1 || algorithms == 2) {
          review.looks.computeIfAbsent(step.getFamily(), key -> new int[2])[algorithms - 1]++;
        }
      }
      Long auf = reading.getFinalAufMs();
      if (auf != null && auf >= 0) {
        review.aufCount++;
        review.aufTime += auf;
      }
      CrossTurn cross = reading.getCross();
      if (cross != null) {
        int extra = cross.getExtraMoves();
        review.crossCounts[cross.isXCross() ? 3 : extra == 0 ? 0 : extra <= 2 ? 1 : 2]++;
        review.crosses.add(new CrossExample(solve, cross));
        if (!cross.isXCross()) {
          review.crossExtra += extra;
          review.crossOptimal += cross.getOptimalMoves();
        }
      }
      Pause wait = null;
      Pause stop = null;
      boolean first = true;
      for (SolveReading.Turning step : reading.getTurnings()) {
        if (step.getMoves() == 0) {
          continue;
        }
        // The first move starts the timer; this section only compares waits inside the solve.
        if (!first) {
          review.waitMs += step.getEntryWaitMs();
          if (step.getEntryWaitMs() > (wait == null ? 0 : wait.millis)) {
            wait = new Pause(solve, step.getCode(), step.getEntryWaitMs());
          }
        }
        review.stopMs += step.getStopMs();
        if (step.getStopMs() > (stop == null ? 0 : stop.millis)) {
          stop = new Pause(solve, step.getCode(), step.getStopMs());
        }
        first = false;
      }
      if (wait != null) {
        review.waits.add(wait);
      }
      if (stop != null) {
        review.stops.add(stop);
      }
    }
    Comparator<Pause> longest = Comparator.comparingLong((Pause p) -> p.millis).reversed();
    review.waits.sort(longest);
    review.stops.sort(longest);
    review.rotationFigure = F2lRotationFigure.of(review.rotations, 1, 10, 5);
    return review;
  }

  public F2lRotationFigure getRotationFigure() {
    return rotationFigure;
  }

  public int rotationSamples(String code) {
    int[] counts = rotationCases.get(code);
    return counts == null ? 0 : counts[0];
  }

  public int rotatedPairs(String code) {
    int[] counts = rotationCases.get(code);
    return counts == null ? 0 : counts[1];
  }

  public int looks(String family, int algorithms) {
    int[] counts = looks.get(family);
    return counts == null ? 0 : counts[algorithms - 1];
  }

  public int getCrossOptimalMoves() {
    return crossOptimal;
  }

  public int getAufCount() {
    return aufCount;
  }

  public long getMeanAufMs() {
    return aufCount == 0 ? 0 : aufTime / aufCount;
  }

  public int getSolveCount() {
    return solves;
  }

  public long getMeanWaitMs() {
    return solves == 0 ? 0 : waitMs / solves;
  }

  public long getMeanStopMs() {
    return solves == 0 ? 0 : stopMs / solves;
  }

  public int getOrdinaryCrossCount() {
    return crossCounts[0] + crossCounts[1] + crossCounts[2];
  }

  public int getCrossExtraMoves() {
    return crossExtra;
  }

  public int[] getCrossCounts() {
    return crossCounts;
  }

  public List<CrossExample> getCrosses() {
    return Collections.unmodifiableList(crosses);
  }

  public List<Pause> getWaits() {
    return samples(waits);
  }

  public List<Pause> getStops() {
    return samples(stops);
  }

  private static <T> List<T> samples(List<T> ranked) {
    return ranked.subList(0, Math.min(SAMPLE_LIMIT, ranked.size()));
  }

  public static final class CrossExample {
    public final SolveTime solve;
    public final CrossTurn turn;

    private CrossExample(SolveTime solve, CrossTurn turn) {
      this.solve = solve;
      this.turn = turn;
    }
  }

  public static final class Pause {
    public final SolveTime solve;
    public final String stage;
    public final long millis;

    private Pause(SolveTime solve, String stage, long millis) {
      this.solve = solve;
      this.stage = stage;
      this.millis = millis;
    }
  }
}
