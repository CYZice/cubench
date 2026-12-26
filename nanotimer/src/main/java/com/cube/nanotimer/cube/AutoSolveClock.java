package com.cube.nanotimer.cube;

import com.cube.nanotimer.smartcube.model.CubeMove;

/** Times a solve whose start and finish are both reported by cube turns. */
final class AutoSolveClock {
  private CubeMove pendingMove;
  private Long startMs;

  void onMove(CubeMove move) {
    pendingMove = move;
  }

  void onStart(boolean automatic) {
    startMs = automatic ? stampedTime(pendingMove) : null;
  }

  /** A state consumes the preceding turn; a later standalone snapshot cannot reuse it. */
  Long onState(boolean finishing) {
    Long finishMs = finishing ? stampedTime(pendingMove) : null;
    pendingMove = null;
    return startMs != null && finishMs != null && finishMs > startMs ? finishMs - startMs : null;
  }

  void reset() {
    startMs = null;
    pendingMove = null;
  }

  private static Long stampedTime(CubeMove move) {
    // Some recovered or batched turns carry no live receipt stamp. Keep the phone's timing
    // when an endpoint cannot be confirmed, rather than saving an estimated personal best.
    return move != null && move.getHostTimestampMs() != null ? move.getCubeTimestampMs() : null;
  }
}
