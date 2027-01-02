package com.cube.nanotimer.smartcube.drill;

import com.cube.nanotimer.drill.DrillSpec;

import com.cube.nanotimer.smartcube.cube.CubieCube;
import com.cube.nanotimer.smartcube.model.CubeMove;
import com.cube.nanotimer.smartcube.model.Face;
import com.cube.nanotimer.smartcube.step.CFOPStepDetector;
import com.cube.nanotimer.smartcube.step.FaceTurns;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;

/**
 * The scramble defines a physical target. Planning and scoring start only after alignment.
 *
 * <p><b>Not {@link CubieCube#isSolved}.</b> That is what ends a last layer rep, and it is the wrong
 * question here: only four edges are being asked for and the other sixteen pieces are meant to be
 * left where the scramble put them. So the check is those four edges home and the right way up, and
 * everything the case drills carries over unchanged, the frame included: the cube reports its turns
 * against its own centres, and home is measured against those same centres.
 *
 * <p><b>A wrong cross cannot end itself, so it is announced.</b> There is no state that says "this
 * user believes they are finished", and waiting for one that never comes would leave a rep running
 * for good. {@link #declareFinished} is that announcement, and it produces a rep either way: a cross
 * that was not there is a result, not a rep that did not happen.
 *
 * <p><b>Moves are counted in HTM, not in quarter turns.</b> That is the metric the optimal handed
 * to {@link #setOptimalLength} is in, and a rep is scored on the difference between the two, so a
 * half turn counted as the two quarter turns the cube reports it as would put every cross
 * containing one a move over an optimal that spells it as one. Consecutive identical turns pair
 * off, as they do in the reconstruction's own folding, and nothing else does: {@code U U'} is two
 * turns that came to nothing, and calling that one move, or none, would flatter a fumble into a
 * shorter cross than the user found.
 *
 * <p>The scramble comes from outside. Generating one is the app's business and there is a good
 * generator over there already; what belongs here is only what a scramble is turned into.
 */
public final class CrossDrillSession {

  public enum Goal {
    CROSS(0), CROSS_PLUS_ONE(1), CF(4);

    private final int pairs;

    Goal(int pairs) {
      this.pairs = pairs;
    }
  }

  private static final long NOT_SHOWN = -1;

  /**
   * The four edges each face's cross is made of, as {@link CubieCube}'s own slot numbers (UR UF UL
   * UB DR DF DL DB FR FL BL BR). A face's cross edges are the four that face's quarter turn moves.
   */
  private static final int[][] CROSS_EDGES = {
    {0, 1, 2, 3},   // U: UR UF UL UB
    {4, 5, 6, 7},   // D: DR DF DL DB
    {2, 6, 9, 10},  // L: UL DL FL BL
    {0, 4, 8, 11},  // R: UR DR FR BR
    {1, 5, 8, 9},   // F: UF DF FR FL
    {3, 7, 10, 11}, // B: UB DB BL BR
  };

  private static final String FACE_ORDER = "UDLRFB";

  private final DrillSpec spec;
  private final Goal goal;
  private final boolean anyFace;
  private Face face;
  private final EnumSet<Face> eligible = EnumSet.noneOf(Face.class);
  private final EnumMap<Face, Long> firstCross = new EnumMap<>(Face.class);

  public static boolean hasCross(String facelets) {
    for (Face candidate : Face.values()) {
      if (CFOPStepDetector.isCrossDone(facelets, candidate)) {
        return true;
      }
    }
    return false;
  }
  private final List<CrossDrillRep> reps = new ArrayList<CrossDrillRep>();

  private CubieCube cube = new CubieCube();
  private String currentScramble;
  private boolean running;
  private final List<CubeMove> moves = new ArrayList<CubeMove>();
  private long firstMoveMs;
  private long lastMoveMs;
  private Long crossAtMs;
  private long shownAtMs = NOT_SHOWN;
  /** Host clock minus cube clock, from the last move that carried both. */
  private long clockSkewMs;
  private int optimalLength;
  private boolean planningExpired;

  public CrossDrillSession(DrillSpec spec) {
    this(spec, Goal.CROSS);
  }

  public CrossDrillSession(DrillSpec spec, Goal goal) {
    this(spec, goal, false);
  }

  public CrossDrillSession(DrillSpec spec, Goal goal, boolean anyFace) {
    if (spec.getType() != DrillSpec.Type.CROSS) {
      throw new IllegalArgumentException("Not a cross drill: " + spec.getType());
    }
    this.spec = spec;
    this.goal = goal;
    this.face = Face.valueOf(spec.getCrossFace());
    this.anyFace = anyFace;
  }

  public DrillSpec getSpec() {
    return spec;
  }

  /** The face the cross goes on, as its letter. */
  public String getFace() {
    return face.name();
  }

  /**
   * Deals a target. The screen calls {@link #markCaseShown} only after physical alignment.
   *
   * <p>Calling this again before a rep has finished simply replaces the scramble, which is what a
   * caller handed one whose cross was already built should do.
   */
  public boolean nextRep(String scramble) {
    if (isFinished()) {
      running = false;
      return false;
    }
    currentScramble = scramble;
    optimalLength = 0;
    running = true;
    restartScramble();
    return true;
  }

  /** A reconnect or state correction repeats this target without losing its computed optimum. */
  public void restartScramble() {
    face = Face.valueOf(spec.getCrossFace());
    cube = new CubieCube();
    FaceTurns.apply(cube, currentScramble);
    if (anyFace) {
      String start = cube.toFaceCube();
      firstCross.clear();
      eligible.clear();
      for (Face candidate : Face.values()) {
        if (!CFOPStepDetector.isCrossDone(start, candidate)) {
          eligible.add(candidate);
        }
      }
    }
    moves.clear();
    firstMoveMs = 0;
    lastMoveMs = 0;
    crossAtMs = null;
    shownAtMs = NOT_SHOWN;
    planningExpired = false;
  }

  /**
   * Stands a scramble up for looking at rather than as a rep: the cube as {@code turns} left it,
   * nothing timed or counted, and {@link #resetToStart} going back to the scramble.
   *
   * @param turns moves already made on it, in the cube's own frame, or null for the bare scramble
   */
  public void review(String scramble, String turns) {
    cube = new CubieCube();
    FaceTurns.apply(cube, scramble);
    FaceTurns.apply(cube, turns);
    currentScramble = scramble;
    running = false;
    moves.clear();
    optimalLength = 0;
  }

  /**
   * The scramble is now in front of the user, which is where the planning time runs from. A host
   * wall-clock timestamp, converted where it is read: a move is stamped on the cube's own clock,
   * and the two sit as far apart as that clock's fit to host time is out. See
   * {@link DrillSession#markCaseShown}.
   */
  public void markCaseShown(long hostMs) {
    shownAtMs = hostMs;
  }

  /** The planning limit ran out before the user turned anything. */
  public void markPlanningExpired() {
    planningExpired = true;
  }

  /**
   * The fewest moves this cross could have taken, once the search has found it. Handed in rather
   * than worked out here: the solver lives with the scrambler, and it runs while the user looks.
   *
   * <p>It can land after the rep it belongs to, since a cross solved in two moves takes less time
   * than a table being built, so a rep already finished takes it too. The caller is what says which
   * scramble an answer is for; nothing arrives here that belongs to another one.
   */
  public void setOptimalLength(int optimalLength) {
    this.optimalLength = optimalLength;
    if (!running && !reps.isEmpty()) {
      reps.get(reps.size() - 1).setOptimalLength(optimalLength);
    }
  }

  /**
   * Feeds one turn to the virtual cube. Turns made before the scramble was shown are dropped rather
   * than queued, so the two cubes stay in step.
   *
   * @return the finished rep if that turn built the cross, null while it is still going
   */
  public CrossDrillRep onMove(CubeMove move) {
    if (!running || shownAtMs == NOT_SHOWN) {
      return null;
    }
    if (move.getHostTimestampMs() != null) {
      clockSkewMs = move.getHostTimestampMs() - move.getCubeTimestampMs();
    }
    long at = move.getCubeTimestampMs();
    // Setup is consumed before this session. A batched first solve turn can predate UI delivery.
    if (moves.isEmpty() && at < shownOnCubeClock()) {
      shownAtMs = at + clockSkewMs;
    }
    if (moves.isEmpty()) {
      firstMoveMs = at;
    }
    moves.add(move);
    lastMoveMs = at;
    cube.applyMove(move.getFace(), move.isPrime());
    if (anyFace) {
      String position = cube.toFaceCube();
      Face completed = null;
      for (Face candidate : eligible) {
        if (!CFOPStepDetector.isCrossDone(position, candidate)) {
          continue;
        }
        if (!firstCross.containsKey(candidate)) {
          firstCross.put(candidate, at);
        }
        if (goal.pairs > 0 && CFOPStepDetector.slotsDoneCount(position, candidate) < goal.pairs) {
          continue;
        }
        // Break simultaneous finishes by the earliest cross, then the preferred grip.
        if (completed == null || firstCross.get(candidate) < firstCross.get(completed)
            || (candidate == face && firstCross.get(candidate).equals(firstCross.get(completed)))) {
          completed = candidate;
        }
      }
      if (completed == null) {
        return null;
      }
      face = completed;
      crossAtMs = firstCross.get(face);
      return complete();
    }
    boolean cross = isCrossBuilt();
    if (cross && crossAtMs == null) {
      crossAtMs = at;
    }
    return cross && hasTargetPairs() ? complete() : null;
  }

  /**
   * The user says they are finished. Ends the rep on whatever is really there, which for a cross
   * that was built is the same rep {@link #onMove} would have ended and for one that was not is the
   * only way the rep could ever end.
   *
   * @return the rep, or null when there is none running
   */
  public CrossDrillRep declareFinished() {
    return running && shownAtMs != NOT_SHOWN ? complete() : null;
  }

  /**
   * Turns the cube without timing anything, for the rep that is over: the user is trying the short
   * way they were shown, or seeing what their own extra move did, and the picture has to follow
   * their hands or there is nothing to see. Ignored while a rep is running, which is what
   * {@link #onMove} is for.
   */
  public void explore(CubeMove move) {
    if (!running) {
      cube.applyMove(move.getFace(), move.isPrime());
    }
  }

  /**
   * Puts the cube back to the scramble the rep started from, so the solution can be tried on it.
   *
   * <p>Only between reps, and that is the whole point of the restriction: the cube goes grey on the
   * first turn of a rep so that the cross is built from what was read, and a rewind mid-rep would
   * hand back the look the drill just took away.
   */
  public void resetToStart() {
    if (running) {
      return;
    }
    cube = new CubieCube();
    FaceTurns.apply(cube, currentScramble);
  }

  /** Whether the four edges of the drilled face are home and the right way up. */
  public boolean isCrossBuilt() {
    return (!anyFace || eligible.contains(face)) && CFOPStepDetector.isCrossDone(cube.toFaceCube(), face);
  }

  public boolean isGoalReached() {
    return isCrossBuilt() && hasTargetPairs();
  }

  private boolean hasTargetPairs() {
    return goal == Goal.CROSS
        || CFOPStepDetector.slotsDoneCount(cube.toFaceCube(), face) >= goal.pairs;
  }

  /**
   * The four edges this cross is made of, by the slot each one belongs in, for a screen that shows
   * those four and greys the rest.
   *
   * <p><b>The pieces, not where they are.</b> Which is a fact about the drawn cube rather than about
   * this class: the player owns one object per piece and moves it to wherever the piece sits, so a
   * mask names pieces and travels with them. Naming the occupied slots instead lights four
   * arbitrary edges, and only looks right on a solved cube, where the two readings agree.
   */
  public int[] getCrossEdges() {
    return CROSS_EDGES[FACE_ORDER.indexOf(getFace())].clone();
  }

  /** When the scramble went up, said in the clock the moves are stamped on. */
  private long shownOnCubeClock() {
    return shownAtMs - clockSkewMs;
  }

  private CrossDrillRep complete() {
    boolean built = isGoalReached();
    // On the cube's clock, not the host's: the turns are stamped on that one, and the offsets the
    // rep is stored with are measured from this.
    long shownAt = shownOnCubeClock();
    long planning = moves.isEmpty() ? 0 : Math.max(0, firstMoveMs - shownAt);
    long execution = moves.isEmpty() ? 0 : Math.max(0, lastMoveMs - firstMoveMs);
    long cross = crossAtMs == null ? execution : Math.max(0, crossAtMs - firstMoveMs);
    CrossDrillRep rep = new CrossDrillRep(getFace(), currentScramble,
        new ArrayList<CubeMove>(moves), shownAt, planning, execution, cross, halfTurnCount(moves),
        optimalLength, built, planningExpired);
    reps.add(rep);
    running = false;
    shownAtMs = NOT_SHOWN;
    return rep;
  }

  /** The virtual cube as it stands, for drawing. */
  public String getFacelets() {
    return cube.toFaceCube();
  }

  /** What the virtual cube was set up with. */
  public String getCurrentScramble() {
    return currentScramble;
  }

  /** Moves made in the rep so far, in the metric the optimal is measured in. */
  public int getMoveCount() {
    return halfTurnCount(moves);
  }

  /**
   * The moves of the rep as they are counted, for a screen that shows them: the quarter turn pairs
   * the metric folds into one half turn are written as that half turn, so a strip of them can never
   * disagree with the count beside it.
   */
  public List<String> getFoldedMoves() {
    return foldMoves(moves);
  }

  /** Quarter turns in HTM: an identical pair is the one half turn the cube reported as two. */
  private static int halfTurnCount(List<CubeMove> moves) {
    return foldMoves(moves).size();
  }

  /** The turns in notation, an identical consecutive pair written as the half turn it was. */
  static List<String> foldMoves(List<CubeMove> moves) {
    List<String> folded = new ArrayList<String>();
    for (int i = 0; i < moves.size(); i++) {
      CubeMove move = moves.get(i);
      boolean half = i + 1 < moves.size() && sameTurn(move, moves.get(i + 1));
      if (half) {
        i++;
      }
      folded.add(move.getFace().name() + (half ? "2" : move.isPrime() ? "'" : ""));
    }
    return folded;
  }

  private static boolean sameTurn(CubeMove a, CubeMove b) {
    return a.getFace() == b.getFace() && a.isPrime() == b.isPrime();
  }

  /** Whether a scramble is in front of the user, waiting to be turned or already being turned. */
  public boolean isRunning() {
    return running;
  }

  public List<CrossDrillRep> getReps() {
    return Collections.unmodifiableList(reps);
  }

  public boolean isFinished() {
    return reps.size() >= spec.getReps();
  }
}
