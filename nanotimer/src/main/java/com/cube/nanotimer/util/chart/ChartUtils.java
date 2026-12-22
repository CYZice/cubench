package com.cube.nanotimer.util.chart;

import com.cube.nanotimer.session.TimesStatistics;
import com.cube.nanotimer.vo.SolveTime;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.List;

public class ChartUtils {

  public static List<ChartData> getSmoothedChartTimes(List<ChartData> chartData) {
    if (chartData == null || chartData.size() == 0) {
      return chartData;
    }
    int averageTimesCount = 2; // number of times to average together around each time (bigger will smooth out more)
    final int totalTimesToShow = 50; // maximum number of times to display (approximation, might be a bit more)
    final int timesToKeep = Math.max(1, chartData.size() / totalTimesToShow); // will keep 1 time for every timesToKeep times
    if (averageTimesCount < timesToKeep - 1) { // if too many times, adjust averageTimesCount to avoid losing times while averaging
      averageTimesCount = timesToKeep - 1;
    }
    List<ChartData> times = new ArrayList<ChartData>();
    for (int i = 0; i < chartData.size(); i += timesToKeep) {
      double total = 0;
      for (int j = (i - averageTimesCount); j < (i + averageTimesCount + 1); j++) {
        int dataIndex;
        if (j < 0) {
          dataIndex = 0;
        } else if (j >= chartData.size()) {
          dataIndex = chartData.size() - 1;
        } else {
          dataIndex = j;
        }
        total += chartData.get(dataIndex).getData();
      }
      float time = ((float) total) / ((averageTimesCount * 2) + 1);
      ChartData center = chartData.get(i);
      times.add(new ChartData(time, center.getTimestamp(), center.getSolveIndex()));
    }
    return times;
  }

  /** The solve order is oldest first; an average is plotted at the solve that ends its window. */
  public static List<ChartData> rollingAverages(List<SolveTime> solves, int count, boolean blind) {
    List<ChartData> result = new ArrayList<>();
    ArrayDeque<Long> window = new ArrayDeque<>(count);
    for (int i = 0; i < solves.size(); i++) {
      SolveTime solve = solves.get(i);
      if (blind && solve.isDNF()) {
        continue; // blind Ao12, like the statistics cards, counts successes
      }
      if (window.size() == count) {
        window.removeLast();
      }
      window.addFirst(solve.getTime()); // stored time already includes +2
      if (window.size() == count) {
        long average = new TimesStatistics(new ArrayList<>(window)).getAverageOf(count);
        if (average > 0) {
          result.add(new ChartData(average, solve.getTimestamp(), i));
        }
      }
    }
    return result;
  }

}
