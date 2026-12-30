package com.cube.nanotimer.scrambler.cross;

import com.cube.nanotimer.drill.DrillSpec;
import com.cube.nanotimer.smartcube.cube.CubieCube;
import com.cube.nanotimer.smartcube.drill.CrossDrillSession;
import com.cube.nanotimer.smartcube.model.Face;
import com.cube.nanotimer.smartcube.step.CFOPStepDetector;
import com.cube.nanotimer.smartcube.step.CFOPStepDetector.PairSlot;
import com.cube.nanotimer.smartcube.step.FaceTurns;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class CrossPairSolverTest {
  @Test
  public void routesCompleteTheSelectedPairOnEveryCrossFace() {
    String scramble = "F2 L' R2 D' F2 D' B2 D2 B2 R2 U2 B' U F' L' B' D' B2 R' U";
    for (Face face : Face.values()) {
      CrossDrillSession session = new CrossDrillSession(
          DrillSpec.cross("check", face.name(), 1, 0, null));
      for (PairSlot pair : CFOPStepDetector.pairSlots(face)) {
        String[] route = CrossPairSolver.solve(scramble, session.getCrossEdges(), pair);
        assertNotNull(face + " " + pair.sides(), route);
        CubieCube cube = new CubieCube();
        FaceTurns.apply(cube, scramble);
        FaceTurns.apply(cube, String.join(" ", route));
        assertTrue(CFOPStepDetector.isCrossDone(cube.toFaceCube(), face));
        int[] cp = new int[8], co = new int[8], ep = new int[12], eo = new int[12];
        cube.toPermutation(cp, co, ep, eo);
        assertEquals(pair.corner(), cp[pair.corner()]);
        assertEquals(pair.edge(), ep[pair.edge()]);
        assertEquals(0, co[pair.corner()]);
        assertEquals(0, eo[pair.edge()]);
      }
    }
  }

  @Test
  public void aQuarterTurnAwayNeedsOneMove() {
    CrossDrillSession session = new CrossDrillSession(DrillSpec.cross("check", "D", 1, 0, null));
    assertEquals(1, CrossPairSolver.solve("D", session.getCrossEdges(),
        CFOPStepDetector.pairSlots(Face.D).get(0)).length);
  }
}
