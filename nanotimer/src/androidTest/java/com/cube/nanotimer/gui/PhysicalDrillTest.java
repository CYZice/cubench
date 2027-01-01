package com.cube.nanotimer.gui;

import android.graphics.Bitmap;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.view.View;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.cube.nanotimer.R;
import com.cube.nanotimer.cube.SmartCubeManager;
import com.cube.nanotimer.cube.TargetScrambleFollower;
import com.cube.nanotimer.drill.DrillSpec;
import com.cube.nanotimer.smartcube.SmartCube;
import com.cube.nanotimer.smartcube.cube.CubieCube;
import com.cube.nanotimer.smartcube.drill.CrossDrillSession;
import com.cube.nanotimer.smartcube.drill.DrillSession;
import com.cube.nanotimer.smartcube.model.CubeConnection;
import com.cube.nanotimer.smartcube.model.CubeMove;
import com.cube.nanotimer.smartcube.model.CubeState;
import com.cube.nanotimer.smartcube.model.Face;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class PhysicalDrillTest {
  private final Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
  private final SmartCubeManager manager = SmartCubeManager.INSTANCE;
  private final CubieCube hands = new CubieCube();
  private long time;
  private boolean installed;

  @Before
  public void connect() {
    assertEquals(CubeConnection.DISCONNECTED, manager.getConnection());
    assertNull(manager.getCurrentState());
    SmartCube input = (SmartCube) Proxy.newProxyInstance(SmartCube.class.getClassLoader(),
        new Class<?>[]{SmartCube.class}, (proxy, method, args) -> {
          if (method.getReturnType() == boolean.class) return false;
          if (method.getReturnType() == List.class) return List.of();
          return null;
        });
    installed = true;
    set("cube", input);
    set("connection", CubeConnection.READY);
    set("currentState", CubeState.SOLVED);
  }

  @After
  public void disconnect() {
    if (installed) {
      set("cube", null);
      set("connection", CubeConnection.DISCONNECTED);
      set("currentState", null);
    }
  }

  @Test
  public void crossWaitsForTheLastQuarterTurnAndScoresOnlyTheSolution() {
    for (CrossDrillSession.Goal goal : CrossDrillSession.Goal.values()) {
      Intent intent = new Intent(context, CrossDrillActivity.class)
          .putExtra(CrossDrillActivity.EXTRA_SPEC, DrillSpec.cross("test", "D", 1, 0, null).toJson())
          .putExtra(CrossDrillActivity.EXTRA_GOAL, goal)
          .putExtra(DrillScreenActivity.EXTRA_RECORDING, false)
          .putExtra("retryCrossScramble", "D2");
      try (ActivityScenario<CrossDrillActivity> scenario = ActivityScenario.launch(intent)) {
        awaitScramble(scenario, goal.name());
        scenario.onActivity(activity -> {
          CrossDrillSession session = get(activity, "session");
          View done = activity.findViewById(R.id.btDrillCrossDone);
          turn(activity, "D");
          assertTrue(activity.scrambling());
          assertFalse(done.isEnabled());
          assertEquals(0, session.getMoveCount());
          turn(activity, "D");
          assertFalse(goal + " " + session.getCurrentScramble() + " " + session.getFacelets()
              + " " + hands.toFaceCube(), activity.scrambling());
          assertTrue(done.isEnabled());
          assertEquals(0, session.getMoveCount());
          turn(activity, "D2");
          assertEquals(2, session.getReps().get(0).getMoves().size());
          assertEquals(100, session.getReps().get(0).getExecutionMs());
        });
      }
    }
  }

  @Test
  public void caseStartsFromUnsolvedCubeAndResetRequiresRealignment() {
    hands.applyMove(Face.L, false);
    set("currentState", new CubeState(hands.toFaceCube()));
    DrillSpec spec = new DrillSpec("test", DrillSpec.Type.CASE_EXECUTION,
        DrillSpec.Delivery.VIRTUAL, List.of("oll_37"), DrillSpec.Selection.ROUND_ROBIN, 2, 0, null);
    Intent intent = new Intent(context, DrillActivity.class)
        .putExtra(DrillActivity.EXTRA_SPEC, spec.toJson())
        .putExtra(DrillActivity.EXTRA_LAYER_FACE, "U")
        .putExtra(DrillScreenActivity.EXTRA_RECORDING, false);
    try (ActivityScenario<DrillActivity> scenario = ActivityScenario.launch(intent)) {
      awaitScramble(scenario, "case");
      scenario.onActivity(activity -> {
        DrillSession session = get(activity, "session");
        assertTrue(activity.<TextView>findViewById(R.id.tvDrillScramble).isShown());
        TargetScrambleFollower follower = get(activity, "follower");
        String[] path = follower.getScramble();
        turn(activity, "F");
        turn(activity, "F'");
        assertTrue(activity.scrambling());
        for (String move : path) turn(activity, move);
        assertFalse(activity.scrambling());
        assertTrue(session.getMovesSoFar().isEmpty());
        assertEquals(session.getFacelets(), hands.toFaceCube());
        turn(activity, "R");
        assertEquals(1, session.getMovesSoFar().size());
        assertTrue(activity.findViewById(R.id.btDrillReset).performClick());
        assertTrue(activity.scrambling());
        turn(activity, "R'");
        assertFalse(activity.scrambling());
        assertTrue(session.getMovesSoFar().isEmpty());
        assertTrue(session.getReps().isEmpty());
        String[] setup = session.getCurrentScramble().trim().split("\\s+");
        for (int i = setup.length - 1; i >= 0 && session.getCurrentCase() != null; i--) {
          String token = setup[i];
          turn(activity, token.endsWith("'") ? token.substring(0, 1)
              : token.endsWith("2") ? token : token + "'");
        }
        assertEquals(1, session.getReps().size());
        assertEquals(1, session.getReps().get(0).getResetCount());
      });
      awaitScramble(scenario, "next");
      scenario.onActivity(activity -> {
        DrillSession session = get(activity, "session");
        assertTrue(session.getMovesSoFar().isEmpty());
        assertTrue(activity.scrambling());
      });
    }
  }

  private void awaitScramble(ActivityScenario<? extends DrillScreenActivity> scenario, String name) {
    AtomicBoolean ready = new AtomicBoolean();
    long end = SystemClock.uptimeMillis() + 45000;
    while (!ready.get() && SystemClock.uptimeMillis() < end) {
      scenario.onActivity(activity -> {
        TargetScrambleFollower follower = get(activity, "follower");
        ready.set(activity.cubeReady && follower != null && !follower.needsPath());
      });
      if (!ready.get()) SystemClock.sleep(50);
    }
    assertTrue(ready.get());
    if ("true".equals(InstrumentationRegistry.getArguments().getString("captureDrill"))) {
      try {
        capture(context, "drill-" + name + ".png");
      } catch (Exception e) {
        throw new AssertionError(e);
      }
    }
    time = System.currentTimeMillis();
  }

  private static void capture(Context context, String name) throws Exception {
    SystemClock.sleep(2500); // The WebView commits its first rendered frame after becoming visible.
    Bitmap screenshot = InstrumentationRegistry.getInstrumentation().getUiAutomation().takeScreenshot();
    try (FileOutputStream output = new FileOutputStream(new File(context.getExternalCacheDir(), name))) {
      screenshot.compress(Bitmap.CompressFormat.PNG, 100, output);
    } finally {
      screenshot.recycle();
    }
  }

  private void turn(DrillScreenActivity activity, String token) {
    Face face = Face.valueOf(token.substring(0, 1));
    boolean prime = token.endsWith("'");
    for (int i = 0; i < (token.contains("2") ? 2 : 1); i++) {
      hands.applyMove(face, prime);
      CubeState state = new CubeState(hands.toFaceCube());
      set("currentState", state);
      activity.onMove(new CubeMove(face, prime, time += 100));
      activity.onState(state);
    }
  }

  private void set(String name, Object value) {
    try {
      Field field = SmartCubeManager.class.getDeclaredField(name);
      field.setAccessible(true);
      field.set(manager, value);
    } catch (ReflectiveOperationException e) {
      throw new AssertionError(e);
    }
  }

  @SuppressWarnings("unchecked")
  private static <T> T get(DrillScreenActivity screen, String name) {
    try {
      Class<?> owner = name.equals("follower") ? DrillScreenActivity.class : screen.getClass();
      Field field = owner.getDeclaredField(name);
      field.setAccessible(true);
      return (T) field.get(screen);
    } catch (ReflectiveOperationException e) {
      throw new AssertionError(e);
    }
  }
}
