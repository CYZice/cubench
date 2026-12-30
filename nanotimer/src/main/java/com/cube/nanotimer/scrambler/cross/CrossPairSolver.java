package com.cube.nanotimer.scrambler.cross;

import com.cube.nanotimer.scrambler.randomstate.Move;
import com.cube.nanotimer.smartcube.cube.CubieCube;
import com.cube.nanotimer.smartcube.step.CFOPStepDetector.PairSlot;
import com.cube.nanotimer.smartcube.step.FaceTurns;
import java.util.Arrays;

/** Solves the four cross edges and one specified F2L pair, ignoring all other pieces. */
public final class CrossPairSolver {
  private static final Move[] MOVES = Move.values();
  private static final int BITS = 5;
  private static final int MASK = (1 << BITS) - 1;
  private static final int PATTERN_SIZE = 1 << (4 * BITS);
  private static final int MAX_DEPTH = 12;
  private static final int[][] EDGE_TURNS = new int[MOVES.length][24];
  private static final int[][] CORNER_TURNS = new int[MOVES.length][24];

  static {
    for (int turn = 0; turn < MOVES.length; turn++) {
      CubieCube cube = new CubieCube();
      FaceTurns.apply(cube, MOVES[turn].name);
      int[] cp = new int[8], co = new int[8], ep = new int[12], eo = new int[12];
      cube.toPermutation(cp, co, ep, eo);
      for (int slot = 0; slot < ep.length; slot++) {
        for (int o = 0; o < 2; o++) {
          EDGE_TURNS[turn][2 * ep[slot] + o] = 2 * slot + (eo[slot] + o) % 2;
        }
      }
      for (int slot = 0; slot < cp.length; slot++) {
        for (int o = 0; o < 3; o++) {
          CORNER_TURNS[turn][3 * cp[slot] + o] = 3 * slot + (co[slot] + o) % 3;
        }
      }
    }
  }

  private CrossPairSolver() {}

  /** First shortest route within the search bound, in the original scramble's frame. */
  public static String[] solve(String scramble, int[] crossEdges, PairSlot pair) {
    CubieCube cube = new CubieCube();
    FaceTurns.apply(cube, scramble);
    int[] cp = new int[8], co = new int[8], ep = new int[12], eo = new int[12];
    cube.toPermutation(cp, co, ep, eo);
    int startCross = 0;
    int homeCross = 0;
    for (int i = 0; i < 4; i++) {
      startCross |= placement(ep, eo, crossEdges[i], 2) << (i * BITS);
      homeCross |= (2 * crossEdges[i]) << (i * BITS);
    }
    int startPair = placement(ep, eo, pair.edge(), 2) | (placement(cp, co, pair.corner(), 3) << BITS);
    int homePair = 2 * pair.edge() | ((3 * pair.corner()) << BITS);
    // Each move must satisfy all three patterns. Together they cover the complete target;
    // the smaller pair patterns also account for interference with either half of the cross.
    byte[] cross = distances(homeCross, false);
    byte[] front = distances(pairPattern(homeCross, homePair, 0), true);
    byte[] back = distances(pairPattern(homeCross, homePair, 2 * BITS), true);
    for (int length = cross[startCross]; length <= MAX_DEPTH; length++) {
      String[] path = new String[length];
      if (search(startCross, startPair, cross, front, back, path, 0, -1)) {
        FaceTurns.apply(cube, String.join(" ", path));
        cube.toPermutation(cp, co, ep, eo);
        for (int edge : crossEdges) {
          if (ep[edge] != edge || eo[edge] != 0) {
            return null;
          }
        }
        return ep[pair.edge()] == pair.edge() && eo[pair.edge()] == 0
            && cp[pair.corner()] == pair.corner() && co[pair.corner()] == 0 ? path : null;
      }
    }
    return null;
  }

  private static boolean search(int cross, int pair, byte[] crossDistances, byte[] front,
      byte[] back, String[] path, int at, int previous) {
    int remaining = path.length - at;
    if (crossDistances[cross] > remaining || front[pairPattern(cross, pair, 0)] > remaining
        || back[pairPattern(cross, pair, 2 * BITS)] > remaining) {
      return false;
    }
    if (remaining == 0) {
      return true;
    }
    for (int turn = 0; turn < MOVES.length; turn++) {
      int face = turn / 3;
      // Identical faces combine; opposite turns commute, so only one order is needed.
      if (face == previous || (previous >= 0 && face / 2 == previous / 2 && face < previous)) {
        continue;
      }
      int nextPair = EDGE_TURNS[turn][pair & MASK] | (CORNER_TURNS[turn][pair >> BITS] << BITS);
      if (search(turn(cross, turn, false), nextPair, crossDistances, front, back, path, at + 1, face)) {
        path[at] = MOVES[turn].name;
        return true;
      }
    }
    return false;
  }

  private static int pairPattern(int cross, int pair, int shift) {
    return ((cross >> shift) & ((1 << (2 * BITS)) - 1)) | (pair << (2 * BITS));
  }

  private static byte[] distances(int home, boolean cornerLast) {
    byte[] distances = new byte[PATTERN_SIZE];
    Arrays.fill(distances, (byte) -1);
    int[] queue = new int[PATTERN_SIZE];
    int tail = 0;
    queue[tail++] = home;
    distances[home] = 0;
    for (int head = 0; head < tail; head++) {
      int state = queue[head];
      for (int turn = 0; turn < MOVES.length; turn++) {
        int next = turn(state, turn, cornerLast);
        if (distances[next] < 0) {
          distances[next] = (byte) (distances[state] + 1);
          queue[tail++] = next;
        }
      }
    }
    return distances;
  }

  private static int turn(int state, int move, boolean cornerLast) {
    int[] edge = EDGE_TURNS[move];
    int[] last = cornerLast ? CORNER_TURNS[move] : edge;
    return edge[state & MASK] | (edge[(state >> BITS) & MASK] << BITS)
        | (edge[(state >> (2 * BITS)) & MASK] << (2 * BITS))
        | (last[state >> (3 * BITS)] << (3 * BITS));
  }

  private static int placement(int[] perm, int[] orient, int piece, int orientations) {
    for (int slot = 0; slot < perm.length; slot++) {
      if (perm[slot] == piece) {
        return orientations * slot + orient[slot];
      }
    }
    throw new IllegalArgumentException("Missing piece " + piece);
  }
}
