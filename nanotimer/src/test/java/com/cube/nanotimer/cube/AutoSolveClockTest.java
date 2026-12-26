package com.cube.nanotimer.cube;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.cube.nanotimer.smartcube.model.CubeMove;
import com.cube.nanotimer.smartcube.model.Face;

import org.junit.Test;

public class AutoSolveClockTest {
  @Test
  public void delayedSolvedNotificationDoesNotExtendMoveTime() {
    AutoSolveClock clock = new AutoSolveClock();
    clock.onMove(move(10_000, 10_000L));
    clock.onStart(true);
    clock.onState(false);
    clock.onMove(move(19_455, 21_354L));
    assertEquals(Long.valueOf(9_455), clock.onState(true));
  }

  @Test
  public void manualStartAndUnstampedFinishKeepPhoneTime() {
    AutoSolveClock clock = new AutoSolveClock();
    clock.onMove(move(10_000, 10_000L));
    clock.onStart(false);
    clock.onMove(move(19_455, 21_354L));
    assertNull(clock.onState(true));

    clock.onMove(move(30_000, 30_000L));
    clock.onStart(true);
    clock.onState(false);
    clock.onMove(move(39_400, null));
    assertNull(clock.onState(true));
  }

  @Test
  public void snapshotAndReconnectionCannotReuseAnOldTimestamp() {
    AutoSolveClock clock = new AutoSolveClock();
    clock.onMove(move(10_000, 10_000L));
    clock.onStart(true);
    clock.onState(false);
    assertNull(clock.onState(true));
    clock.reset();
    clock.onMove(move(19_455, 21_354L));
    assertNull(clock.onState(true));
  }

  private static CubeMove move(long stamp, Long received) {
    return new CubeMove(Face.R, false, stamp, received);
  }
}
