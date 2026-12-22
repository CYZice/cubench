package com.cube.nanotimer.util;

import com.cube.nanotimer.util.chart.ChartData;
import com.cube.nanotimer.util.chart.ChartUtils;
import com.cube.nanotimer.vo.SolveTime;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.JUnit4;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;

@RunWith(JUnit4.class)
public class GraphSmoothTest {

  @Test
  public void testSmooth() {
    List<ChartData> chartDataList = new ArrayList<ChartData>();
    chartDataList.add(new ChartData(0, 10));
    chartDataList.add(new ChartData(0, 20));
    chartDataList.add(new ChartData(0, 30));
    chartDataList.add(new ChartData(10, 40));
    chartDataList.add(new ChartData(0, 50));
    chartDataList.add(new ChartData(0, 60));

    List<ChartData> smoothed = ChartUtils.getSmoothedChartTimes(chartDataList);
    assertEquals(smoothed.size(), 6);
    float locDelta = 0.001f;
    assertEquals(0.0f, smoothed.get(0).getData(), locDelta);
    assertEquals(2.0f, smoothed.get(1).getData(), locDelta);
    assertEquals(2.0f, smoothed.get(2).getData(), locDelta);
    assertEquals(2.0f, smoothed.get(3).getData(), locDelta);
    assertEquals(2.0f, smoothed.get(4).getData(), locDelta);
    assertEquals(2.0f, smoothed.get(5).getData(), locDelta);
  }

  @Test
  public void testSmoothWithOneNonZeroTime() {
    List<ChartData> chartDataList = new ArrayList<ChartData>();
    for (int i = 0; i < 15; i++) {
      chartDataList.add(new ChartData(0, 10));
    }
    chartDataList.add(new ChartData(5, 40));
    for (int i = 0; i < 15; i++) {
      chartDataList.add(new ChartData(0, 10));
    }

    float locDelta = 0.001f;
    List<ChartData> smoothed = ChartUtils.getSmoothedChartTimes(chartDataList);
    assertEquals(smoothed.size(), 31);
    for (int i = 0; i < 13; i++) {
      assertEquals(0.0f, smoothed.get(i).getData(), locDelta);
    }
    for (int i = 13; i < 18; i++) {
      assertEquals(1.0f, smoothed.get(i).getData(), locDelta);
    }
    for (int i = 18; i < smoothed.size(); i++) {
      assertEquals(0.0f, smoothed.get(i).getData(), locDelta);
    }
  }

  @Test
  public void smoothedPointsKeepTheIdentityOfTheirCenterSolve() {
    List<ChartData> points = new ArrayList<>();
    for (int i = 0; i < 100; i++) {
      points.add(new ChartData(i, 20L * i, i * 3));
    }
    ChartData point = ChartUtils.getSmoothedChartTimes(points).get(10);
    assertEquals(60, point.getSolveIndex());
    assertEquals(400, point.getTimestamp());
  }

  @Test
  public void ao5UsesRawAttemptsAndKeepsTheIndexAfterInvalidWindows() {
    List<SolveTime> solves = solves(10000, 11000, -1, 12000, 13000, -1, 14000, 15000);
    List<ChartData> averages = ChartUtils.rollingAverages(solves, 5, false);
    assertEquals(2, averages.size());
    assertEquals(12000f, averages.get(0).getData(), 0f);
    assertEquals(4, averages.get(0).getSolveIndex());
    assertEquals(14000f, averages.get(1).getData(), 0f);
    assertEquals(7, averages.get(1).getSolveIndex());
  }

  @Test
  public void ao12IncludesPlusTwoAndBlindCountsSuccesses() {
    List<SolveTime> solves = solves(8000, 10000, 9000, 10000, 10000, 10000, 10000,
        10000, 10000, 10000, 10000, -1, 14000);
    solves.get(2).setPlusTwo(true, true);
    List<ChartData> sighted = ChartUtils.rollingAverages(solves, 12, false);
    assertEquals(10100f, sighted.get(0).getData(), 0f);
    assertEquals(11, sighted.get(0).getSolveIndex());
    List<ChartData> blind = ChartUtils.rollingAverages(solves, 12, true);
    assertEquals(1, blind.size());
    assertEquals(10100f, blind.get(0).getData(), 0f);
    assertEquals(12, blind.get(0).getSolveIndex());
  }

  private static List<SolveTime> solves(long... times) {
    List<SolveTime> solves = new ArrayList<>();
    for (long time : times) {
      SolveTime solve = new SolveTime();
      solve.setTime(time);
      solve.setTimestamp(solves.size());
      solves.add(solve);
    }
    return solves;
  }

}
