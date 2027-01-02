package com.cube.nanotimer.gui;

import android.graphics.drawable.GradientDrawable;
import android.content.res.Configuration;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.LayoutInflater;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.cube.nanotimer.R;
import com.cube.nanotimer.cube.CubePath;
import com.cube.nanotimer.cube.CubePatternFormat;
import com.cube.nanotimer.util.helper.Utils;
import com.cube.nanotimer.cube.CubeStickering;
import com.cube.nanotimer.cube.SmartCubeManager;
import com.cube.nanotimer.gui.widget.CrossSolutionPanel;
import com.cube.nanotimer.gui.widget.DrillOutcomeStrip;
import com.cube.nanotimer.scrambler.ScramblerService;
import com.cube.nanotimer.scrambler.cross.CrossFace;
import com.cube.nanotimer.scrambler.cross.CrossFormatter;
import com.cube.nanotimer.scrambler.cross.CrossPairSolver;
import com.cube.nanotimer.scrambler.cross.CrossSolvers;
import com.cube.nanotimer.scrambler.cross.CrossSolvers.FaceSolutions;
import com.cube.nanotimer.smartcube.drill.CrossDrillRep;
import com.cube.nanotimer.smartcube.drill.CrossDrillSession;
import com.cube.nanotimer.smartcube.drill.CrossDrillSession.Goal;
import com.cube.nanotimer.drill.DrillSpec;
import com.cube.nanotimer.smartcube.cube.CubieCube;
import com.cube.nanotimer.smartcube.model.CubeMove;
import com.cube.nanotimer.smartcube.model.CubeOrientation;
import com.cube.nanotimer.smartcube.model.CubeRotation;
import com.cube.nanotimer.smartcube.model.CubeState;
import com.cube.nanotimer.smartcube.model.Face;
import com.cube.nanotimer.smartcube.step.CFOPStepDetector;
import com.cube.nanotimer.smartcube.step.CFOPStepDetector.PairSlot;
import com.cube.nanotimer.smartcube.step.FaceTurns;
import com.cube.nanotimer.util.FormatterService;
import com.cube.nanotimer.util.view.DrillRepFlourish;
import com.cube.nanotimer.util.view.DrillRepParts;
import com.cube.nanotimer.util.view.DrillSplitBarView;
import com.cube.nanotimer.util.view.StepPalette;
import com.cube.nanotimer.vo.CubeType;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Ordinary drills accept a scrambled cube on entry, then guide each new setup from the hands.
 * A retry instead targets the specified position and bottom. Only the actual finish determines
 * which face to score, highlight and replay in a neutral drill.
 */
public class CrossDrillActivity extends DrillScreenActivity {

  /** The drill to run, as its JSON text. */
  public static final String EXTRA_SPEC = "drillSpec";
  public static final String EXTRA_GOAL = "crossGoal";
  private static final String EXTRA_RETRY_SCRAMBLE = "retryCrossScramble";
  private static final String EXTRA_REVIEW_PAIR = "reviewCrossPair";
  private static final String EXTRA_REVIEW_PAIR_TURNS = "reviewPairTurns";
  private static final String EXTRA_SOLVE_REVIEW = "solveReview";
  private static final String EXTRA_MISSED = "missedCross";
  private static final String EXTRA_RETRY_RECORDING = "retryCrossRecording";
  /** A scramble to look at rather than drill: its shortest crosses walkable, and no rep dealt. */
  public static final String EXTRA_REVIEW_SCRAMBLE = "reviewScramble";
  /** The cross a solve turned on that scramble, in the cube's own frame, or absent for none. */
  public static final String EXTRA_REVIEW_TURNS = "reviewTurns";

  /**
   * What a finished rep came to. Named as one thing because the screen has to say it in three places
   * at once and they must not be able to disagree: the beat over the cube, the verdict beside the
   * count, and the badge.
   */
  private enum Verdict {
    /** Announced finished with the cross not there, which is the only way a wrong one ends. */
    MISSED,
    /** Built, and there was no shorter way. What the drill is for. */
    OPTIMAL,
    /** Built, and there was a shorter way. A finish, and not the one that was being practised. */
    LONGER,
    /** Built, and the search that says which of the two it was has not landed yet. */
    UNSCORED
  }

  /**
   * How long the user may stop turning, mid-rep, before the screen says what it can see. Long
   * enough not to talk over somebody thinking, short enough to answer the question they are asking
   * themselves when they stop, which is "is that it?".
   */
  private static final long STALLED_MS = 3500;

  /** How many scrambles to refuse for having their cross already built before taking one anyway. */
  private static final int MAX_DEAL_ATTEMPTS = 5;

  /** The step family the summary takes its colour from. */
  private static final String CROSS_FAMILY = "cross";

  /**
   * How long a stepped turn takes to draw. Several times the speed the cube is mirrored at, which
   * is set so the drawn cube is never seen lagging the hands and is far too fast to follow: a move
   * you are being shown has to be watchable, and one that is over before the eye finds the face
   * only leaves a cube that changed.
   */
  private static final int STEP_TURN_MS = 280;

  /**
   * And a half turn, which is twice as far to go. Not twice as long: an R2 drawn over the time two
   * turns take reads as two turns rather than as the one it is.
   */
  private static final int STEP_HALF_TURN_MS = 380;

  private final CrossSolvers solvers = new CrossSolvers();
  private final Handler handler = new Handler(Looper.getMainLooper());

  private CrossDrillSession session;
  private Goal goal = Goal.CROSS;
  private long executionStartedAt;
  private CrossFace face;
  /** What this drill is called, for the summary once the bar that named it has gone. */
  private String label;

  private boolean scoring;
  private boolean summaryRequested;
  /** Which rep a search belongs to, so one that lands late is dropped rather than shown. */
  private int repSeq;
  private boolean neutral;
  private boolean waitingForState;

  private TextView tvStatus;
  /** The status line's pill, which gives way to the split between reps. */
  private View statusPill;
  private DrillSplitBarView repSplit;
  /** The whole rep line, since the beat scales it. */
  private View lastRepRow;
  private Button btDone;
  private Button btReview;
  private Spinner pairPicker;
  private TextView reviewMessage;
  private Button btReviewWalk;
  private int reviewRequest;
  private TextView tvScramble;
  private CrossSolutionPanel panel;
  private View repWash;
  private View repBadge;

  /**
   * The verdict the beat on screen was played for, or null before there has been one. A search that
   * lands after its own rep turns an unscored finish into a scored one, and the beat that is owed
   * has to be able to tell that from a beat it has already played.
   */
  private Verdict beatPlayed;

  /**
   * Whether the cube has been turned since the rep ended. The ways are walked on the same cube the
   * beat washes over, so a beat that arrives late has to give way: covering the moves the user has
   * just asked to be shown is worse than not celebrating at all.
   */
  private boolean exploring;

  /** Between reps: the cube stands finished and the button takes the next scramble. */
  private boolean betweenReps;

  /** The scramble shown only to be looked at, or null for a drill. */
  private String reviewScramble;
  private String reviewTurns;
  private String reviewPairTurns;

  /**
   * The screen as a viewer of one scramble: the cube standing on the scramble, the cross
   * {@code turns} built and the shortest ways under it to step through. No rep, nothing recorded, and no cube needed.
   *
   * @param turns the cross as turned, in the cube's own frame, or null for none
   */
  public static Intent review(Context context, CrossFace face, String scramble,
      List<String> turns) {
    Intent intent = new Intent(context, CrossDrillActivity.class);
    intent.putExtra(EXTRA_SPEC, DrillSpec.cross("local-cross-review", face.name(), 1, 0, null).toJson());
    intent.putExtra(EXTRA_RECORDING, false);
    intent.putExtra(EXTRA_REVIEW_SCRAMBLE, scramble);
    if (turns != null && !turns.isEmpty()) {
      intent.putExtra(EXTRA_REVIEW_TURNS, TextUtils.join(" ", turns));
    }
    return intent;
  }

  public static Intent review(Context context, CrossFace face, String scramble,
      List<String> crossTurns, List<String> pairTurns) {
    Intent intent = review(context, face, scramble, crossTurns);
    if (pairTurns != null && !pairTurns.isEmpty()) {
      intent.putExtra(EXTRA_REVIEW_PAIR_TURNS, String.join(" ", pairTurns));
    }
    return intent;
  }

  public static Intent solveReview(Context context, CrossFace face, String scramble,
      List<String> crossTurns, List<String> pairTurns) {
    return review(context, face, scramble, crossTurns, pairTurns)
        .putExtra(EXTRA_SOLVE_REVIEW, true);
  }

  private boolean isSolveReview() {
    return getIntent().getBooleanExtra(EXTRA_SOLVE_REVIEW, false);
  }

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setContentView(R.layout.crossdrill_screen);
    bindDrillScreen();

    tvStatus = findViewById(R.id.tvDrillCrossStatus);
    statusPill = findViewById(R.id.drillStatusPill);
    repSplit = findViewById(R.id.vDrillRepSplit);
    lastRepRow = findViewById(R.id.llDrillLastRep);
    btDone = findViewById(R.id.btDrillCrossDone);
    btReview = findViewById(R.id.btCrossReview);
    pairPicker = findViewById(R.id.spCrossReviewPair);
    reviewMessage = findViewById(R.id.tvCrossReviewMessage);
    btReviewWalk = findViewById(R.id.btCrossReviewWalk);
    tvScramble = findViewById(R.id.tvDrillCrossScramble);
    bindScramble(tvScramble);
    panel = findViewById(R.id.crossSolutionPanel);
    repWash = findViewById(R.id.drillRepWash);
    repBadge = findViewById(R.id.tvDrillCrossBadge);
    fitToOrientation();

    btDone.setOnClickListener(new View.OnClickListener() {
      @Override
      public void onClick(View v) {
        if (betweenReps) {
          nextRep();
        } else {
          declareFinished();
        }
      }
    });
    // The panel turns the cube rather than doing it itself: the drawn cube and the session's own
    // are one picture, and only this screen holds both.
    panel.setListener(new CrossSolutionPanel.Listener() {
      @Override
      public void onSolutionMove(String notation) {
        turnExploring(notation);
      }

      @Override
      public void onRewind() {
        backToStart();
      }
    });
    findViewById(R.id.btDrillDone).setOnClickListener(new View.OnClickListener() {
      @Override
      public void onClick(View v) {
        finish();
      }
    });

    DrillSpec spec;
    try {
      spec = DrillSpec.fromJson(getIntent().getStringExtra(EXTRA_SPEC));
      Goal requestedGoal = (Goal) getIntent().getSerializableExtra(EXTRA_GOAL);
      goal = requestedGoal == null ? Goal.CROSS : requestedGoal;
      neutral = !getIntent().hasExtra(EXTRA_REVIEW_SCRAMBLE)
          && !getIntent().hasExtra(EXTRA_RETRY_SCRAMBLE);
      session = new CrossDrillSession(spec, goal, neutral);
      face = CrossFace.valueOf(spec.getCrossFace());
    } catch (RuntimeException e) {
      session = null; // half-read is not runnable, and nothing may take it for a drill in progress
      showUnavailable(getString(R.string.drill_spec_unreadable));
      return;
    }
    // Before the first rep: the panel writes the user's own moves in this frame from their first
    // turn, which is long before there is a solution to show.
    panel.setCrossFace(face);
    reviewScramble = getIntent().getStringExtra(EXTRA_REVIEW_SCRAMBLE);
    String specLabel = spec.getLabel();
    label = reviewScramble != null ? getString(isSolveReview() ? R.string.cross_solve_review : R.string.cross_solver)
        : specLabel != null ? specLabel : getString(R.string.drill_cross_title);
    setTitle(label);
    initRecording(spec);
    reviewTurns = getIntent().getStringExtra(EXTRA_REVIEW_TURNS);
    reviewPairTurns = getIntent().getStringExtra(EXTRA_REVIEW_PAIR_TURNS);

    startWhenCubeConnected();
  }

  @Override
  protected void startDrill() {
    if (reviewScramble != null) {
      showReview();
    } else if (getIntent().hasExtra(EXTRA_RETRY_SCRAMBLE)) {
      String scramble = getIntent().getStringExtra(EXTRA_RETRY_SCRAMBLE);
      session.nextRep(scramble);
      showScramble();
    } else {
      nextRep();
    }
  }

  @Override
  protected boolean opensWithoutCube() {
    return reviewScramble != null;
  }

  /**
   * The scramble laid out as a rep's end is, with nothing of the drill around it: no progress, no
   * strip, no button. The cube stands on the scramble, ready for the shortest to be walked on it.
   */
  private void showReview() {
    betweenReps = true;
    session.review(reviewScramble, reviewTurns);
    session.resetToStart();
    showScrambleText(reviewScramble);
    cube.setState(CubePatternFormat.format(session.getFacelets()));
    cube.setStickering(CubeStickering.crossAndCentres(session.getCrossEdges()));
    findViewById(R.id.llDrillCrossProgress).setVisibility(View.GONE);
    findViewById(R.id.vDrillRepStrip).setVisibility(View.GONE);
    btDone.setVisibility(View.GONE);
    statusPill.setVisibility(View.GONE);
    lastRepRow.setVisibility(View.GONE); // until the shortest is known to set the solve against
    panel.setYourMoves(reviewTurnList());
    setupReviewPicker();
    if (!isSolveReview()) {
      btReview.setText(getText(R.string.drill_cross_retry));
      btReview.setVisibility(View.VISIBLE);
      btReview.setOnClickListener(v -> retryReview());
    }
  }

  private void setupReviewPicker() {
    List<PairSlot> slots = CFOPStepDetector.pairSlots(Face.valueOf(face.name()));
    String[] labels = new String[slots.size() + 1];
    labels[0] = getString(R.string.drill_cross_only);
    for (int i = 0; i < slots.size(); i++) {
      String sides = slots.get(i).sides().toUpperCase(java.util.Locale.ROOT);
      String first = CrossFormatter.moveOnBottom(face, sides.substring(0, 1));
      String second = CrossFormatter.moveOnBottom(face, sides.substring(1));
      String both = first + second;
      int label = both.contains("F")
          ? both.contains("R") ? R.string.drill_cross_pair_fr : R.string.drill_cross_pair_fl
          : both.contains("R") ? R.string.drill_cross_pair_br : R.string.drill_cross_pair_bl;
      labels[i + 1] = getString(label);
    }
    ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
        android.R.layout.simple_spinner_item, labels);
    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
    pairPicker.setAdapter(adapter);
    pairPicker.setVisibility(View.VISIBLE);
    int firstPair = getIntent().getIntExtra(EXTRA_REVIEW_PAIR, -1);
    if (firstPair < 0 && reviewPairTurns != null && !isSolveReview()) {
      firstPair = finishedPair(face, reviewScramble, reviewPairTurns);
    }
    pairPicker.setSelection(firstPair + 1);
    pairPicker.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
      @Override
      public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
        selectReviewRoute(position == 0 ? null : slots.get(position - 1));
      }

      @Override
      public void onNothingSelected(AdapterView<?> parent) {}
    });
  }

  private void selectReviewRoute(PairSlot pair) {
    int request = ++reviewRequest;
    panel.hideSolutions();
    String ownRoute = reviewPairTurns != null && (pair != null || reviewTurns == null)
        ? reviewPairTurns : reviewTurns;
    List<String> ownTurns = turnList(ownRoute);
    panel.setYourMoves(ownTurns);
    btReviewWalk.setVisibility(View.GONE);
    backToStart();
    cube.setStickering(pair == null ? CubeStickering.crossAndCentres(session.getCrossEdges())
        : CubeStickering.pair(pair.corner(), pair.edge()));
    lastRepRow.setVisibility(View.GONE);
    reviewMessage.setText(R.string.cross_solving);
    reviewMessage.setVisibility(View.VISIBLE);
    int[] crossEdges = session.getCrossEdges();
    new Thread(() -> {
      FaceSolutions cross = pair == null ? solvers.solveFace(face, reviewScramble) : null;
      String[] route = pair == null ? null : CrossPairSolver.solve(reviewScramble, crossEdges, pair);
      runOnUiThread(() -> {
        if (request != reviewRequest || isFinishing() || isDestroyed()) {
          return;
        }
        reviewMessage.setVisibility(View.GONE);
        if (cross != null) {
          if (reviewTurns != null && !getIntent().getBooleanExtra(EXTRA_MISSED, false)) {
            showReviewLine(cross.length);
          }
          panel.showSolutionsAtStart(cross.solutions, cross.length);
          if (!cross.solutions.isEmpty() && reviewTurns != null) {
            showWalkToggle(cross.solutions.get(0), ownTurns);
          }
        } else if (route != null) {
          panel.showRouteAtStart(route, getText(route.length == 0
              ? R.string.drill_cross_route_already_done : R.string.drill_cross_suggested_route));
          showWalkToggle(route, ownTurns);
        } else {
          reviewMessage.setText(R.string.drill_cross_route_not_found);
          reviewMessage.setVisibility(View.VISIBLE);
        }
      });
    }).start();
  }

  private void showWalkToggle(String[] suggested, List<String> yours) {
    if (yours.isEmpty()) {
      return;
    }
    btReviewWalk.setVisibility(View.VISIBLE);
    btReviewWalk.setText(getText(pairPicker.getSelectedItemPosition() == 0
        ? R.string.drill_cross_play : R.string.drill_cross_walk_yours));
    btReviewWalk.setSelected(false);
    btReviewWalk.setOnClickListener(v -> {
      boolean walkYours = !v.isSelected();
      v.setSelected(walkYours);
      backToStart();
      panel.setYourMoves(walkYours ? null : yours);
      if (walkYours && pairPicker.getSelectedItemPosition() == 0) {
        panel.playRoute(yours.toArray(new String[0]), getText(R.string.drill_cross_panel_you));
      } else if (!walkYours && pairPicker.getSelectedItemPosition() == 0) {
        selectReviewRoute(null);
        return;
      } else {
        panel.showRouteAtStart(walkYours ? yours.toArray(new String[0]) : suggested,
            getText(walkYours ? R.string.drill_cross_panel_you : R.string.drill_cross_suggested_route));
      }
      btReviewWalk.setText(getText(walkYours ? R.string.drill_cross_walk_suggested
          : R.string.drill_cross_walk_yours));
    });
  }

  private void retryReview() {
    Intent retry = new Intent(this, CrossDrillActivity.class);
    boolean cross = pairPicker.getSelectedItemPosition() == 0;
    retry.putExtra(EXTRA_GOAL, cross ? Goal.CROSS : Goal.CROSS_PLUS_ONE);
    retry.putExtra(EXTRA_RECORDING, getIntent().getBooleanExtra(EXTRA_RETRY_RECORDING, true));
    retry.putExtra(EXTRA_RETRY_SCRAMBLE, reviewScramble);
    retry.putExtra(EXTRA_SPEC, DrillSpec.cross(
        (cross ? "local-cross-" : "local-cross_plus_one-") + face.name().toLowerCase(
        java.util.Locale.ROOT), face.name(), 1, 0, getString(cross ? R.string.drill_cross_title : R.string.drill_cross_plus_one)).toJson());
    startActivity(retry);
    finish();
  }

  private void openRepReview(CrossDrillRep rep, List<String> turns) {
    CrossFace bottom = CrossFace.valueOf(rep.getFace());
    Intent intent = goal == Goal.CROSS
        ? review(this, bottom, rep.getScramble(), turns)
        : review(this, bottom, rep.getScramble(), null, turns);
    intent.putExtra(EXTRA_MISSED, !rep.isBuilt());
    intent.putExtra(EXTRA_RETRY_RECORDING, getIntent().getBooleanExtra(EXTRA_RECORDING, true));
    if (goal == Goal.CROSS_PLUS_ONE && rep.isBuilt()) {
      intent.putExtra(EXTRA_REVIEW_PAIR,
          finishedPair(bottom, rep.getScramble(), String.join(" ", turns)));
    }
    startActivity(intent);
  }

  private List<String> reviewTurnList() {
    return turnList(reviewTurns);
  }

  private static int finishedPair(CrossFace face, String scramble, String turns) {
    CubieCube end = new CubieCube();
    FaceTurns.apply(end, scramble);
    FaceTurns.apply(end, turns);
    Face bottom = Face.valueOf(face.name());
    return CFOPStepDetector.isCrossDone(end.toFaceCube(), bottom)
        ? CFOPStepDetector.firstDonePair(end.toFaceCube(), bottom) : -1;
  }

  private static List<String> turnList(String turns) {
    return turns == null ? Collections.emptyList() : Arrays.asList(turns.trim().split("\\s+"));
  }

  /** The solve's cross against the shortest, the way a rep's own line reads. */
  private String movesText(int count) {
    return count == 1 ? getString(R.string.drill_cross_one_move)
        : getString(R.string.drill_cross_rep_moves, count);
  }

  private void showReviewLine(int optimal) {
    int turned = reviewTurnList().size();
    if (turned == 0 || optimal <= 0) {
      return;
    }
    int extra = turned - optimal;
    lastRepRow.setVisibility(View.VISIBLE);
    setLastRep(extra <= 0 ? getString(R.string.drill_cross_verdict_optimal)
            : getString(R.string.drill_cross_verdict_extra, extra),
        extra <= 0 ? R.color.green_soft : R.color.warning,
        movesText(turned), R.color.white, false,
        getString(R.string.drill_cross_review_yours));
    fitCountToRow();
  }

  @Override
  protected void onDestroy() {
    super.onDestroy();
    handler.removeCallbacksAndMessages(null);
    DrillRepFlourish.cancel(repWash, lastRepRow, repBadge);
  }

  @Override
  public void onConfigurationChanged(Configuration newConfig) {
    super.onConfigurationChanged(newConfig);
    fitToOrientation();
    renderScramble();
  }

  /**
   * The count and the button are smaller on its side, where the reading column is short. Set here
   * because a rotation does not recreate this screen, so the layout's sizes are not re-read.
   */
  private void fitToOrientation() {
    setRepValueSize(getResources().getDimension(R.dimen.drill_cross_count_size));
    btDone.getLayoutParams().height =
        getResources().getDimensionPixelSize(R.dimen.drill_cross_button_height);
    btDone.requestLayout();
  }

  /** On the bare ground in its pool of shadow, like the other drills' cubes. */
  @Override
  protected boolean standsOnMat() {
    return true;
  }

  @Override
  protected boolean isDrillRunning() {
    return session != null && reviewScramble == null; // a viewer has nothing to pause or sum up
  }

  /** A cross announced finished without being there is a rep, but not a solved one. */
  @Override
  protected boolean hasSolvedRep() {
    for (CrossDrillRep rep : session.getReps()) {
      if (rep.isBuilt()) {
        return true;
      }
    }
    return false;
  }

  @Override
  protected void onCubeBack() {
    if (waitingForState) {
      chooseStart(SmartCubeManager.INSTANCE.getCurrentState());
    } else if (!betweenReps && session.isRunning()) {
      restartTarget(SmartCubeManager.INSTANCE.getCurrentState());
    }
  }

  @Override
  public void onMove(CubeMove move) {
    if (finished || session == null || reviewScramble != null) {
      return;
    }
    if (followMove(move) || !cubeReady || (!betweenReps && !session.isRunning())) {
      return;
    }
    // The rep is over but the cube is still theirs to turn: this is where they try the short way,
    // or find out what their own extra move did. Nothing is timed and nothing is scored.
    if (!session.isRunning()) {
      exploring = true;
      cube.addMove(move.getNotation());
      session.explore(move);
      panel.onCubeTurned(move.getNotation()); // walks the shown way when it is the next move of it
      return;
    }
    boolean first = session.getMoveCount() == 0;
    cube.addMove(move.getNotation());
    CrossDrillRep rep = session.onMove(move);
    if (first) {
      btDone.setEnabled(true);
      btDone.setAlpha(1f);
      handler.removeCallbacks(planningTick);
      handler.removeCallbacks(planningRanOut);
      tvScramble.setVisibility(View.INVISIBLE);
    }
    if (rep != null) {
      onRepFinished(rep); // which brings the colours back, so greying first would only flicker
      return;
    }
    if (first && goal != Goal.CROSS_PLUS_ONE) {
      if (goal == Goal.CROSS) {
        cube.setStickering(CubeStickering.allGrey());
      } else {
        executionStartedAt = SystemClock.elapsedRealtime();
        executionTick.run();
      }
    }
    if (first && goal == Goal.CROSS_PLUS_ONE) {
      statusPill.setVisibility(View.GONE);
    }
    panel.setYourMoves(session.getFoldedMoves());
    if (goal != Goal.CROSS) {
      return;
    }
    showStatus(getString(R.string.drill_cross_moves, session.getMoveCount()));
    armStalledHint();
  }

  /** The user says they are finished. A cross that is really there ends the same way either way. */
  private void declareFinished() {
    CrossDrillRep rep = session.declareFinished();
    if (rep != null) {
      onRepFinished(rep);
    }
  }

  private void onRepFinished(CrossDrillRep rep) {
    face = CrossFace.valueOf(rep.getFace());
    panel.setCrossFace(face);
    cube.setHold(restingRotation());
    updateHeadingBetweenReps();
    recorder.record(rep);
    handler.removeCallbacks(planningTick);
    handler.removeCallbacks(executionTick);
    handler.removeCallbacks(planningRanOut);
    handler.removeCallbacks(stalledHint);
    betweenReps = true;
    tvScramble.setVisibility(View.GONE);
    lastRepRow.setVisibility(View.VISIBLE);
    statusPill.setVisibility(View.GONE); // the split under the count says what it used to
    showRepStrip(session.getReps().size() - 1);

    // The cross comes back and nothing else does. Every rep ends looking like the one thing the
    // drill was about, whether it was found the short way or the long one, and the four edges stay
    // lit through whatever is turned next so their own extra move can be seen undoing it.
    showGoalStickers();
    panel.setYourMoves(session.getFoldedMoves()); // including the move that ended the rep
    showLastRep(rep);
    // Before the ways go up rather than after: the beat reads the rep, and nothing it reads should
    // be able to change because of what putting a solution on screen happens to do.
    playRepBeat(rep);
    if (goal == Goal.CROSS && rep.isBuilt()) {
      btDone.setEnabled(false);
      btDone.setText(R.string.cross_solving);
      scoreCross(rep);
    } else {
      setNextLabel();
    }
    if (goal != Goal.CF && rep.getMoveCount() > 0) {
      btReview.setText(goal == Goal.CROSS ? R.string.drill_cross_replay : R.string.drill_cross_see_route);
      btReview.setVisibility(View.VISIBLE);
      btReview.setOnClickListener(v -> openRepReview(rep, rep.getFoldedMoves()));
    }
  }

  private void setNextLabel() {
    btDone.setEnabled(true);
    btDone.setText(session.isFinished() ? R.string.drill_cross_summary_button : R.string.drill_cross_next);
  }

  /**
   * Puts the scramble back as it was dealt, so the short way can be turned on it and watched. The
   * only rewind this drill has, and only between reps: mid-rep it would hand back the look the cube
   * going grey just took away.
   */
  private void backToStart() {
    exploring = true;
    session.resetToStart();
    cube.setState(CubePatternFormat.format(session.getFacelets()));
  }

  /**
   * Turns both cubes by one move of a way the user is walking. The drawn cube takes the move whole,
   * since a half turn drawn as two quarters reads as a stutter; the session takes the quarter turns
   * a cube would have reported, which is the only thing it is ever fed.
   *
   * <p>Drawn slowly, unlike every other move this screen draws: this one is being shown rather than
   * mirrored, and nobody's hands are waiting for it.
   */
  private void turnExploring(String notation) {
    exploring = true;
    cube.addMove(notation, notation.endsWith("2") ? STEP_HALF_TURN_MS : STEP_TURN_MS);
    for (String quarter : CrossSolutionPanel.quartersOf(notation)) {
      session.explore(new CubeMove(Face.valueOf(quarter.substring(0, 1)),
          quarter.endsWith("'"), System.currentTimeMillis()));
    }
  }

  /**
   * Cross on the bottom, which is the one frame this screen reads in: the panel writes both its
   * rows there, behind the very rotation returned here. A cube let go of and left square would
   * spell the same turn the other way round from the moves under it.
   *
   * <p>A D cross is already there and stands square. Only where the cube is <em>not</em> following
   * a grip: a mirror stands where the hands do, whatever frame the moves are written in.
   */
  @Override
  protected CubeOrientation restingRotation() {
    CubeRotation rotation = CubeRotation.byNotation(CrossFormatter.rotationPrefix(face));
    return rotation == null ? null : rotation.quaternion();
  }

  /** Cross on the bottom, so the face opposite it is held on top. */
  @Override
  protected char straightenUpFace() {
    return face == null ? 0 : face.opposite().name().charAt(0);
  }

  private void nextRep() {
    handler.removeCallbacks(executionTick);
    betweenReps = false;
    cancelScramble();
    btDone.setEnabled(false);
    btDone.setAlpha(0.45f);
    btReview.setVisibility(View.GONE);
    tvScramble.setVisibility(View.GONE);
    beatPlayed = null;
    exploring = false;
    DrillRepFlourish.cancel(repWash, lastRepRow, repBadge); // a beat cut short by a quick Next
    // The verdict belonged to the cross that is over. Left up, "That was not the cross" reads as a
    // verdict on the scramble about to be dealt.
    clearLastRep();
    // Taken away rather than emptied: a row holding its place under the cube for the length of a
    // rep is a band of nothing where the eye goes looking for the cube.
    lastRepRow.setVisibility(View.GONE);
    statusPill.setVisibility(View.VISIBLE);
    panel.clear();
    btDone.setText(R.string.drill_cross_reading);
    if (session.isFinished()) {
      showSummary();
      return;
    }
    showStatus(getString(R.string.drill_cross_dealing));
    face = CrossFace.D; // Fixed centre frame until the user establishes a bottom.
    panel.setCrossFace(face);
    if (session.getReps().isEmpty()) {
      chooseStart(SmartCubeManager.INSTANCE.getCurrentState());
    } else {
      dealScramble(0);
    }
  }

  private static boolean allCrossesBuilt(String position) {
    for (Face candidate : Face.values()) {
      if (!CFOPStepDetector.isCrossDone(position, candidate)) {
        return false;
      }
    }
    return true;
  }

  private void chooseStart(CubeState state) {
    waitingForState = state == null;
    if (waitingForState) {
      return;
    }
    String position = state.getFacelets();
    if (state.isSolved() || allCrossesBuilt(position)) {
      dealScramble(0);
      return;
    }
    // Reconstruct an equivalent setup only for scoring and replay. Never ask the
    // user to turn it. If the hands moved during the search, use the latest snapshot.
    int seq = ++repSeq;
    cube.setState(CubePatternFormat.format(position));
    cube.setStickering(CubeStickering.allShown());
    new Thread(() -> {
      CubieCube start = new CubieCube();
      start.fromFacelet(position);
      String[] path = CubePath.between(new CubieCube(), start);
      runOnUiThread(() -> {
        if (seq != repSeq || finished || isFinishing() || isDestroyed()) {
          return;
        }
        CubeState current = SmartCubeManager.INSTANCE.getCurrentState();
        if (current == null || !position.equals(current.getFacelets())) {
          chooseStart(current);
        } else if (path == null) {
          showUnavailable(getString(R.string.drill_cross_state_failed));
        } else {
          String scramble = String.join(" ", path);
          session.nextRep(scramble);
          showScramble();
        }
      });
    }).start();
  }

  /**
   * Fetches a scramble off the UI thread and puts it up, redealing one whose cross happens to be
   * there already, since that is a rep of nothing. Bounded because a scrambler handing back nothing
   * would otherwise redeal for ever.
   */
  private void dealScramble(final int attempt) {
    final int seq = ++repSeq;
    new Thread(new Runnable() {
      @Override
      public void run() {
        final String scramble = nextScramble();
        runOnUiThread(new Runnable() {
          @Override
          public void run() {
            if (seq != repSeq || finished || isFinishing()) {
              return;
            }
            // No scramble to be had ends the drill where it stands rather than hanging on one:
            // the reps already done are the result, which is the rule everything else here follows.
            if (scramble == null || !session.nextRep(scramble)) {
              showSummary();
              return;
            }
            if (CrossDrillSession.hasCross(session.getFacelets())) {
              if (attempt < MAX_DEAL_ATTEMPTS) {
                dealScramble(attempt + 1);
              } else {
                showSummary();
              }
              return;
            }
            showScramble();
          }
        });
      }
    }).start();
  }

  private String nextScramble() {
    String[] scramble = ScramblerService.INSTANCE.getScramble(CubeType.THREE_BY_THREE, null);
    if (scramble == null) {
      return null;
    }
    StringBuilder sb = new StringBuilder();
    for (String move : scramble) {
      sb.append(sb.length() == 0 ? "" : " ").append(move);
    }
    return sb.toString();
  }

  private void showScramble() {
    setProgress(session.getReps().size() + 1, session.getSpec().getReps());
    showRepStrip(session.getReps().size());

    prepareScramble(SmartCubeManager.INSTANCE.getCurrentState());
  }

  private void showScrambleText(String scramble) {
    tvScramble.setText(getString(R.string.drill_cross_scramble_notation, scramble));
    tvScramble.setVisibility(View.VISIBLE);
  }

  private void restartTarget(CubeState state) {
    handler.removeCallbacks(executionTick);
    handler.removeCallbacks(planningRanOut);
    handler.removeCallbacks(stalledHint);
    handler.removeCallbacks(planningTick);
    session.restartScramble();
    panel.clear();
    prepareScramble(state);
  }

  private void prepareScramble(CubeState state) {
    btDone.setEnabled(false);
    btDone.setAlpha(0.45f);
    statusPill.setVisibility(View.VISIBLE);
    btDone.setText(neutral ? R.string.drill_cross_wait : R.string.drill_cross_done);
    boolean aligned = state != null && state.getFacelets().equals(session.getFacelets());
    showStatus(getString(aligned ? R.string.drill_cross_reading : R.string.drill_cross_physical));
    prepareTarget(session.getFacelets(), state, session.getCurrentScramble(), () -> {
      showGoalStickers();
      startPlanning();
      if (neutral) {
        btDone.setText(R.string.drill_cross_give_up);
      }
      btDone.setAlpha(neutral ? 0.45f : 1f);
      btDone.setEnabled(!neutral);
    });
  }

  @Override
  public void onState(CubeState state) {
    if (waitingForState && !finished) {
      chooseStart(state);
      return;
    }
    if (finished || betweenReps || session == null || !session.isRunning() || followState(state)) {
      return;
    }
    if (!session.getFacelets().equals(state.getFacelets())) {
      restartTarget(state);
    }
  }

  private void showGoalStickers() {
    cube.setStickering(goal == Goal.CROSS && (!neutral || betweenReps)
        ? CubeStickering.crossAndCentres(session.getCrossEdges()) : CubeStickering.allShown());
  }

  private final Runnable executionTick = new Runnable() {
    @Override
    public void run() {
      if (!session.isRunning() || finished || !cubeReady) {
        return;
      }
      showStatus(FormatterService.INSTANCE.formatSolveTime(
          SystemClock.elapsedRealtime() - executionStartedAt));
      handler.postDelayed(this, 50);
    }
  };

  private void scoreCross(CrossDrillRep rep) {
    scoring = true;
    new Thread(() -> {
      FaceSolutions found = solvers.solveFace(CrossFace.valueOf(rep.getFace()), rep.getScramble());
      runOnUiThread(() -> {
        if (finished || isFinishing() || isDestroyed()) {
          return;
        }
        scoring = false;
        session.setOptimalLength(found.length);
        recorder.setLastOptimalLength(found.length);
        if (summaryRequested) {
          showSummary();
          return;
        }
        showLastRep(rep);
        showRepStrip(session.getReps().size() - 1);
        playRepBeat(rep);
        panel.showSolutions(found.solutions, found.length);
        setNextLabel();
      });
    }).start();
  }

  private void startPlanning() {
    session.markCaseShown(System.currentTimeMillis());
    long limit = session.getSpec().getPlanningMs();
    handler.removeCallbacks(planningRanOut);
    if (limit > 0) {
      planningEnd = SystemClock.elapsedRealtime() + limit;
      planningTick.run();
      handler.postDelayed(planningRanOut, limit);
    } else {
      showStatus(getString(goal == Goal.CROSS_PLUS_ONE ? R.string.drill_cross_goal_pair_hint
          : goal == Goal.CF ? R.string.drill_cross_goal_cf_hint
          : neutral ? R.string.drill_cross_plan_it : R.string.drill_cross_fixed_plan));
    }
  }

  /** Seconds left to look, redrawn each one, and only while nothing has been turned. */
  private long planningEnd;
  private final Runnable planningTick = new Runnable() {
    @Override
    public void run() {
      long left = planningEnd - SystemClock.elapsedRealtime();
      if (left > 0 && session.isRunning() && !scrambling() && session.getMoveCount() == 0) {
        showStatus(getString(R.string.drill_cross_planning_left, (int) Math.ceil(left / 1000d)));
        handler.postDelayed(this, 1000);
      }
    }
  };

  /** Time is up: the colours go, exactly as a first turn would have taken them. */
  private final Runnable planningRanOut = new Runnable() {
    @Override
    public void run() {
      if (session.isRunning() && session.getMoveCount() == 0) {
        session.markPlanningExpired();
        if (goal == Goal.CROSS) {
          cube.setStickering(CubeStickering.allGrey());
        }
        tvScramble.setVisibility(View.INVISIBLE);
        showStatus(getString(R.string.drill_cross_planning_over));
      }
    }
  };

  private void armStalledHint() {
    handler.removeCallbacks(stalledHint);
    handler.postDelayed(stalledHint, STALLED_MS);
  }

  /**
   * They have stopped turning, which usually means they think they are done. Saying what the cube
   * really shows is the only thing the screen knows that they do not; it does not end the rep, since
   * announcing the finish stays theirs.
   */
  private final Runnable stalledHint = new Runnable() {
    @Override
    public void run() {
      if (session.isRunning() && session.getMoveCount() > 0 && !session.isCrossBuilt()) {
        showStatus(getString(R.string.drill_cross_not_yet, session.getMoveCount()));
      }
    }
  };

  private void showStatus(String text) {
    tvStatus.setText(text);
  }

  private static Verdict verdictOf(CrossDrillRep rep) {
    if (!rep.isBuilt()) {
      return Verdict.MISSED;
    }
    if (rep.getOptimalLength() <= 0) {
      return Verdict.UNSCORED;
    }
    return rep.getExtraMoves() == 0 ? Verdict.OPTIMAL : Verdict.LONGER;
  }

  /**
   * The beat the rep gets over the cube: the loud one for a cross that could not have been shorter,
   * the quiet one for a cross that could, and none at all for a cross that was not there.
   *
   * <p>An unscored finish takes the quiet beat and can still be celebrated later. Nothing here moves
   * on by itself, so a search landing after its own rep can pay what it turns out to owe, and the
   * quiet beat it already had is not replayed for the same finish twice. What it may not do is
   * celebrate over a cube the user has since started turning: by then the screen is showing them
   * something they asked for, and a wash over it is in the way.
   */
  private void playRepBeat(CrossDrillRep rep) {
    Verdict verdict = verdictOf(rep);
    if (verdict == Verdict.OPTIMAL && beatPlayed != Verdict.OPTIMAL && !exploring) {
      DrillRepFlourish.celebrate(repWash, lastRepRow, repBadge);
    } else if (beatPlayed == null && verdict != Verdict.MISSED) {
      DrillRepFlourish.playQuietly(repWash, lastRepRow);
    }
    beatPlayed = verdict;
  }

  /**
   * The rep that has just ended: what it cost in moves, and the verdict on that count. The two of
   * them say what the shortest way was, so it is not spelled out a third time beside them.
   */
  private void showLastRep(CrossDrillRep rep) {
    if (goal == Goal.CROSS_PLUS_ONE && rep.isBuilt()) {
      setLastRep(null, 0, getString(R.string.drill_cross_split_value,
              getString(Utils.getFaceColourNameRes(rep.getFace().charAt(0))), formatTime(rep.getCrossMs())),
          false, getString(R.string.drill_cross_split_value,
              getString(R.string.drill_cross_after_cross), formatTime(rep.getAfterCrossMs())));
      repSplit.setVisibility(View.GONE);
      return;
    }
    if (goal != Goal.CROSS) {
      setLastRep(null, 0, rep.isBuilt()
              ? FormatterService.INSTANCE.formatSolveTime(rep.getExecutionMs())
              : getString(R.string.drill_cross_goal_missed),
          rep.isBuilt() ? R.color.white : R.color.danger_text, !rep.isBuilt(), null);
      repSplit.setVisibility(View.GONE);
      return;
    }
    Verdict verdict = verdictOf(rep);
    if (verdict == Verdict.MISSED) {
      // Stood down rather than announced, and in the ink of a miss: there is no move count to read
      // here, only a verdict. The moves went somewhere else.
      setLastRep(null, 0, getString(R.string.drill_cross_rep_missed), R.color.danger_text, true,
          null);
      repSplit.setVisibility(View.GONE);
      return;
    }
    List<DrillRepParts.Part> parts = DrillRepParts.planning(rep.getPlanningMs(),
        rep.getExecutionMs(), StepPalette.cfop(this).colorFor(CROSS_FAMILY));
    DrillRepParts.draw(repSplit, parts);
    repSplit.setVisibility(View.VISIBLE);
    CharSequence split = DrillRepParts.words(this, parts);
    String moves = getString(Utils.getFaceColourNameRes(rep.getFace().charAt(0))) + " · "
        + movesText(rep.getMoveCount());
    if (verdict == Verdict.UNSCORED) {
      setLastRep(null, 0, moves, R.color.white, false, split);
      return;
    }
    boolean optimal = verdict == Verdict.OPTIMAL;
    setLastRep(
        optimal ? getString(R.string.drill_cross_verdict_optimal)
            : getString(R.string.drill_cross_verdict_extra, rep.getExtraMoves()),
        optimal ? R.color.green_soft : R.color.warning,
        moves, optimal ? R.color.green_soft : R.color.white, false, split);
    fitCountToRow();
  }

  /**
   * Shrinks the move count when it and its verdict would not fit on one line, which only a long
   * word for "moves" does ("6 mouvements"). Never grows it past the layout's size.
   */
  private void fitCountToRow() {
    lastRepRow.post(new Runnable() {
      @Override
      public void run() {
        TextView count = findViewById(R.id.tvDrillLastRep);
        View verdict = findViewById(R.id.tvDrillLastRepName);
        float size = getResources().getDimension(R.dimen.drill_cross_count_size);
        count.setTextSize(TypedValue.COMPLEX_UNIT_PX, size);
        int room = lastRepRow.getWidth() - lastRepRow.getPaddingLeft()
            - lastRepRow.getPaddingRight();
        if (verdict.getVisibility() == View.VISIBLE) {
          verdict.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
          room -= verdict.getMeasuredWidth()
              + ((ViewGroup.MarginLayoutParams) verdict.getLayoutParams()).leftMargin;
        }
        float width = count.getPaint().measureText(count.getText().toString());
        if (room > 0 && width > room) {
          count.setTextSize(TypedValue.COMPLEX_UNIT_PX, size * room / width);
        }
      }
    });
  }

  /** The drill as a strip: each rep by how it finished, the rep given ringed. */
  private void showRepStrip(int current) {
    List<CrossDrillRep> reps = session.getReps();
    int[] done = new int[reps.size()];
    for (int i = 0; i < done.length; i++) {
      done[i] = outcomeOf(reps.get(i));
    }
    setRepStrip(done, session.getSpec().getReps(), current);
  }

  @Override
  protected void showSummary() {
    if (scoring) {
      summaryRequested = true;
      return;
    }
    if (finished) {
      return; // a cube unplugged on the summary screen must not re-run this over its own figures
    }
    finished = true;
    handler.removeCallbacksAndMessages(null);
    showSummaryFor(StepPalette.cfop(this).colorFor(CROSS_FAMILY));

    List<CrossDrillRep> reps = session.getReps();
    if (goal == Goal.CROSS_PLUS_ONE) {
      ((TextView) findViewById(R.id.tvDrillSummaryEyebrow)).setText(R.string.drill_finished);
      ((TextView) findViewById(R.id.tvDrillCrossMovesColumn)).setText(R.string.drill_practice_cross);
      TextView heading = findViewById(R.id.tvDrillCrossTimeColumn);
      heading.setText(R.string.drill_cross_after_cross);
      heading.getLayoutParams().width = ViewGroup.LayoutParams.WRAP_CONTENT;
      showRepRows(reps);
      showPairSummary(reps);
      return;
    }
    setSummaryEyebrow(finishedAfter(reps.size()));
    showRepRows(reps);
    if (goal != Goal.CROSS) {
      ((TextView) findViewById(R.id.tvDrillCrossTimeColumn)).setText(
          R.string.drill_cross_goal_execution);
      showTimedSummary(reps);
      return;
    }

    // A rep whose cross was not there is counted apart rather than folded in: its moves went
    // somewhere else, and averaging them in would flatter a drill that kept missing.
    int built = 0;
    int optimal = 0;
    int extraTotal = 0;
    long planningTotal = 0;
    int[] outcomes = new int[reps.size()];
    for (int i = 0; i < reps.size(); i++) {
      CrossDrillRep rep = reps.get(i);
      outcomes[i] = outcomeOf(rep);
      if (!rep.isBuilt()) {
        continue;
      }
      built++;
      extraTotal += rep.getExtraMoves();
      planningTotal += rep.getPlanningMs();
      if (outcomes[i] == DrillOutcomeStrip.OPTIMAL) {
        optimal++;
      }
    }
    if (built == 0) {
      showSummaryEmpty(R.string.drill_cross_summary_none_built);
      hideSummaryCells();
      return;
    }
    setSummaryHero(String.valueOf(optimal), getString(R.string.drill_summary_cell_of, built),
        getString(R.string.drill_cross_summary_found));
    setSummaryStrip(outcomes, new CharSequence[] {getString(R.string.drill_cross_verdict_optimal),
        getString(R.string.drill_summary_cell_extra), getString(R.string.drill_cross_row_missed),
        null});
    String average = getString(R.string.drill_summary_cell_average);
    setSummaryCell(0, getString(R.string.drill_summary_cell_extra),
        String.format("%.1f", extraTotal / (double) built), average);
    setSummaryCell(1, getString(R.string.drill_summary_cell_planning),
        FormatterService.INSTANCE.formatSolveTime(planningTotal / built), average);
  }

  private void showTimedSummary(List<CrossDrillRep> reps) {
    int completed = 0;
    long total = 0;
    long best = Long.MAX_VALUE;
    for (CrossDrillRep rep : reps) {
      if (rep.isBuilt()) {
        completed++;
        total += rep.getExecutionMs();
        best = Math.min(best, rep.getExecutionMs());
      }
    }
    setSummaryHero(String.valueOf(completed),
        getString(R.string.drill_summary_cell_of, reps.size()),
        getString(R.string.drill_cross_goal_completed));
    if (completed == 0) {
      hideSummaryCells();
      return;
    }
    setSummaryCell(0, getString(R.string.drill_summary_cell_best),
        FormatterService.INSTANCE.formatSolveTime(best),
        getString(R.string.drill_cross_goal_execution));
    setSummaryCell(1, getString(R.string.drill_cross_goal_execution),
        FormatterService.INSTANCE.formatSolveTime(total / completed),
        getString(R.string.drill_summary_cell_average));
  }

  private void showPairSummary(List<CrossDrillRep> reps) {
    int completed = 0;
    long cross = 0;
    long afterCross = 0;
    for (CrossDrillRep rep : reps) {
      if (rep.isBuilt()) {
        completed++;
        cross += rep.getCrossMs();
        afterCross += rep.getAfterCrossMs();
      }
    }
    setSummaryHero(String.valueOf(completed), getString(R.string.drill_summary_cell_of, reps.size()),
        getString(R.string.drill_cross_goal_completed));
    if (completed == 0) {
      hideSummaryCells();
      return;
    }
    String average = getString(R.string.drill_summary_cell_average);
    setSummaryCell(0, getString(R.string.drill_practice_cross), formatTime(cross / completed), average);
    setSummaryCell(1, getString(R.string.drill_cross_after_cross), formatTime(afterCross / completed), average);
  }

  private String formatTime(long ms) {
    return FormatterService.INSTANCE.formatSolveTime(ms);
  }

  /** How a rep finished, for the strip and its line: a rep with no shortest to compare is unscored. */
  private static int outcomeOf(CrossDrillRep rep) {
    if (!rep.isBuilt()) {
      return DrillOutcomeStrip.MISSED;
    }
    if (rep.getOptimalLength() <= 0) {
      return DrillOutcomeStrip.UNSCORED;
    }
    return rep.getExtraMoves() == 0 ? DrillOutcomeStrip.OPTIMAL : DrillOutcomeStrip.LONGER;
  }

  /** One line per rep, in the order dealt: its moves against the shortest, and its planning. */
  private void showRepRows(List<CrossDrillRep> reps) {
    LinearLayout rows = findViewById(R.id.llDrillCrossRepRows);
    rows.removeAllViews();
    LayoutInflater inflater = LayoutInflater.from(this);
    for (int i = 0; i < reps.size(); i++) {
      CrossDrillRep rep = reps.get(i);
      View row = inflater.inflate(R.layout.drill_cross_rep_row, rows, false);
      ((TextView) row.findViewById(R.id.tvDrillCrossRepNumber)).setText(String.valueOf(i + 1));
      TextView moves = row.findViewById(R.id.tvDrillCrossRepMoves);
      TextView planning = row.findViewById(R.id.tvDrillCrossRepPlanning);
      if (rep.isBuilt() && goal == Goal.CROSS_PLUS_ONE) {
        moves.setText(formatTime(rep.getCrossMs()));
        planning.setText(formatTime(rep.getAfterCrossMs()));
      } else if (rep.isBuilt()) {
        moves.setText(movesText(rep.getMoveCount()));
        planning.setText(FormatterService.INSTANCE.formatSolveTime(
            goal == Goal.CROSS ? rep.getPlanningMs() : rep.getExecutionMs()));
      } else {
        moves.setText(goal == Goal.CROSS ? R.string.drill_cross_row_missed
            : R.string.drill_cross_goal_missed);
        moves.setTextColor(practiceInk(R.color.secondary_text));
        planning.setText(R.string.drill_case_no_time);
        planning.setTextColor(practiceInk(R.color.secondary_text));
      }
      if (goal != Goal.CF && rep.getMoveCount() > 0) {
        row.setOnClickListener(v -> openRepReview(rep, rep.getFoldedMoves()));
      }
      TextView verdict = row.findViewById(R.id.tvDrillCrossRepVerdict);
      int outcome = outcomeOf(rep);
      if (outcome == DrillOutcomeStrip.OPTIMAL || outcome == DrillOutcomeStrip.LONGER) {
        boolean shortest = outcome == DrillOutcomeStrip.OPTIMAL;
        verdict.setText(shortest ? getString(R.string.drill_cross_verdict_optimal)
            : getString(R.string.drill_cross_verdict_extra, rep.getExtraMoves()));
        verdict.setTextColor(ContextCompat.getColor(this, R.color.on_accent));
        GradientDrawable chip = new GradientDrawable();
        chip.setCornerRadius(11 * getResources().getDisplayMetrics().density);
        chip.setColor(practiceInk(shortest ? R.color.green_soft : R.color.warning));
        verdict.setBackground(chip);
      } else {
        verdict.setVisibility(View.GONE);
      }
      rows.addView(row);
    }
    findViewById(R.id.llDrillCrossReps).setVisibility(reps.isEmpty() ? View.GONE : View.VISIBLE);
  }

}
