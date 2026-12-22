package com.cube.nanotimer.util.chart;

public class ChartData implements ChartDataContainer {

  private float data;
  private long timestamp;
  private final int solveIndex;

  public ChartData(float data, long timestamp) {
    this(data, timestamp, -1);
  }

  public ChartData(float data, long timestamp, int solveIndex) {
    this.data = data;
    this.timestamp = timestamp;
    this.solveIndex = solveIndex;
  }

  public float getData() {
    return data;
  }

  public long getTimestamp() {
    return timestamp;
  }

  public int getSolveIndex() {
    return solveIndex;
  }

  @Override
  public String toString() {
    return "ChartData{" +
      "data=" + data +
      ", timestamp=" + timestamp +
      '}';
  }

}
